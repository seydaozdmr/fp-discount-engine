package com.example.exercises;

import com.example.fpcore.Result;
import com.example.fpcore.Validation;

public class MemberRegistration {

    public record Member(String email, String password, int age) {
    }

    static final String EMAIL_PATTERN = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
    static final int MIN_PASSWORD_LENGTH = 8;
    static final int MIN_AGE = 18;

    // (1) E-posta: null/boş → "e-posta boş olamaz";
    //     EMAIL_PATTERN'e uymuyorsa → "e-posta geçersiz: <metin>". Geçerliyse trim'li metin.
    static Result<String> validateEmail(String raw) {
        return Result.of(raw, "e-posta boş olamaz")
                .map(String::trim)
                .filter(e->!e.isEmpty(), "e-posta boş olamaz")
                .flatMap(email -> Result.of(e->e.matches(EMAIL_PATTERN),email,"e-posta geçersiz: %s"));
    }

    // (2) Şifre: null ya da MIN_PASSWORD_LENGTH'ten kısa → "şifre en az 8 karakter olmalı".
    //     Şifre mesajda gösterilmez; şifreyi trim'leme.
    static Result<String> validatePassword(String raw) {
        return Result.of(p -> p !=null && p.length() >= MIN_PASSWORD_LENGTH,raw,"şifre en az 8 karakter olmalı");
    }

    // (3) Yaş: alan içinde sırayla, ilk hatada dur (alıştırma 12'deki zincir):
    //     null/boş → "yaş boş olamaz"; sayı değilse → "yaş sayı olmalı: <metin>";
    //     MIN_AGE'den küçükse → "yaş en az 18 olmalı: <sayı>".
    static Result<Integer> validateAge(String raw) {
        return Result.of(raw, "yaş boş olamaz")
                .map(String::trim)
                .filter(text -> !text.isEmpty(), "yaş boş olamaz")
                .flatMap(MemberRegistration::parseAge)
                .flatMap(age -> Result.of(a -> a >= MIN_AGE, age, "yaş en az 18 olmalı: %s"));
    }

    static Result<Integer> parseAge(String text) {
        try {
            return Result.success(Integer.parseInt(text));
        } catch (NumberFormatException e) {
            return Result.failure("yaş sayı olmalı: " + text);
        }
    }

    // (4) Alanlar arasında hataları biriktir: her Result'ı Validation'a çevir
    //     (Validation.fromResult) ve Validation.map3 ile Member'a birleştir.
    //     Hata sırası alan sırasıyla aynı: e-posta, şifre, yaş.
    public static Validation<Member> register(String email, String password, String age) {
        return Validation.map3(
                Validation.fromResult(validateEmail(email),"e-mail hatalı"),
                Validation.fromResult(validatePassword(password)),
                Validation.fromResult(validateAge(age)),
                Member::new);
    }
}
