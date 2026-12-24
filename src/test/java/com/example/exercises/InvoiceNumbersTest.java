package com.example.exercises;

import com.example.fpcore.LazyStream;
import com.example.fpcore.Option;
import com.example.fpcore.Tuple;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InvoiceNumbersTest {

    @Test
    void formatPadsSequenceToSixDigits() {
        assertEquals("FT-2026-000001", InvoiceNumbers.format(2026, 1));
        assertEquals("FT-2026-000042", InvoiceNumbers.format(2026, 42));
        assertEquals("FT-2027-999999", InvoiceNumbers.format(2027, 999_999));
    }

    @Test
    void unfoldBuildsStreamFromState() {
        LazyStream<Integer> countdown = InvoiceNumbers.unfold(3,
                n -> n > 0 ? Option.some(new Tuple<>(n, n - 1)) : Option.none());
        assertEquals(List.of(3, 2, 1), countdown.toList());
    }

    @Test
    void unfoldIsLazyOnInfiniteState() {
        LazyStream<Integer> naturals = InvoiceNumbers.unfold(1, n -> Option.some(new Tuple<>(n, n + 1)));
        assertEquals(List.of(1, 2, 3, 4), naturals.take(4).toList());
    }

    @Test
    void firstTwoNumbers() {
        assertEquals(List.of("FT-2026-000001", "FT-2026-000002"),
                InvoiceNumbers.invoiceNumbers(2026, 1).take(2).toList());
    }

    @Test
    void startsFromGivenSequence() {
        assertEquals(List.of("FT-2026-000500", "FT-2026-000501", "FT-2026-000502"),
                InvoiceNumbers.invoiceNumbers(2026, 500).take(3).toList());
    }

    @Test
    void seriesEndsAtMaxInsteadOfOverflowing() {
        assertEquals(List.of("FT-2026-999999"),
                InvoiceNumbers.invoiceNumbers(2026, 999_999).take(2).toList());
    }

    @Test
    void takeZeroIsEmpty() {
        assertEquals(List.of(), InvoiceNumbers.invoiceNumbers(2026, 1).take(0).toList());
    }

    @Test
    void invalidStartIsEmpty() {
        assertEquals(List.of(), InvoiceNumbers.invoiceNumbers(2026, 0).take(3).toList());
    }

    @Test
    void longRunIsStackSafe() {
        List<String> numbers = InvoiceNumbers.invoiceNumbers(2026, 1).take(100_000).toList();
        assertEquals("FT-2026-100000", numbers.get(99_999));
    }

    @Test
    void sequenceResetsWhenYearChanges() {
        LazyStream<LocalDate> dates = LazyStream.of(
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 1, 2));

        assertEquals(List.of("FT-2026-000001", "FT-2026-000002", "FT-2027-000001", "FT-2027-000002"),
                InvoiceNumbers.numbersFor(dates).toList());
    }

    @Test
    void noDatesNoNumbers() {
        assertEquals(List.of(), InvoiceNumbers.numbersFor(LazyStream.empty()).toList());
    }

    @Test
    void numbersForWorksOnInfiniteDates() {
        LazyStream<LocalDate> everyDay = LazyStream.iterate(LocalDate.of(2026, 12, 30), d -> d.plusDays(1));

        assertEquals(List.of("FT-2026-000001", "FT-2026-000002", "FT-2027-000001"),
                InvoiceNumbers.numbersFor(everyDay).take(3).toList());
    }
}
