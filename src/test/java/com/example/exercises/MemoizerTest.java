package com.example.exercises;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class MemoizerTest {

    /** "Pahalı" sorgu: posta kodunun ilk 2 hanesinden bölge bulur ve kaç kez çağrıldığını sayar. */
    private static Function<String, String> countingZoneLookup(AtomicInteger calls) {
        return postalCode -> {
            calls.incrementAndGet();
            return switch (postalCode.substring(0, 2)) {
                case "34" -> "MARMARA";
                case "06" -> "IC_ANADOLU";
                case "35" -> "EGE";
                default -> "DIGER";
            };
        };
    }

    @Test
    void samePostalCodeThreeTimesCallsOnce() {
        AtomicInteger calls = new AtomicInteger();
        Function<String, String> zone = Memoizer.memoize(countingZoneLookup(calls));

        assertEquals("MARMARA", zone.apply("34000"));
        assertEquals("MARMARA", zone.apply("34000"));
        assertEquals("MARMARA", zone.apply("34000"));
        assertEquals(1, calls.get());
    }

    @Test
    void twoDifferentCodesCallTwice() {
        AtomicInteger calls = new AtomicInteger();
        Function<String, String> zone = Memoizer.memoize(countingZoneLookup(calls));

        assertEquals("MARMARA", zone.apply("34000"));
        assertEquals("IC_ANADOLU", zone.apply("06100"));
        assertEquals("MARMARA", zone.apply("34000"));
        assertEquals("IC_ANADOLU", zone.apply("06100"));
        assertEquals(2, calls.get());
    }

    @Test
    void eachMemoizeCallHasItsOwnCache() {
        AtomicInteger calls = new AtomicInteger();
        Function<String, String> lookup = countingZoneLookup(calls);

        Memoizer.memoize(lookup).apply("34000");
        Memoizer.memoize(lookup).apply("34000");

        assertEquals(2, calls.get(), "iki ayrı memoize iki ayrı önbellek demek");
    }

    @Test
    void parallelCallsComputeOnce() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        Function<String, String> slow = postalCode -> {
            calls.incrementAndGet();
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return "MARMARA";
        };
        Function<String, String> zone = Memoizer.memoize(slow);

        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                tasks.add(() -> zone.apply("34000"));
            }
            for (Future<String> f : pool.invokeAll(tasks)) {
                assertEquals("MARMARA", f.get());
            }
        } finally {
            pool.shutdown();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
        assertEquals(1, calls.get(), "16 paralel çağrıda hesaplama 1 kez yapılmalı");
    }

    @Test
    void curriedFunctionIsMemoizedPerArgumentPair() {
        AtomicInteger calls = new AtomicInteger();
        Function<Integer, Function<Integer, Integer>> slowAdd = a -> b -> {
            calls.incrementAndGet();
            return a + b;
        };
        Function<Integer, Function<Integer, Integer>> add = Memoizer.memoize2(slowAdd);

        assertEquals(5, add.apply(2).apply(3));
        assertEquals(5, add.apply(2).apply(3));
        assertEquals(6, add.apply(2).apply(4));
        assertEquals(6, add.apply(3).apply(3));
        assertEquals(6, add.apply(3).apply(3));

        assertEquals(3, calls.get(), "(2,3), (2,4), (3,3) → 3 farklı çift");
    }

    @Test
    void cachedLookupTrimsBeforeCaching() {
        AtomicInteger calls = new AtomicInteger();
        Function<String, String> zone = Memoizer.cachedZoneLookup(countingZoneLookup(calls));

        assertEquals("MARMARA", zone.apply("34000"));
        assertEquals("MARMARA", zone.apply(" 34000"));
        assertEquals("MARMARA", zone.apply("34000 "));
        assertEquals("EGE", zone.apply("35000"));

        assertEquals(2, calls.get(), "boşluklu yazımlar aynı anahtar olmalı");
    }

    @Test
    void memoizingAnImpureFunctionReturnsStaleValues() {
        // Uyarı testi: memoization yalnız saf fonksiyonlarda güvenli.
        AtomicInteger clock = new AtomicInteger(100);
        Function<String, Integer> priceNow = code -> clock.get();   // dış duruma bağlı → saf değil
        Function<String, Integer> cached = Memoizer.memoize(priceNow);

        assertEquals(100, cached.apply("A"));
        clock.set(200);

        assertEquals(200, priceNow.apply("A"), "gerçek değer değişti");
        assertNotEquals(priceNow.apply("A"), cached.apply("A"), "önbellek eski değeri döndürüyor");
    }
}
