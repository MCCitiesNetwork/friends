package com.minecraftcitiesnetwork.friends.core.settings;

import com.minecraftcitiesnetwork.friends.api.PlayerSettings;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class CoreSettingsTest {

    private static final DefaultPlayerSettings DEFAULTS = new DefaultPlayerSettings(true, false, true);

    @Test
    void aMissingStatusLengthMeansTheColumnWidth() {
        Assertions.assertEquals(64, new CoreSettings(DEFAULTS, 0).statusMaxLength());
    }

    @Test
    void aStatusLengthWiderThanTheColumnIsCutToTheColumn() {
        Assertions.assertEquals(64, new CoreSettings(DEFAULTS, 200).statusMaxLength());
    }

    @Test
    void aStatusLengthInRangeIsKept() {
        Assertions.assertEquals(20, new CoreSettings(DEFAULTS, 20).statusMaxLength());
    }

    @Test
    void theDefaultsBecomePlayerSettings() {
        Assertions.assertEquals(new PlayerSettings(true, false, true), DEFAULTS.toPlayerSettings());
    }
}
