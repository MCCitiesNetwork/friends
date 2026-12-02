package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.Setting;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class FriendEventsTest extends FriendServiceTestBase {

    @Test
    void eachChangeIsReportedOnceAfterItHappens() {
        UUID alex = player("Alex");
        UUID sam = player("Sam");
        UUID kim = player("Kim");
        this.service.sendRequest(alex, sam).join();
        this.service.accept(sam, alex).join();
        this.service.sendRequest(kim, alex).join();
        this.service.deny(alex, kim).join();
        this.service.remove(alex, sam).join();
        this.service.setStatus(alex, "afk").join();
        this.service.setSetting(alex, Setting.NOTIFY_ON_JOIN, false).join();

        Assertions.assertEquals(List.of(
                "sent " + alex + " " + sam,
                "accepted " + sam + " " + alex,
                "sent " + kim + " " + alex,
                "denied " + alex + " " + kim,
                "removed " + alex + " " + sam,
                "status " + alex + " afk",
                "setting " + alex + " NOTIFY_ON_JOIN false"), this.events.recorded);
    }

    @Test
    void nothingIsReportedWhenNothingChanged() {
        UUID alex = player("Alex");
        UUID sam = player("Sam", false, true);
        this.service.sendRequest(alex, sam).join();
        this.service.deny(alex, sam).join();
        this.service.accept(alex, sam).join();
        this.service.remove(alex, sam).join();
        this.service.setStatus(alex, "x".repeat(65)).join();

        Assertions.assertTrue(this.events.recorded.isEmpty(), this.events.recorded.toString());
    }
}
