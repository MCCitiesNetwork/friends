package com.minecraftcitiesnetwork.friends.paper.friend;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class PagingTest {

    @Test
    void pagesRoundUpAndNeverFallBelowOne() {
        Assertions.assertEquals(1, Paging.pages(0, 21));
        Assertions.assertEquals(1, Paging.pages(21, 21));
        Assertions.assertEquals(2, Paging.pages(22, 21));
    }

    @Test
    void aPageOutsideTheRangeIsClamped() {
        Assertions.assertEquals(1, Paging.clamp(0, 3));
        Assertions.assertEquals(3, Paging.clamp(7, 3));
        Assertions.assertEquals(2, Paging.clamp(2, 3));
    }

    @Test
    void aSliceHoldsOnePageAndThePageAfterTheEndIsEmpty() {
        List<Integer> rows = List.of(1, 2, 3, 4, 5);
        Assertions.assertEquals(List.of(3, 4), Paging.slice(rows, 2, 2));
        Assertions.assertEquals(List.of(5), Paging.slice(rows, 3, 2));
        Assertions.assertEquals(List.of(), Paging.slice(rows, 4, 2));
    }
}
