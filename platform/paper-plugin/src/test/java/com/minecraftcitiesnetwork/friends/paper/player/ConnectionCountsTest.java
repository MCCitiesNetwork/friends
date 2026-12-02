package com.minecraftcitiesnetwork.friends.paper.player;

import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ConnectionCountsTest {

    @Test
    void theOnlyConnectionClosingIsTheLast() {
        ConnectionCounts counts = new ConnectionCounts();
        UUID alex = UUID.randomUUID();
        counts.opened(alex);
        Assertions.assertTrue(counts.closed(alex));
    }

    /** A quick rejoin: the new login arrives before the old connection has closed. */
    @Test
    void anOldConnectionClosingAfterARejoinIsNotTheLast() {
        ConnectionCounts counts = new ConnectionCounts();
        UUID alex = UUID.randomUUID();
        counts.opened(alex);
        counts.opened(alex);
        Assertions.assertFalse(counts.closed(alex));
        Assertions.assertTrue(counts.closed(alex));
    }

    @Test
    void aCloseWithNoOpenConnectionIsTheLast() {
        Assertions.assertTrue(new ConnectionCounts().closed(UUID.randomUUID()));
    }
}
