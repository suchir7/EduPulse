# LinkedIn article draft (Rubric row 5)

> **Please verify before publishing:** I've written this assuming "DTI"
> refers to **Design Thinking and Innovation** concepts (a common
> cross-cutting course alongside SOA in many Indian engineering curricula).
> If your course uses "DTI" for something else, swap in the actual concepts
> your faculty wants and keep the project narrative below — that part is
> accurate to what you built.

---

**Title:** Building EduPulse: What Designing a Microservices Platform Taught Me About Service Thinking

Most students learn Service-Oriented Architecture from a textbook diagram.
Building EduPulse — a Student Information & Academic Performance
Management Platform — taught me the same ideas by hitting their edges.

**The problem I was solving.** An academic institution needs to manage
student profiles, attendance, and results without one giant application
owning all three. The obvious failure mode: a monolith where a bug in
grade calculation can take down attendance logging too.

**Applying Design Thinking to the split.** Before writing a line of code,
I asked: who are the actual users of each capability, and where do their
needs diverge? Faculty marking attendance need speed and bulk operations;
administrators publishing results need correctness and an audit trail;
students need read-only visibility into both. That empathy step is what
drove the service boundaries — Student, Attendance, and Result — rather
than an arbitrary technical split.

**Innovation in the constraints.** The interesting design decision wasn't
"use microservices" — it was *where* to enforce a business rule that spans
services: a result can't be published if attendance is below 75%. I chose
to let Result Service call Attendance Service (which had already validated
the student against Student Service) rather than duplicating attendance
logic inside Result Service. That single choice is the difference between
services that are merely *separate* and services that are *decoupled* —
each owns one truth, and they compose through well-defined calls instead of
shared data.

**What I'd tell someone starting this project.** Get the JWT/identity story
settled first — decide once whether every service re-validates a token or
whether one gateway does it and passes identity downstream — because
retrofitting that decision later touches every service. And register every
service with Eureka from day one, even before you need load balancing:
it's much easier to reason about "which services exist" when the registry
is the source of truth, not a hardcoded URL list.

**Review.** SOA principles (loose coupling, service autonomy, discoverability)
and Design Thinking (empathize with the actual users before drawing service
boundaries) turned out to reinforce each other more than I expected —
good service boundaries are, in the end, a human-centered design decision
as much as a technical one.

#SOA #Microservices #DesignThinking #SpringBoot #SoftwareEngineering
