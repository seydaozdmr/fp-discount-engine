package com.example.exercises;

import com.example.fpcore.List;
import com.example.fpcore.Result;
import com.example.fpcore.TailCall;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class InstallmentPlan {

    public record Installment(int month, BigDecimal opening, BigDecimal interest,
                              BigDecimal payment, BigDecimal closing) {
    }

    record State(int month, BigDecimal balance) {
    }

    static BigDecimal interestOf(BigDecimal balance, BigDecimal monthlyRate) {
        return balance.multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
    }

    // (1) Saf tek adım: bir aylık durumdan o ayın taksit satırını üret.
    //     faiz = interestOf(balance, rate); borç = balance + faiz;
    //     ödenen = min(payment, borç)  → son ay kalan tutar kadar ödenir;
    //     closing = borç - ödenen.
    static Installment step(State state, BigDecimal monthlyRate, BigDecimal payment) {
        BigDecimal opening = state.balance();
        BigDecimal interest = interestOf(opening, monthlyRate);
        BigDecimal due = opening.add(interest);
        BigDecimal paid = payment.min(due); // son ayda taksit değil kalan tutar ödenir
        BigDecimal closing = due.subtract(paid);  // ay sonu borç
        return new Installment(state.month(), opening, interest, paid, closing);
    }

    // (2) Önce düz özyineleme: closing sıfırsa bitti, değilse bir sonraki ayla devam.
    //     Büyük planlarda StackOverflowError verir; bunu kendin gör.
    static List<Installment> planRecursive(State state, BigDecimal monthlyRate, BigDecimal payment) {
        Installment row = step(state, monthlyRate, payment);
        return row.closing.compareTo(BigDecimal.ZERO) == 0 ? List.list(row) :
                planRecursive(new State(row.month() + 1 , row.closing()),monthlyRate,payment).cons(row);
    }

    // (3) Stack-safe hâli: biriktirici (ters sıralı liste) + TailCall.call / TailCall.done.
    static TailCall<List<Installment>> go(List<Installment> acc, State state,
                                          BigDecimal monthlyRate, BigDecimal payment) {
        Installment row = step(state, monthlyRate, payment);
        List<Installment> newAcc = acc.cons(row);
        return row.closing().compareTo(BigDecimal.ZERO) == 0
                ? TailCall.done(newAcc.reverse())
                : TailCall.call(() -> go(newAcc, new State(row.month() + 1, row.closing()), monthlyRate, payment));
    }

    // (4) Giriş: taksit ilk ayın faizini karşılamıyorsa (payment <= faiz) borç hiç azalmaz
    //     → döngüye girmeden Result.failure. Aksi hâlde go(...).eval() sonucunu success ile sar.
    public static Result<List<Installment>> plan(BigDecimal principal, BigDecimal monthlyRate, BigDecimal payment) {
        BigDecimal firstInterest = interestOf(principal, monthlyRate);
        return payment.compareTo(firstInterest) <= 0
                ? Result.failure("Taksit (" + payment + ") ilk ayın faizini (" + firstInterest
                        + ") karşılamıyor; borç hiç azalmaz")
                : Result.success(go(List.list(), new State(1, principal), monthlyRate, payment).eval());
    }
}
