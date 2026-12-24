package com.example.exercises;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class Memoizer {

    // (1) Herhangi bir fonksiyonu önbellekli hale getir: aynı girdi ikinci kez gelirse f çağrılmaz.
    //     Önbellek: ConcurrentHashMap (paralel çağrıda da güvenli). computeIfAbsent "yoksa hesapla ve koy" yapar.
    //     DİKKAT: önbellek memoize çağrıldığında BİR KEZ oluşturulmalı, dönen lambdanın içinde değil.
    public static <A, B> Function<A, B> memoize(Function<A, B> f) {
        Map<A, B> cache = new ConcurrentHashMap<>();
        return a-> cache.computeIfAbsent(a,f);
    }

    // (2) İki parametreli (curried) fonksiyonu memoize et: her seviyeyi ayrı ayrı önbellekle.
    //     Dış fonksiyon: a → (b → c). a'ya göre önbellek, dönen iç fonksiyon da b'ye göre önbellekli olmalı.
    public static <A, B, C> Function<A, Function<B, C>> memoize2(Function<A, Function<B, C>> f) {
        return memoize(a-> memoize(f.apply(a)));
    }

    // (3) Posta kodu → vergi bölgesi sorgusunu önbellekle. Girdiyi önce trim'le ki " 34000" ve "34000" aynı anahtar olsun.
    //     memoize(lookup) bir kez oluşturulmalı; trim önbellekten ÖNCE uygulanmalı.
    public static Function<String, String> cachedZoneLookup(Function<String, String> lookup) {
        Function<String, String> cached = memoize(lookup);
        return raw -> cached.apply(raw.trim());
    }
}
