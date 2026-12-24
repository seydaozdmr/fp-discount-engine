package com.example.exercises;

import com.example.fpcore.Result;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class EnvConfig {

    public record DbConfig(String url, int poolSize, List<String> featureFlags) {
    }

    // Okuma kaynağı parametre: testte Map verilir, uygulamada System.getenv().
    // Etki (getenv) yalnız burada, en dışta.
    public static Result<DbConfig> fromSystem() {
        return readDbConfig(System.getenv());
    }

    // (1) getString: değişken yok ya da boş/boşluk → Failure("Property <ad> not found").
    //     Varsa trim'li değer.
    static Result<String> getString(Map<String, String> env, String name) {
        String notFound = "Property " + name + " not found";
        return Result.of(env.get(name), notFound)
                .map(String::trim)
                .filter(value -> !value.isEmpty(), notFound);
    }

    // (2) getInt: getString → sayıya çevir → aralık kontrolü.
    //     Sayı değilse → "Invalid value for <ad>: <metin>"  — asıl NumberFormatException cause olarak KALMALI
    //                   (ipucu: Success.map exception'ı Failure'a çevirir; sonra mapFailure).
    //     Aralık dışı  → "Invalid value for <ad>: <sayı> (<min>-<max> arası olmalı)"
    static Result<Integer> getInt(Map<String, String> env, String name, int min, int max) {
        return getString(env,name).flatMap(text -> Result.success(text).map(Integer::valueOf)
                .mapFailure("Invalid value for " + name + ": " + text))
                .flatMap(n -> n >= min && n <= max ? Result.success(n) :
                                Result.failure("Invalid value for " + name + ": " + n + " (" + min + "-" + max + " arası olmalı)"));
    }

    // (3) getList: ZORUNLU DEĞİL. Yoksa boş liste. "a, ,b" → [a, b] (trim, boşları at).
    static Result<List<String>> getList(Map<String, String> env, String name) {
        String raw = env.getOrDefault(name, "");
        return Result.success(Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(e -> !e.isEmpty())
                .toList());
    }

    // (4) DB_URL (zorunlu, "jdbc:" ile başlamalı → "Invalid value for DB_URL: <url> (jdbc: ile başlamalı)"),
    //     DB_POOL_SIZE (zorunlu, 1-100), FEATURE_FLAGS (isteğe bağlı) → DbConfig.
    //     İlk hatada dur; alan sırası: URL, havuz, bayraklar (alıştırma 14'teki iç içe flatMap).
    public static Result<DbConfig> readDbConfig(Map<String, String> env) {
        return getString(env, "DB_URL")
                .flatMap(url -> url.startsWith("jdbc:") ?
                        Result.success(url) : Result.failure("Invalid value for DB_URL: "+url+" (jdbc: ile başlamalı)"))
                .flatMap(url -> getInt(env,"DB_POOL_SIZE",1,100)
                .flatMap(pool -> getList(env, "FEATURE_FLAGS")
                        .map(flags -> new DbConfig(url,pool,flags))));
    }
}
