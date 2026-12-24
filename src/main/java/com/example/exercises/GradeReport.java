package com.example.exercises;

import com.example.fpcore.List;
import com.example.fpcore.Result;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class GradeReport {

    public record Student(String name) {
    }

    public record Graded(String name, double average, Letter letter) {
    }

    public enum Letter {
        AA(90), BA(85), BB(80), CB(75), CC(70), DC(65), DD(60), FF(0);

        final double min;

        Letter(double min) {
            this.min = min;
        }
    }

    // Hazır yardımcı: map'in değer listelerini f ile dönüştürür (Graded listesi → isim listesi).
    static <K, A, B> Map<K, List<B>> mapValues(Map<K, List<A>> map, Function<A, B> f) {
        Map<K, List<B>> result = new HashMap<>();
        map.forEach((k, v) -> result.put(k, v.map(f)));
        return result;
    }

    // (1) İki listenin uzunluğu aynı mı? zipWith kısa listeye göre keser; farkı burada yakalarız.
    //     Eşitse Success(left), değilse Failure("<what> eşleşmiyor: <left> / <right>").
    static Result<Integer> sameSize(int left, int right, String what) {
        return left == right ? Result.success(left) : Result.failure(what + " eşleşmiyor: " + left + " / " + right);
    }

    // (2) Ağırlıklı ortalama: önce sameSize("not ve ağırlık sayısı"), sonra zipWith ile not×ağırlık, foldLeft ile topla.
    static Result<Double> weightedAverage(List<Integer> scores, List<Double> weights) {
        return sameSize(scores.lengthMemoized(), weights.lengthMemoized(), "not ve ağırlık sayısı")
                .map(n -> List.zipWith(scores, weights, s -> w -> s * w).foldLeft(0.0, acc -> x -> acc + x));
    }

    // (3) Ortalama → harf notu: Letter değerlerinden (yüksekten düşüğe sıralı) eşiği geçen ilkini al.
    //     if/else zinciri yazma: List.list(Letter.values()) + filter + headOption + getOrElse.
    static Letter letter(double average) {
        return List.list(Letter.values())
                .filter(l -> average >= l.min)
                .headOption()
                .getOrElse(Letter.FF);
    }

    // (4) report: öğrenci/not satırı sayısını kontrol et → zipWith ile her öğrenciyi notlandır (Result<Graded>)
    //     → List.sequence → groupBy(harf) → mapValues ile isimlere çevir.
    public static Result<Map<Letter, List<String>>> report(List<Student> students,
                                                           List<List<Integer>> grades,
                                                           List<Double> weights) {
        Result<List<Graded>> graded = sameSize(students.lengthMemoized(), grades.lengthMemoized(), "öğrenci ve not satırı sayısı")
                .flatMap(n -> List.sequence(
                        List.zipWith(students, grades,
                                s -> g -> weightedAverage(g, weights)
                                        .map(avg -> new Graded(s.name(), avg, letter(avg))))));
        return graded.map(list -> mapValues(list.groupBy(Graded::letter), Graded::name));
    }
}
