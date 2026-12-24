package com.example.exercises;

import com.example.exercises.GradeReport.Letter;
import com.example.exercises.GradeReport.Student;
import com.example.fpcore.List;
import com.example.fpcore.Result;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradeReportTest {

    private static final List<Double> MIDTERM_FINAL = List.list(0.4, 0.6);

    private static <T> java.util.List<T> toJava(List<T> list) {
        return list.foldLeft(new ArrayList<T>(), acc -> x -> {
            acc.add(x);
            return acc;
        });
    }

    private static void assertFailure(Result<?> result, String message) {
        assertTrue(result.isFailure(), "Failure bekleniyordu: " + result);
        assertEquals(message, result.failureCause().getMessage());
    }

    @Test
    void weightedAverageOfMidtermAndFinal() {
        Result<Double> avg = GradeReport.weightedAverage(List.list(60, 80), MIDTERM_FINAL);
        assertTrue(avg.isSuccess());
        assertEquals(72.0, avg.getOrElse(-1.0), 1e-9);
    }

    @Test
    void weightedAverageRejectsMismatchedCounts() {
        assertFailure(GradeReport.weightedAverage(List.list(60, 80), List.list(0.3, 0.3, 0.4)),
                "not ve ağırlık sayısı eşleşmiyor: 2 / 3");
    }

    @Test
    void sameSizePassesAndFails() {
        assertEquals(3, GradeReport.sameSize(3, 3, "x").getOrElse(-1));
        assertFailure(GradeReport.sameSize(3, 2, "x"), "x eşleşmiyor: 3 / 2");
    }

    @Test
    void letterThresholds() {
        assertEquals(Letter.CC, GradeReport.letter(72));
        assertEquals(Letter.AA, GradeReport.letter(100));
        assertEquals(Letter.AA, GradeReport.letter(90));
        assertEquals(Letter.BA, GradeReport.letter(89.99));
        assertEquals(Letter.DD, GradeReport.letter(60));
        assertEquals(Letter.FF, GradeReport.letter(59.99));
        assertEquals(Letter.FF, GradeReport.letter(0));
    }

    @Test
    void reportGroupsNamesByLetterKeepingOrder() {
        List<Student> students = List.list(
                new Student("Ali"), new Student("Ayşe"), new Student("Can"), new Student("Deniz"));
        List<List<Integer>> grades = List.list(
                List.list(60, 80),   // 72   → CC
                List.list(95, 90),   // 92   → AA
                List.list(70, 74),   // 72.4 → CC
                List.list(40, 50));  // 46   → FF

        Map<Letter, List<String>> report = GradeReport.report(students, grades, MIDTERM_FINAL).getOrThrow();

        assertEquals(java.util.List.of("Ali", "Can"), toJava(report.get(Letter.CC)));
        assertEquals(java.util.List.of("Ayşe"), toJava(report.get(Letter.AA)));
        assertEquals(java.util.List.of("Deniz"), toJava(report.get(Letter.FF)));
        assertFalse(report.containsKey(Letter.BA), "boş harf notu map'te olmamalı");
        assertEquals(3, report.size());
    }

    @Test
    void reportRejectsMissingGradeRowInsteadOfTruncating() {
        List<Student> students = List.list(new Student("Ali"), new Student("Ayşe"), new Student("Can"));
        List<List<Integer>> grades = List.list(List.list(60, 80), List.list(95, 90));

        assertFailure(GradeReport.report(students, grades, MIDTERM_FINAL),
                "öğrenci ve not satırı sayısı eşleşmiyor: 3 / 2");
    }

    @Test
    void reportFailsWhenAStudentHasWrongNumberOfScores() {
        List<Student> students = List.list(new Student("Ali"), new Student("Ayşe"));
        List<List<Integer>> grades = List.list(List.list(60, 80), List.list(95));

        assertFailure(GradeReport.report(students, grades, MIDTERM_FINAL),
                "not ve ağırlık sayısı eşleşmiyor: 1 / 2");
    }

    @Test
    void emptyClassGivesEmptyMap() {
        Result<Map<Letter, List<String>>> report = GradeReport.report(List.list(), List.list(), MIDTERM_FINAL);
        assertTrue(report.isSuccess());
        assertTrue(report.getOrThrow().isEmpty());
    }
}
