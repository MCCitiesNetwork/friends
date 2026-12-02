package com.minecraftcitiesnetwork.friends.core.friend;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class PresenceTest {

    private static final UUID STAFF = UUID.randomUUID();
    private static final UUID VIEWER = UUID.randomUUID();

    private final Presence presence = new Presence();

    @Test
    void withoutFiltersNobodyIsHidden() {
        Assertions.assertFalse(this.presence.isHidden(STAFF));
        Assertions.assertTrue(this.presence.canSee(VIEWER, STAFF));
    }

    @Test
    void aFilterHidesItsPlayerFromThoseItDoesNotLetSee() {
        UUID seer = UUID.randomUUID();
        this.presence.add(new HidingFilter(STAFF, Set.of(seer)));
        Assertions.assertTrue(this.presence.isHidden(STAFF));
        Assertions.assertFalse(this.presence.isHidden(VIEWER));
        Assertions.assertFalse(this.presence.canSee(VIEWER, STAFF));
        Assertions.assertTrue(this.presence.canSee(seer, STAFF));
        Assertions.assertTrue(this.presence.canSee(STAFF, VIEWER));
    }

    @Test
    void oneFilterRefusingIsEnough() {
        this.presence.add(new HidingFilter(STAFF, Set.of(VIEWER)));
        this.presence.add(new HidingFilter(STAFF, Set.of()));
        Assertions.assertFalse(this.presence.canSee(VIEWER, STAFF));
    }

    @Test
    void aRemovedFilterNoLongerHides() {
        HidingFilter filter = new HidingFilter(STAFF, Set.of());
        this.presence.add(filter);
        this.presence.remove(filter);
        Assertions.assertFalse(this.presence.isHidden(STAFF));
        Assertions.assertTrue(this.presence.canSee(VIEWER, STAFF));
    }
}
