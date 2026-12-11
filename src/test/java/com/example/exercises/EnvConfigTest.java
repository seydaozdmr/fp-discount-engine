package com.example.exercises;

import com.example.exercises.EnvConfig.DbConfig;
import com.example.fpcore.Result;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.example.exercises.EnvConfig.readDbConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvConfigTest {

    private static final String URL = "jdbc:oracle:thin:@db:1521/ECOM";

    private static Map<String, String> env(String url, String pool, String flags) {
        Map<String, String> env = new HashMap<>();
        if (url != null) env.put("DB_URL", url);
        if (pool != null) env.put("DB_POOL_SIZE", pool);
        if (flags != null) env.put("FEATURE_FLAGS", flags);
        return env;
    }

    private static void assertFailure(String expectedMessage, Result<DbConfig> result) {
        assertTrue(result.isFailure(), () -> "Failure bekleniyordu: " + result);
        assertEquals(expectedMessage, result.failureCause().getMessage());
    }

    private static DbConfig assertSuccess(Result<DbConfig> result) {
        assertTrue(result.isSuccess(), () -> "Success bekleniyordu: " + result);
        return result.getOrThrow();
    }

    @Test
    void allValuesValid() {
        DbConfig config = assertSuccess(readDbConfig(env(URL, "10", "discount-v2,new-checkout")));

        assertEquals(new DbConfig(URL, 10, List.of("discount-v2", "new-checkout")), config);
    }

    @Test
    void valuesAreTrimmed() {
        DbConfig config = assertSuccess(readDbConfig(env(" " + URL + " ", " 10 ", null)));

        assertEquals(URL, config.url());
        assertEquals(10, config.poolSize());
    }

    @Test
    void missingUrl() {
        assertFailure("Property DB_URL not found", readDbConfig(env(null, "10", null)));
    }

    @Test
    void blankUrlCountsAsMissing() {
        assertFailure("Property DB_URL not found", readDbConfig(env("   ", "10", null)));
    }

    @Test
    void urlMustBeJdbc() {
        assertFailure("Invalid value for DB_URL: mysql://db (jdbc: ile başlamalı)",
                readDbConfig(env("mysql://db", "10", null)));
    }

    @Test
    void missingPoolSize() {
        assertFailure("Property DB_POOL_SIZE not found", readDbConfig(env(URL, null, null)));
    }

    @Test
    void poolSizeNotANumberKeepsOriginalCause() {
        Result<DbConfig> result = readDbConfig(env(URL, "abc", null));

        assertFailure("Invalid value for DB_POOL_SIZE: abc", result);
        assertInstanceOf(NumberFormatException.class, result.failureCause().getCause(),
                "mapFailure asıl hatayı cause olarak saklamalı");
    }

    @Test
    void poolSizeOutOfRange() {
        assertFailure("Invalid value for DB_POOL_SIZE: 0 (1-100 arası olmalı)", readDbConfig(env(URL, "0", null)));
        assertFailure("Invalid value for DB_POOL_SIZE: 101 (1-100 arası olmalı)", readDbConfig(env(URL, "101", null)));
        assertEquals(1, assertSuccess(readDbConfig(env(URL, "1", null))).poolSize());
        assertEquals(100, assertSuccess(readDbConfig(env(URL, "100", null))).poolSize());
    }

    @Test
    void featureFlagsAreOptional() {
        assertEquals(List.of(), assertSuccess(readDbConfig(env(URL, "10", null))).featureFlags());
    }

    @Test
    void featureFlagsAreTrimmedAndBlanksDropped() {
        DbConfig config = assertSuccess(readDbConfig(env(URL, "10", " a , ,b, ")));

        assertEquals(List.of("a", "b"), config.featureFlags());
    }

    @Test
    void firstErrorInFieldOrderWins() {
        assertFailure("Property DB_URL not found", readDbConfig(env(null, "abc", null)));
    }
}
