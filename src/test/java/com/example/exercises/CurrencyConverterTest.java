package com.example.exercises;

import com.example.fpcore.Result;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;

import static com.example.exercises.CurrencyConverter.CONVERT_LIFTED;
import static com.example.exercises.CurrencyConverter.convert;
import static com.example.exercises.CurrencyConverter.convertInput;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrencyConverterTest {

    private static final Map<String, BigDecimal> RATES = Map.of(
            "EUR", new BigDecimal("0.028"),
            "USD", new BigDecimal("0.031"));

    private static final Function<String, Result<BigDecimal>> RATE_SERVICE =
            code -> Result.of(RATES.get(code), "kur bulunamadı: " + code);

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static void assertAmount(String expected, Result<BigDecimal> result) {
        assertTrue(result.isSuccess(), () -> "Success bekleniyordu: " + result);
        assertEquals(bd(expected), result.getOrThrow());
    }

    private static void assertFailure(String expectedMessage, Result<BigDecimal> result) {
        assertTrue(result.isFailure(), () -> "Failure bekleniyordu: " + result);
        assertEquals(expectedMessage, result.failureCause().getMessage());
    }

    @Test
    void bothSuccess() {
        assertAmount("2.80", convert(Result.success(bd("100")), Result.success(bd("0.028"))));
    }

    @Test
    void roundsHalfUpToTwoDigits() {
        assertAmount("0.29", convert(Result.success(bd("10")), Result.success(bd("0.0285"))));
    }

    @Test
    void rateFailurePropagates() {
        assertFailure("kur servisi kapalı",
                convert(Result.success(bd("100")), Result.failure("kur servisi kapalı")));
    }

    @Test
    void amountFailurePropagates() {
        assertFailure("tutar geçersiz: abc",
                convert(Result.failure("tutar geçersiz: abc"), Result.success(bd("0.028"))));
    }

    @Test
    void whenBothFailAmountErrorWins() {
        assertFailure("tutar geçersiz: abc",
                convert(Result.failure("tutar geçersiz: abc"), Result.failure("kur servisi kapalı")));
    }

    @Test
    void emptyStaysEmptyNotFailure() {
        Result<BigDecimal> result = convert(Result.empty(), Result.success(bd("0.028")));

        assertTrue(result.isEmpty());
        assertFalse(result.isFailure());
    }

    @Test
    void liftedFunctionGivesSameResultAsConvert() {
        Result<BigDecimal> lifted = CONVERT_LIFTED.apply(Result.success(bd("100"))).apply(Result.success(bd("0.028")));

        assertAmount("2.80", lifted);
    }

    @Test
    void liftedFunctionPropagatesFailure() {
        assertFailure("kur servisi kapalı",
                CONVERT_LIFTED.apply(Result.success(bd("100"))).apply(Result.failure("kur servisi kapalı")));
    }

    @Test
    void convertInputHappyPath() {
        assertAmount("2.80", convertInput("100", "EUR", RATE_SERVICE));
        assertAmount("3.10", convertInput(" 100 ", "USD", RATE_SERVICE));
    }

    @Test
    void convertInputInvalidAmount() {
        assertFailure("tutar geçersiz: abc", convertInput("abc", "EUR", RATE_SERVICE));
        assertFailure("tutar geçersiz: -5", convertInput("-5", "EUR", RATE_SERVICE));
    }

    @Test
    void convertInputUnknownCurrency() {
        assertFailure("kur bulunamadı: XYZ", convertInput("100", "XYZ", RATE_SERVICE));
    }
}
