package com.example.exercises;

import com.example.exercises.InstallmentPlan.Installment;
import com.example.fpcore.List;
import com.example.fpcore.Result;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;

import static com.example.exercises.InstallmentPlan.plan;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstallmentPlanTest {

    private static <A> java.util.List<A> toJava(List<A> list) {
        return list.foldLeft(new ArrayList<A>(), acc -> a -> {
            ArrayList<A> copy = new ArrayList<>(acc);
            copy.add(a);
            return copy;
        });
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "beklenen " + expected + ", gelen " + actual);
    }

    private static void assertRow(Installment row, int month, String opening, String interest,
                                  String payment, String closing) {
        assertEquals(month, row.month());
        assertMoney(opening, row.opening());
        assertMoney(interest, row.interest());
        assertMoney(payment, row.payment());
        assertMoney(closing, row.closing());
    }

    @Test
    void thousandAtOnePercentWithPayment340() {
        Result<List<Installment>> result = plan(new BigDecimal("1000"), new BigDecimal("0.01"), new BigDecimal("340"));

        assertTrue(result.isSuccess());
        java.util.List<Installment> rows = toJava(result.getOrThrow());
        assertEquals(4, rows.size());
        assertRow(rows.get(0), 1, "1000.00", "10.00", "340", "670.00");
        assertRow(rows.get(1), 2, "670.00", "6.70", "340", "336.70");
        assertRow(rows.get(2), 3, "336.70", "3.37", "340", "0.07");
        assertRow(rows.get(3), 4, "0.07", "0.00", "0.07", "0.00");
    }

    @Test
    void lastPaymentIsTheRemainingAmount() {
        Result<List<Installment>> result = plan(new BigDecimal("1000"), new BigDecimal("0.01"), new BigDecimal("345"));

        java.util.List<Installment> rows = toJava(result.getOrThrow());
        assertEquals(3, rows.size());
        assertRow(rows.get(2), 3, "326.65", "3.27", "329.92", "0.00");
    }

    @Test
    void paymentBelowInterestFails() {
        assertTrue(plan(new BigDecimal("1000"), new BigDecimal("0.01"), new BigDecimal("5")).isFailure());
    }

    @Test
    void paymentEqualToInterestFails() {
        assertTrue(plan(new BigDecimal("1000"), new BigDecimal("0.01"), new BigDecimal("10")).isFailure());
    }

    @Test
    void hundredThousandStepsDoNotOverflowTheStack() {
        Result<List<Installment>> result = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> plan(new BigDecimal("100000"), BigDecimal.ZERO, BigDecimal.ONE));

        List<Installment> rows = result.getOrThrow();
        assertEquals(100_000, rows.lengthMemoized());
        assertRow(rows.head(), 1, "100000", "0.00", "1", "99999");
    }
}
