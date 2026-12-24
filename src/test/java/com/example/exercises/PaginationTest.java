package com.example.exercises;

import com.example.exercises.Pagination.Page;
import com.example.fpcore.List;
import com.example.fpcore.Result;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;

import static com.example.exercises.Pagination.paginate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginationTest {

    private static <A> java.util.List<A> toJava(List<A> list) {
        return list.foldLeft(new ArrayList<A>(), acc -> a -> {
            acc.add(a);
            return acc;
        });
    }

    private static java.util.List<Integer> javaRange(int fromInclusive, int toInclusive) {
        java.util.List<Integer> out = new ArrayList<>();
        for (int i = fromInclusive; i <= toInclusive; i++) {
            out.add(i);
        }
        return out;
    }

    private static Page<Integer> assertPage(Result<Page<Integer>> result) {
        assertTrue(result.isSuccess(), () -> "Success bekleniyordu: " + result);
        return result.getOrThrow();
    }

    private static void assertFailure(String expectedMessage, Result<Page<Integer>> result) {
        assertTrue(result.isFailure(), () -> "Failure bekleniyordu: " + result);
        assertEquals(expectedMessage, result.failureCause().getMessage());
    }

    private static final List<Integer> ITEMS_45 = List.range(1, 46);

    @Test
    void lastPartialPage() {
        Page<Integer> page = assertPage(paginate(ITEMS_45, 3, 20));

        assertEquals(javaRange(41, 45), toJava(page.items()));
        assertEquals(3, page.page());
        assertEquals(20, page.size());
        assertEquals(45, page.totalItems());
        assertEquals(3, page.totalPages());
    }

    @Test
    void firstAndMiddlePages() {
        assertEquals(javaRange(1, 20), toJava(assertPage(paginate(ITEMS_45, 1, 20)).items()));
        assertEquals(javaRange(21, 40), toJava(assertPage(paginate(ITEMS_45, 2, 20)).items()));
    }

    @Test
    void exactMultipleHasNoExtraPage() {
        Page<Integer> page = assertPage(paginate(List.range(1, 41), 2, 20));

        assertEquals(2, page.totalPages());
        assertEquals(javaRange(21, 40), toJava(page.items()));
    }

    @Test
    void pageStartsAtOne() {
        assertFailure("page 1'den başlar: 0", paginate(ITEMS_45, 0, 20));
        assertFailure("page 1'den başlar: -1", paginate(ITEMS_45, -1, 20));
    }

    @Test
    void sizeMustBePositive() {
        assertFailure("size 1-100 arası olmalı: 0", paginate(ITEMS_45, 1, 0));
    }

    @Test
    void sizeHasUpperLimit() {
        assertFailure("size 1-100 arası olmalı: 101", paginate(ITEMS_45, 1, 101));
        assertEquals(45, toJava(assertPage(paginate(ITEMS_45, 1, 100)).items()).size());
    }

    @Test
    void pageBeyondLastIsFailure() {
        assertFailure("sayfa aralık dışı: 4 (toplam 3 sayfa)", paginate(ITEMS_45, 4, 20));
    }

    @Test
    void emptyListFirstPageIsEmptyPage() {
        Page<Integer> page = assertPage(paginate(List.list(), 1, 20));

        assertTrue(page.items().isEmpty());
        assertEquals(0, page.totalItems());
        assertEquals(0, page.totalPages());
    }

    @Test
    void emptyListSecondPageIsFailure() {
        assertFailure("sayfa aralık dışı: 2 (toplam 0 sayfa)", paginate(List.list(), 2, 20));
    }

    @Test
    void largeListIsStackSafe() {
        List<Integer> items = List.range(1, 100_001);

        Page<Integer> page = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertPage(paginate(items, 5_000, 20)));

        assertEquals(javaRange(99_981, 100_000), toJava(page.items()));
        assertEquals(5_000, page.totalPages());
    }
}
