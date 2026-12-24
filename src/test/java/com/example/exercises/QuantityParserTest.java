package com.example.exercises;

import com.example.fpcore.Result;
import org.junit.jupiter.api.Test;

import static com.example.exercises.QuantityParser.parseQuantity;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuantityParserTest {

    private static void assertSuccess(int expected, Result<Integer> result) {
        assertTrue(result.isSuccess(), () -> "Success bekleniyordu: " + result);
        assertEquals(expected, result.getOrThrow());
    }

    private static void assertFailure(String expectedMessage, Result<Integer> result) {
        assertTrue(result.isFailure(), () -> "Failure bekleniyordu: " + result);
        assertEquals(expectedMessage, result.failureCause().getMessage());
    }

    @Test
    void validNumber() {
        assertSuccess(3, parseQuantity("3"));
    }

    @Test
    void surroundingSpacesAreTrimmed() {
        assertSuccess(3, parseQuantity(" 3 "));
    }

    @Test
    void wordIsNotANumber() {
        assertFailure("adet sayı olmalı: üç", parseQuantity("üç"));
    }

    @Test
    void overflowIsNotANumber() {
        assertFailure("adet sayı olmalı: 99999999999", parseQuantity("99999999999"));
    }

    @Test
    void negativeIsNotPositive() {
        assertFailure("adet pozitif olmalı: -2", parseQuantity("-2"));
    }

    @Test
    void zeroIsNotPositive() {
        assertFailure("adet pozitif olmalı: 0", parseQuantity("0"));
    }

    @Test
    void nullIsBlank() {
        assertFailure("adet boş olamaz", parseQuantity(null));
    }

    @Test
    void emptyAndSpacesAreBlank() {
        assertFailure("adet boş olamaz", parseQuantity(""));
        assertFailure("adet boş olamaz", parseQuantity("   "));
    }

    @Test
    void totalFunctionNeverThrows() {
        for (String raw : new String[]{null, "", "abc", "1.5", "+", "-", "2147483648", "3"}) {
            assertDoesNotThrow(() -> parseQuantity(raw));
        }
    }
}
