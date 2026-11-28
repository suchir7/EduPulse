$ErrorActionPreference = 'Stop'

$gateway = 'http://localhost:8080'
$eureka = 'http://localhost:8761'

function Assert-Status($actual, $expected, $name) {
    if ($actual -ne $expected) { throw "$name failed: expected HTTP $expected, got $actual" }
    Write-Host "PASS: $name" -ForegroundColor Green
}

function Invoke-Api($method, $uri, $body = $null, $headers = @{}) {
    try {
        $params = @{ Method = $method; Uri = $uri; Headers = $headers; ErrorAction = 'Stop' }
        if ($null -ne $body) {
            $params.ContentType = 'application/json'
            $params.Body = ($body | ConvertTo-Json -Depth 10)
        }
        $response = Invoke-WebRequest @params
        return @{ Status = [int]$response.StatusCode; Json = $(if ($response.Content) { $response.Content | ConvertFrom-Json } else { $null }) }
    } catch {
        if ($_.Exception.Response) {
            $r = $_.Exception.Response
            $content = $r.GetResponseStream()
            $reader = New-Object System.IO.StreamReader($content)
            $text = $reader.ReadToEnd()
            return @{ Status = [int]$r.StatusCode; Json = $(if ($text) { $text | ConvertFrom-Json } else { $null }) }
        }
        throw
    }
}

Write-Host '=== EduPulse smoke test ==='
Write-Host 'Checking Eureka...'
Assert-Status (Invoke-WebRequest "$eureka" -UseBasicParsing).StatusCode 200 'Eureka dashboard'

function Wait-ForEurekaServices($expectedServices, $timeoutSeconds = 60) {
    $deadline = (Get-Date).AddSeconds($timeoutSeconds)
    do {
        try {
            $response = Invoke-WebRequest "$eureka/eureka/apps" -Headers @{ Accept = 'application/json' } -UseBasicParsing -ErrorAction Stop
            $registry = $response.Content | ConvertFrom-Json
            $registered = @($registry.applications.application | ForEach-Object { $_.name })
            $missing = @($expectedServices | Where-Object { $registered -notcontains $_ })
            if ($missing.Count -eq 0) {
                foreach ($service in $expectedServices) { Write-Host "PASS: Eureka registration - $service" -ForegroundColor Green }
                return
            }
        } catch {
            # Eureka may still be starting; retry until the timeout.
        }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)

    throw "Eureka registration check failed. Missing: $($missing -join ', ')"
}

Wait-ForEurekaServices @('API-GATEWAY','AUTH-SERVICE','STUDENT-SERVICE','ATTENDANCE-SERVICE','RESULT-SERVICE')

$username = "faculty_$([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"
$password = 'Faculty@123'

$r = Invoke-Api POST "$gateway/auth/register" @{ username=$username; password=$password; fullName='Smoke Test Faculty'; email="$username@edupulse.local"; role='FACULTY' }
Assert-Status $r.Status 201 'Faculty registration'

$r = Invoke-Api POST "$gateway/auth/login" @{ username=$username; password=$password }
Assert-Status $r.Status 200 'Faculty login'
$token = $r.Json.token
if ([string]::IsNullOrWhiteSpace($token)) { throw 'Login returned no JWT' }
$auth = @{ Authorization = "Bearer $token" }

# Missing JWT must be rejected by the gateway.
$r = Invoke-Api GET "$gateway/students/1"
Assert-Status $r.Status 401 'Gateway rejects missing JWT'

# Create a student.
$studentBody = @{ rollNumber="SMOKE-$([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"; fullName='Smoke Student'; email='smoke@example.com'; department='CSE'; semester=5; academicYear='2026-2027'; batch='2024-2028' }
$r = Invoke-Api POST "$gateway/students" $studentBody $auth
Assert-Status $r.Status 201 'Create student'
$studentId = [long]$r.Json.id

$r = Invoke-Api GET "$gateway/students/$studentId" $null $auth
Assert-Status $r.Status 200 'Get student'

# 3 present + 1 absent = 75% attendance.
$dates = @('2026-09-01','2026-09-02','2026-09-03','2026-09-04')
$statuses = @('PRESENT','PRESENT','PRESENT','ABSENT')
for ($i=0; $i -lt $dates.Count; $i++) {
    $body = @{ studentId=$studentId; subjectCode='CS301'; subjectName='SOA'; date=$dates[$i]; status=$statuses[$i] }
    $r = Invoke-Api POST "$gateway/attendance" $body $auth
    Assert-Status $r.Status 201 "Mark attendance $($dates[$i])"
}

$r = Invoke-Api GET "$gateway/attendance/student/$studentId/subject/CS301/percentage" $null $auth
Assert-Status $r.Status 200 'Attendance percentage'
if ([double]$r.Json.percentage -ne 75.0) { throw "Expected 75.0% attendance, got $($r.Json.percentage)%" }
Write-Host 'PASS: Attendance percentage is 75%' -ForegroundColor Green

# Duplicate attendance is rejected cleanly instead of returning a database 500.
$duplicate = @{ studentId=$studentId; subjectCode='CS301'; subjectName='SOA'; date='2026-09-01'; status='PRESENT' }
$r = Invoke-Api POST "$gateway/attendance" $duplicate $auth
Assert-Status $r.Status 409 'Duplicate attendance rejection'

# Result at exactly 75% should publish.
$resultBody = @{ studentId=$studentId; subjectCode='CS301'; subjectName='SOA'; semester=5; marksObtained=85; maxMarks=100 }
$r = Invoke-Api POST "$gateway/results" $resultBody $auth
Assert-Status $r.Status 201 'Publish result at eligibility threshold'

$r = Invoke-Api GET "$gateway/results/student/$studentId/transcript" $null $auth
Assert-Status $r.Status 200 'Get transcript'

# Below 75% is rejected; an admin can explicitly override it.
$lowAttendance = @{ studentId=$studentId; subjectCode='CS302'; subjectName='Distributed Systems'; date='2026-09-05'; status='ABSENT' }
$r = Invoke-Api POST "$gateway/attendance" $lowAttendance $auth
Assert-Status $r.Status 201 'Mark low-attendance test record'
$lowResult = @{ studentId=$studentId; subjectCode='CS302'; subjectName='Distributed Systems'; semester=5; marksObtained=80; maxMarks=100 }
$r = Invoke-Api POST "$gateway/results" $lowResult $auth
Assert-Status $r.Status 409 'Low-attendance result rejection'
$r = Invoke-Api POST "$gateway/auth/login" @{ username='admin'; password='Admin@123' }
Assert-Status $r.Status 200 'Seeded admin login'
$adminAuth = @{ Authorization = "Bearer $($r.Json.token)" }
$r = Invoke-Api POST "$gateway/results/force" $lowResult $adminAuth
Assert-Status $r.Status 201 'Admin attendance override'

# Student role must not be allowed to create students.
$studentUser = "student_$([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"
$r = Invoke-Api POST "$gateway/auth/register" @{ username=$studentUser; password='Student@123'; fullName='Smoke Student User'; email="$studentUser@edupulse.local"; role='STUDENT' }
Assert-Status $r.Status 201 'Student registration'
$r = Invoke-Api POST "$gateway/auth/login" @{ username=$studentUser; password='Student@123' }
Assert-Status $r.Status 200 'Student login'
$studentAuth = @{ Authorization = "Bearer $($r.Json.token)" }
$r = Invoke-Api POST "$gateway/students" @{ rollNumber='SHOULD-FAIL'; fullName='Nope'; department='CSE' } $studentAuth
Assert-Status $r.Status 403 'Student role blocked from creating student'

Write-Host ''
Write-Host 'ALL SMOKE TESTS PASSED' -ForegroundColor Green
