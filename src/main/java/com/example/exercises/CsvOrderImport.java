package com.example.exercises;

import com.example.fpcore.List;
import com.example.fpcore.Result;

import java.math.BigDecimal;

public class CsvOrderImport {

    // Satır biçimi: "siparişNo,ürün,adet,fiyat"  ör. "S1,kalem,2,12.50"
    public record Order(String id, String product, int quantity, BigDecimal price) {
    }

    static final int COLUMN_COUNT = 4;

    // (1) Fiyat: BigDecimal'e çevrilemiyorsa ya da 0/negatifse → Failure("fiyat geçersiz: <metin>").
    static Result<BigDecimal> parsePrice(String text) {
        try {
            BigDecimal value = new BigDecimal(text);
            return value.compareTo(BigDecimal.ZERO) > 0
                    ? Result.success(value)
                    : Result.failure("fiyat geçersiz: " + text);
        } catch (NumberFormatException ex) {
            return Result.failure("fiyat geçersiz: " + text);
        }
    }

    // (2) Tek satır → Result<Order>. Sırayla, ilk hatada dur:
    //     sütun sayısı ≠ 4      → "4 alan bekleniyordu, gelen <k>"   (ipucu: line.split(",", -1))
    //     sipariş no boş         → "sipariş no boş olamaz"
    //     adet                   → QuantityParser.parseQuantity (alıştırma 12) — mesajı olduğu gibi kullan
    //     fiyat                  → parsePrice
    //     Alanlar trim'lenir. Satır numarası burada YOK; onu (3) ekler.
    static Result<Order> parseLine(String line) {
        String[] cols = line.split(",",-1);
        if (cols.length != COLUMN_COUNT) {
            return Result.failure(COLUMN_COUNT + " alan bekleniyordu, gelen "+ cols.length);
        }
        String product = cols[1].trim();

        return Result.success(cols[0].trim())
                .filter(id -> !id.isEmpty(), "sipariş no boş olamaz")
                .flatMap(id -> QuantityParser.parseQuantity(cols[2])
                        .flatMap(qty -> parsePrice(cols[3].trim())
                                .map(price -> new Order(id, product, qty, price))));

    }

    // (3) Hata mesajının başına "satır <n>: " ekle; Success'e dokunma.
    static <T> Result<T> atLine(int lineNo, Result<T> result) {
        return result.isFailure() ?
                Result.failure("satır "+lineNo+": "+ result.failureCause().getMessage()) :
                result;
    }

    // (4) Her satırı numarasıyla eşleştir (List.range + List.zipWith), parse et,
    //     sonra List<Result<Order>> → Result<List<Order>> (List.sequence ya da List.traverse).
    //     Bir satır bile bozuksa dosyanın tamamı reddedilir; ilk bozuk satır raporlanır.
    public static Result<List<Order>> importCsv(List<String> lines) {
        List<Integer> numbers = List.range(1,lines.lengthMemoized() + 1);
        List<Result<Order>> parsed = List.zipWith(numbers, lines, n -> line -> atLine(n, parseLine(line)));
        return List.sequence(parsed);

    }
}
