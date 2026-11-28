package com.edupulse.result;

import com.edupulse.result.util.GradeCalculator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeCalculatorTest {

    @Test
    void mapsPercentageToGrade() {
        assertEquals("O", GradeCalculator.gradeFor(95));
        assertEquals("A+", GradeCalculator.gradeFor(85));
        assertEquals("A", GradeCalculator.gradeFor(75));
        assertEquals("B+", GradeCalculator.gradeFor(65));
        assertEquals("B", GradeCalculator.gradeFor(55));
        assertEquals("C", GradeCalculator.gradeFor(45));
        assertEquals("F", GradeCalculator.gradeFor(30));
    }

    @Test
    void boundaryValuesRoundDownToLowerGrade() {
        assertEquals("A+", GradeCalculator.gradeFor(80.0));
        assertEquals("F", GradeCalculator.gradeFor(39.99));
    }

    @Test
    void mapsGradeToGradePoint() {
        assertEquals(10.0, GradeCalculator.gradePoint("O"));
        assertEquals(0.0, GradeCalculator.gradePoint("F"));
    }
}
