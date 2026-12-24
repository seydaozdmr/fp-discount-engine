package com.example.exercises;

import com.example.fpcore.Result;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Function;

public class CurrencyConverter {

    // (1) Saf, Result'tan habersiz iş fonksiyonu (curried): tutar × kur, 2 hane HALF_UP.
    //     TODO (1): null yerine lambda yaz.
    static final Function<BigDecimal, Function<BigDecimal, BigDecimal>> MULTIPLY_AND_ROUND =
            amount -> rate -> amount
                                                    .multiply(rate)
                                                    .setScale(2,RoundingMode.HALF_UP);

    // (2) İki Result'ı birleştir: Result.map2 + MULTIPLY_AND_ROUND. İçeride if yok.
    //     Başarısızlık/Empty yayılımını Result yapar; ikisi de hatalıysa tutarın hatası kazanır.
    public static Result<BigDecimal> convert(Result<BigDecimal> amount, Result<BigDecimal> rate) {
        return Result.map2(amount,rate,MULTIPLY_AND_ROUND);
    }

    // (3) Aynı iş fonksiyonunu Result dünyasına "kaldır": Result.lift2.
    //     Sonuç: Result<A> → Result<B> → Result<C> alan bir fonksiyon.
    //     TODO (3): null yerine lift2 çağrısı yaz.
    static final Function<Result<BigDecimal>, Function<Result<BigDecimal>, Result<BigDecimal>>> CONVERT_LIFTED = Result.lift2(MULTIPLY_AND_ROUND);

    // (4) Kullanıcı girdisi + kur servisi:
    //     parseAmount: null / sayı değil / 0 ya da negatif → "tutar geçersiz: <metin>" (trim'li).
    //     convertInput: parseAmount(...) ve rateService.apply(currency) sonuçlarını convert ile birleştir.
    //     Kur servisi parametre (Function) — gerçek servise bağlanma; test kendi servisini verir.
    static Result<BigDecimal> parseAmount(String text) {
        return Result.of(text, "tutar geçersiz: " + text)
                .map(String::trim)
                .flatMap(t-> Result.success(t).map(BigDecimal::new)
                .mapFailure("tutar geçersiz: " + t))
                .flatMap(a -> a.compareTo(BigDecimal.ZERO) > 0 ? Result.success(a) : Result.failure("tutar geçersiz: " + a));
    }

    public static Result<BigDecimal> convertInput(String amountText, String currency,
                                                  Function<String, Result<BigDecimal>> rateService) {
        return parseAmount(amountText)
                .flatMap(a -> rateService.apply(currency)
                        .map(r -> MULTIPLY_AND_ROUND
                                .apply(a)
                                .apply(r)));
    }
}
