package com.example.exercises;

import com.example.fpcore.Result;

public class QuantityParser {

    // (1) Boşluk kontrolü: null, "" ya da yalnız boşluk → Failure("adet boş olamaz").
    //     Geçerliyse kırpılmış (trim) metni Success olarak döndür.
    static Result<String> notBlank(String raw) {
        return raw == null || raw.isBlank() ? Result.failure("adet boş olamaz") : Result.success(raw.trim());
    }

    // (2) Sayıya çevirme: exception'ı yakalayan tek yer burası.
    //     Integer.parseInt hata verirse → Failure("adet sayı olmalı: <metin>").
    //     ("99999999999" int'e sığmadığı için o da buraya düşer.)
    static Result<Integer> toInt(String text) {
        try {
            return Result.success(Integer.parseInt(text));
        } catch (NumberFormatException ex) {
            return Result.failure("adet sayı olmalı: " + text);
        }
    }

    // (3) İş kuralı: 0 ve negatif → Failure("adet pozitif olmalı: <sayı>").
    static Result<Integer> positive(int value) {
        return value > 0 ? Result.success(value) : Result.failure("adet pozitif olmalı: " + value);
    }

    // (4) Total fonksiyon: üç adımı flatMap ile zincirle. Hiçbir girdi için exception fırlatmaz,
    //     her girdiye bir Result döner.
    public static Result<Integer> parseQuantity(String raw) {
        return notBlank(raw).flatMap(QuantityParser::toInt).flatMap(QuantityParser::positive);
    }
}
