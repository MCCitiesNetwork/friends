package com.minecraftcitiesnetwork.friends.paper.config;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

class ConfigKeyGapsTest {

    @Test
    void aNestedKeyMissingFromTheOperatorsFileIsReportedByItsDottedPath() throws SerializationException {
        ConfigurationNode bundled = CommentedConfigurationNode.root();
        bundled.node("default-settings", "allow-requests").set(true);
        bundled.node("status-max-length").set(64);
        ConfigurationNode operator = CommentedConfigurationNode.root();
        operator.node("status-max-length").set(20);
        Assertions.assertEquals(List.of("default-settings.allow-requests"),
                ConfigKeyGaps.missingKeys(bundled, operator));
    }
}
