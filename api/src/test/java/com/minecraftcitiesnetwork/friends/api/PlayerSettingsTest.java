package com.minecraftcitiesnetwork.friends.api;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class PlayerSettingsTest {

    @Test
    void withChangesOnlyTheNamedSetting() {
        PlayerSettings all = new PlayerSettings(true, true, true);
        Assertions.assertEquals(new PlayerSettings(false, true, true), all.with(Setting.ALLOW_REQUESTS, false));
        Assertions.assertEquals(new PlayerSettings(true, false, true), all.with(Setting.NOTIFY_ON_JOIN, false));
        Assertions.assertEquals(new PlayerSettings(true, true, false), all.with(Setting.SHOW_LAST_SEEN, false));
    }
}
