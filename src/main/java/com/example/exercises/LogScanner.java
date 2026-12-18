package com.example.exercises;

import com.example.fpcore.LazyStream;
import com.example.fpcore.Option;

import java.time.LocalTime;
import java.util.List;

public class LogScanner {

    public enum Level { DEBUG, INFO, WARN, ERROR }

    public record LogLine(LocalTime time, Level level, String message) {
    }

    // (1) "08:15:30 ERROR Ödeme servisi zaman aşımı" → Some(LogLine). Bozuk satır → None.
    //     split(" ", 3) ile 3 parçaya böl; LocalTime.parse ve Level.valueOf hata fırlatabilir → yakala, None dön.
    static Option<LogLine> parse(String raw) {
        try {
            String[] parts = raw.split(" ",3);
            if (parts.length != 3){
                return Option.none();
            }
            return Option.some(new LogLine(LocalTime.parse(parts[0]),Level.valueOf(parts[1]),parts[2]));
        } catch (RuntimeException ex){
            return Option.none();
        }
    }

    // (2) Satır akışını LogLine akışına çevir; bozuk satırları atla.
    //     map(parse) → filter(dolu olanlar) → map(içini çıkar)
    static LazyStream<LogLine> parseAll(LazyStream<String> lines) {
        return lines.map(LogScanner::parse)
                .filter(Option::isDefined)
                .map(Option::getOrThrow);
    }

    // (3) from'dan önceki satırları atla (dropWhile) → yalnız ERROR (filter) → ilk n tane (take) → toList.
    //     n <= 0 ise hiç satır okumadan boş liste dön (filter ilk eşleşmeyi hemen arar!).
    public static List<LogLine> firstErrors(LazyStream<String> lines, LocalTime from, int n) {
        if (n <= 0) {
            return List.of();
        }
        return parseAll(lines).dropWhile(line -> line.time().isBefore(from))
                .filter(line -> line.level() == Level.ERROR)
                .take(n)
                .toList();
    }
}
