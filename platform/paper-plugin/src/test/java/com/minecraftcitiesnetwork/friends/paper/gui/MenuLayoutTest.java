package com.minecraftcitiesnetwork.friends.paper.gui;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class MenuLayoutTest {

    @Test
    void friendsFillTheInnerColumnsOfTheBottomThreeRows() {
        List<Integer> slots = MenuLayout.FRIEND_SLOTS;
        Assertions.assertEquals(21, slots.size());
        Assertions.assertEquals(List.of(28, 29, 30, 31, 32, 33, 34), slots.subList(0, 7));
        Assertions.assertEquals(37, slots.get(7));
        Assertions.assertEquals(52, slots.get(20));
    }

    @Test
    void eachRequestTakesTheInnerColumnsOfOneRow() {
        Assertions.assertEquals(List.of(1, 10, 19, 28, 37), MenuLayout.REQUEST_ROWS);
    }
}
