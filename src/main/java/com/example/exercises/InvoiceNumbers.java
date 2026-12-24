package com.example.exercises;

import com.example.fpcore.LazyStream;
import com.example.fpcore.Option;
import com.example.fpcore.Tuple;

import java.time.LocalDate;
import java.util.function.Function;

public class InvoiceNumbers {

    static final int MAX_SEQ = 999_999;

    // Fatura sırasında taşınan durum: kalan tarihler + son kullanılan yıl ve sıra.
    record State(LazyStream<LocalDate> dates, int year, int seq) {
    }

    // (1) Biçim: FT-<yıl>-<6 haneli sıra>. 2026, 1 → "FT-2026-000001".
    static String format(int year, int seq) {
        return String.format("FT-%d-%06d",year,seq);
    }

    // (2) unfold: tohum durumdan akış üret. f(state) None → akış biter;
    //     Some((değer, sonrakiDurum)) → değer başa, akışın devamı sonrakiDurum'dan (lazy!).
    static <A, S> LazyStream<A> unfold(S state, Function<S, Option<Tuple<A, S>>> f) {
        return f.apply(state)
                .map(t -> LazyStream.cons(() -> t._1, () -> unfold(t._2, f)))
                .getOrElse(LazyStream.empty());
    }

    // (3) Sabit yıl için numara serisi: start'tan başlar, MAX_SEQ'ten sonra BİTER (KARAR: taşma yok, seri kapanır).
    //     start < 1 → boş akış.
    public static LazyStream<String> invoiceNumbers(int year, int start) {
        return unfold(start,seq -> seq >= 1 && seq <= MAX_SEQ ?
                Option.some(new Tuple<String, Integer>(format(year,seq),seq + 1)):Option.none());
    }

    // (4) Fatura tarihleri (sıralı) için numaralar: yıl değişince sıra 1'e döner.
    //     Durum: State(kalan tarihler, son yıl, son sıra). Başlangıç: State(dates, 0, 0).
    //     Tarih kalmadıysa ya da sıra MAX_SEQ'i aştıysa akış biter.
    public static LazyStream<String> numbersFor(LazyStream<LocalDate> dates) {
        return unfold(new State(dates, 0,0), s-> s.dates().headOption()
                .map(date -> {
                    int seq = date.getYear() == s.year() ? s.seq() + 1 : 1;
                    return new Tuple<>(new State(s.dates().tail(), date.getYear(),seq),seq);
                })
                .filter(t-> t._2<=MAX_SEQ)
                .map(t -> new Tuple<>(format(t._1.year(), t._2), t._1)));
    }
}
