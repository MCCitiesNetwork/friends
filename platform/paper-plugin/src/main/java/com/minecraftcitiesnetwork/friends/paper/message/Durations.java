package com.minecraftcitiesnetwork.friends.paper.message;

import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.time.Duration;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/** Formats a duration as its largest whole unit, such as "3 days", from the {@code time.*} messages. */
public final class Durations {

    private static final long MINUTE = 60;
    private static final long HOUR = 60 * MINUTE;
    private static final long DAY = 24 * HOUR;
    private static final long YEAR = 365 * DAY;

    private Durations() {
    }

    public static @NotNull Component format(@NotNull MessageContainer messages, @NotNull Duration duration) {
        long seconds = Math.max(0, duration.getSeconds());
        if (seconds >= YEAR) {
            return count(messages, MessageKeys.TIME_YEARS_ONE, MessageKeys.TIME_YEARS_MANY, seconds / YEAR);
        }
        if (seconds >= DAY) {
            return count(messages, MessageKeys.TIME_DAYS_ONE, MessageKeys.TIME_DAYS_MANY, seconds / DAY);
        }
        if (seconds >= HOUR) {
            return count(messages, MessageKeys.TIME_HOURS_ONE, MessageKeys.TIME_HOURS_MANY, seconds / HOUR);
        }
        if (seconds >= MINUTE) {
            return count(messages, MessageKeys.TIME_MINUTES_ONE, MessageKeys.TIME_MINUTES_MANY, seconds / MINUTE);
        }
        return count(messages, MessageKeys.TIME_SECONDS_ONE, MessageKeys.TIME_SECONDS_MANY, seconds);
    }

    /** A message with a {@code <count>}, choosing the singular or plural key. */
    public static @NotNull Component count(@NotNull MessageContainer messages, @NotNull String one,
                                           @NotNull String many, long count) {
        return messages.messageFor(count == 1 ? one : many, MessageContainer.value("count", String.valueOf(count)));
    }
}
