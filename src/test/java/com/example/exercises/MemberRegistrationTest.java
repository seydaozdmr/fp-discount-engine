package com.example.exercises;

import com.example.exercises.MemberRegistration.Member;
import com.example.fpcore.Validation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.example.exercises.MemberRegistration.register;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberRegistrationTest {

    private static void assertErrors(List<String> expected, Validation<Member> result) {
        assertFalse(result.isValid(), "invalid bekleniyordu");
        assertEquals(expected, result.errors());
    }

    @Test
    void allFieldsValid() {
        Validation<Member> result = register(" ayse@example.com ", "gizli1234", "30");

        assertTrue(result.isValid(), () -> "valid bekleniyordu: " + result.errors());
        assertEquals(new Member("ayse@example.com", "gizli1234", 30), result.getOrThrow());
    }

    @Test
    void badEmailAndShortPasswordReportedTogether() {
        assertErrors(List.of("e-posta geçersiz: ayse.example.com", "şifre en az 8 karakter olmalı"),
                register("ayse.example.com", "123", "30"));
    }

    @Test
    void allThreeFieldsInvalidInFieldOrder() {
        assertErrors(List.of("e-posta boş olamaz", "şifre en az 8 karakter olmalı", "yaş boş olamaz"),
                register(null, null, null));
    }

    @Test
    void ageNotANumberStopsAtFirstErrorInsideField() {
        assertErrors(List.of("yaş sayı olmalı: abc"), register("ayse@example.com", "gizli1234", "abc"));
    }

    @Test
    void ageUnderMinimum() {
        assertErrors(List.of("yaş en az 18 olmalı: 15"), register("ayse@example.com", "gizli1234", "15"));
    }

    @Test
    void ageExactlyMinimumIsValid() {
        assertTrue(register("ayse@example.com", "gizli1234", "18").isValid());
    }

    @Test
    void passwordExactlyMinimumLengthIsValid() {
        assertTrue(register("ayse@example.com", "12345678", "30").isValid());
    }

    @Test
    void passwordIsNotLeakedInErrorMessage() {
        Validation<Member> result = register("ayse@example.com", "abc", "30");
        assertFalse(String.join(" ", result.errors()).contains("abc"));
    }

    @Test
    void emailWithoutDomainDotIsInvalid() {
        assertErrors(List.of("e-posta geçersiz: ayse@example"), register("ayse@example", "gizli1234", "30"));
    }

    @Test
    void neverThrows() {
        assertDoesNotThrow(() -> register(null, "", "99999999999"));
        assertDoesNotThrow(() -> register("@", " ", "-1"));
    }
}
