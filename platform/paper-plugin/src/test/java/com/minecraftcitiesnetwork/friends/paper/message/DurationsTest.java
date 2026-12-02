package com.minecraftcitiesnetwork.friends.paper.message;

import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.time.Duration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DurationsTest {

    private static final MessageContainer MESSAGES = TestMessages.shipped();

    private static String format(Duration duration) {
        return PlainTextComponentSerializer.plainText().serialize(Durations.format(MESSAGES, duration));
    }

    @Test
    void theLargestWholeUnitIsShown() {
        Assertions.assertEquals("59 seconds", format(Duration.ofSeconds(59)));
        Assertions.assertEquals("1 hour", format(Duration.ofMinutes(119)));
        Assertions.assertEquals("2 days", format(Duration.ofHours(49)));
        Assertions.assertEquals("1 year", format(Duration.ofDays(400)));
    }

    @Test
    void aNegativeDurationIsZeroSeconds() {
        Assertions.assertEquals("0 seconds", format(Duration.ofSeconds(-5)));
    }
}
