package com.example.exercises;

import com.example.exercises.LogScanner.Level;
import com.example.exercises.LogScanner.LogLine;
import com.example.fpcore.LazyStream;
import com.example.fpcore.Option;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogScannerTest {

    /** Okunan (üretilen) satır sayısını sayan lazy kaynak. size < 0 → sonsuz akış. */
    private static LazyStream<String> source(int size, IntFunction<String> line, int[] reads) {
        LazyStream<Integer> indexes = LazyStream.from(0);
        if (size >= 0) {
            indexes = indexes.takeWhile(i -> i < size);
        }
        return indexes.map(i -> {
            reads[0]++;
            return line.apply(i);
        });
    }

    /** Her 20 satırda 1 saniye ilerler (08:00:00'dan başlar); her 50. satır ERROR. */
    private static String generated(int i) {
        LocalTime time = LocalTime.of(8, 0).plusSeconds(i / 20);
        String level = i % 50 == 0 ? "ERROR" : "INFO";
        return time + (time.getSecond() == 0 && time.getNano() == 0 ? ":00" : "") + " " + level + " satır " + i;
    }

    @Test
    void parsesValidLine() {
        Option<LogLine> line = LogScanner.parse("08:15:30 ERROR Ödeme servisi zaman aşımı");
        assertTrue(line.isDefined());
        assertEquals(new LogLine(LocalTime.of(8, 15, 30), Level.ERROR, "Ödeme servisi zaman aşımı"),
                line.getOrThrow());
    }

    @Test
    void malformedLinesAreNone() {
        assertTrue(LogScanner.parse("bozuk satır").isEmpty());
        assertTrue(LogScanner.parse("").isEmpty());
        assertTrue(LogScanner.parse("25:00:00 ERROR saat geçersiz").isEmpty());
        assertTrue(LogScanner.parse("08:00:00 FATAL seviye geçersiz").isEmpty());
        assertTrue(LogScanner.parse("08:00:00 ERROR").isEmpty());
    }

    @Test
    void parseAllSkipsMalformedLines() {
        LazyStream<String> lines = LazyStream.of(
                "08:00:00 INFO başladı",
                "bozuk",
                "08:00:01 ERROR hata");
        List<Level> levels = LogScanner.parseAll(lines).map(LogLine::level).toList();
        assertEquals(List.of(Level.INFO, Level.ERROR), levels);
    }

    @Test
    void firstErrorsAfterFromInOrder() {
        LazyStream<String> lines = LazyStream.of(
                "08:59:59 ERROR erken",
                "09:00:00 ERROR tam vaktinde",
                "09:00:05 INFO bilgi",
                "bozuk satır",
                "09:01:00 ERROR ikinci",
                "09:02:00 ERROR üçüncü");

        List<String> messages = LogScanner.firstErrors(lines, LocalTime.of(9, 0), 2)
                .stream().map(LogLine::message).toList();

        assertEquals(List.of("tam vaktinde", "ikinci"), messages);
    }

    @Test
    void readsOnlyAsMuchAsNeeded() {
        int[] reads = {0};
        LazyStream<String> lines = source(1_000_000, LogScannerTest::generated, reads);

        List<LogLine> errors = LogScanner.firstErrors(lines, LocalTime.of(8, 0), 10);

        assertEquals(10, errors.size());
        assertEquals("satır 450", errors.get(9).message());
        assertTrue(reads[0] <= 600, "yalnız ~500 satır okunmalıydı, okunan: " + reads[0]);
    }

    @Test
    void dropWhileReadsLinesBeforeFromButNotMuchMore() {
        int[] reads = {0};
        LazyStream<String> lines = source(1_000_000, LogScannerTest::generated, reads);

        List<LogLine> errors = LogScanner.firstErrors(lines, LocalTime.of(9, 0), 3);

        assertEquals(LocalTime.of(9, 0), errors.get(0).time());
        assertEquals(3, errors.size());
        assertTrue(reads[0] < 73_000, "09:00 öncesi 72 000 satır + birkaç satır okunmalıydı: " + reads[0]);
    }

    @Test
    void noErrorReadsWholeStream() {
        int[] reads = {0};
        LazyStream<String> lines = source(10_000, i -> "08:00:00 INFO satır " + i, reads);

        assertEquals(List.of(), LogScanner.firstErrors(lines, LocalTime.of(8, 0), 10));
        assertEquals(10_000, reads[0]);
    }

    @Test
    void zeroLimitReadsNothing() {
        int[] reads = {0};
        LazyStream<String> lines = source(1_000_000, LogScannerTest::generated, reads);

        assertEquals(List.of(), LogScanner.firstErrors(lines, LocalTime.of(8, 0), 0));
        assertEquals(0, reads[0], "n=0 iken hiç satır okunmamalı");
    }

    @Test
    void worksOnInfiniteStream() {
        int[] reads = {0};
        LazyStream<String> lines = source(-1, LogScannerTest::generated, reads);

        assertEquals(3, LogScanner.firstErrors(lines, LocalTime.of(8, 0), 3).size());
    }
}
