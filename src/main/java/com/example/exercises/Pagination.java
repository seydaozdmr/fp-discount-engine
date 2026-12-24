package com.example.exercises;

import com.example.fpcore.List;
import com.example.fpcore.Result;

public class Pagination {

    public record Page<T>(List<T> items, int page, int size, int totalItems, int totalPages) {
    }

    static final int MAX_SIZE = 100;

    // (1) Listenin [from, from+count) dilimi. fpcore List'te take yok:
    //     drop(from) ile baştan at, splitAt(count) ile ikiye böl, ilk parçayı (_1) al.
    static <T> List<T> slice(List<T> items, int from, int count) {
        return items.drop(from).splitAt(count)._1;
    }

    // (2) Toplam sayfa: yukarı yuvarlanan bölme. 45/20 → 3, 40/20 → 2, 0/20 → 0. double kullanma.
    static int totalPages(int totalItems, int size) {
        return (totalItems + size - 1 ) / size;
    }

    // (3) Parametre doğrulama:
    //     page < 1               → "page 1'den başlar: <page>"
    //     size < 1 ya da > 100   → "size 1-100 arası olmalı: <size>"
    static Result<Integer> validPage(int page) {
        return page >= 1 ? Result.success(page) : Result.failure("page 1'den başlar: " + page);
    }

    static Result<Integer> validSize(int size) {
        return size >= 1 && size <=100 ? Result.success(size) : Result.failure("size 1-" + MAX_SIZE + " arası olmalı: " + size);
    }

    // (4) paginate: page ve size'ı doğrula → toplam sayfayı hesapla → sayfa aralıkta mı? → dilimi al → Page.
    //     KARAR: son sayfadan sonrası Failure("sayfa aralık dışı: <page> (toplam <n> sayfa)").
    //     İstisna: boş listede 1. sayfa geçerli, boş Page döner (totalPages = 0).
    public static <T> Result<Page<T>> paginate(List<T> items, int page, int size) {
        int total = items.lengthMemoized();
        return validPage(page).flatMap(p ->
                validSize(size).flatMap(s -> {
                    int pages = totalPages(total, size);
                    return p <= Math.max(pages, 1) ?
                            Result.success(new Page<>(slice(items,(p - 1) * s,s),p,s,total,pages))
                            :Result.failure("sayfa aralık dışı: " + p + " (toplam " + pages + " sayfa)");
                }));
    }
}
