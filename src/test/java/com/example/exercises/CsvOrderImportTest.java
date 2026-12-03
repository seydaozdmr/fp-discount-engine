package com.example.exercises;

import com.example.exercises.CsvOrderImport.Order;
import com.example.fpcore.List;
import com.example.fpcore.Result;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;

import static com.example.exercises.CsvOrderImport.importCsv;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvOrderImportTest {

    private static <A> java.util.List<A> toJava(List<A> list) {
        return list.foldLeft(new ArrayList<A>(), acc -> a -> {
            acc.add(a);
            return acc;
        });
    }

    private static Order order(String id, String product, int quantity, String price) {
        return new Order(id, product, quantity, new BigDecimal(price));
    }

    private static void assertFailure(String expectedMessage, Result<List<Order>> result) {
        assertTrue(result.isFailure(), () -> "Failure bekleniyordu: " + result);
        assertEquals(expectedMessage, result.failureCause().getMessage());
    }

    @Test
    void threeValidLines() {
        Result<List<Order>> result = importCsv(List.list(
                "S1,kalem,2,12.50",
                "S2,defter,1,45.00",
                "S3,silgi,10,3.25"));

        assertTrue(result.isSuccess(), () -> "Success bekleniyordu: " + result);
        assertEquals(java.util.List.of(
                        order("S1", "kalem", 2, "12.50"),
                        order("S2", "defter", 1, "45.00"),
                        order("S3", "silgi", 10, "3.25")),
                toJava(result.getOrThrow()));
    }

    @Test
    void emptyFileIsEmptySuccess() {
        Result<List<Order>> result = importCsv(List.list());

        assertTrue(result.isSuccess());
        assertTrue(result.getOrThrow().isEmpty());
    }

    @Test
    void fieldsAreTrimmed() {
        Result<List<Order>> result = importCsv(List.list(" S1 , kalem , 2 , 12.50 "));

        assertEquals(java.util.List.of(order("S1", "kalem", 2, "12.50")), toJava(result.getOrThrow()));
    }

    @Test
    void badPriceOnSecondLine() {
        assertFailure("satır 2: fiyat geçersiz: x", importCsv(List.list(
                "S1,kalem,2,12.50",
                "S2,defter,1,x",
                "S3,silgi,10,3.25")));
    }

    @Test
    void zeroOrNegativePriceIsInvalid() {
        assertFailure("satır 1: fiyat geçersiz: 0", importCsv(List.list("S1,kalem,2,0")));
        assertFailure("satır 1: fiyat geçersiz: -5", importCsv(List.list("S1,kalem,2,-5")));
    }

    @Test
    void badQuantityReusesQuantityParserMessage() {
        assertFailure("satır 3: adet sayı olmalı: üç", importCsv(List.list(
                "S1,kalem,2,12.50",
                "S2,defter,1,45.00",
                "S3,silgi,üç,3.25")));
    }

    @Test
    void wrongColumnCount() {
        assertFailure("satır 1: 4 alan bekleniyordu, gelen 3", importCsv(List.list("S1,kalem,2")));
    }

    @Test
    void blankOrderId() {
        assertFailure("satır 2: sipariş no boş olamaz", importCsv(List.list(
                "S1,kalem,2,12.50",
                " ,defter,1,45.00")));
    }

    @Test
    void firstBadLineIsReported() {
        assertFailure("satır 2: fiyat geçersiz: x", importCsv(List.list(
                "S1,kalem,2,12.50",
                "S2,defter,1,x",
                "S3,silgi,10,3.25",
                "S4,cetvel,0,7.00")));
    }

    @Test
    void tenThousandLinesDoNotOverflowTheStack() {
        String[] lines = new String[10_000];
        for (int i = 0; i < lines.length; i++) {
            lines[i] = "S" + (i + 1) + ",kalem,1,1.00";
        }

        Result<List<Order>> result = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> importCsv(List.list(lines)));

        assertTrue(result.isSuccess(), () -> "Success bekleniyordu: " + result);
        assertEquals(10_000, toJava(result.getOrThrow()).size());
    }
}
