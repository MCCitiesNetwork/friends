package com.minecraftcitiesnetwork.friends.paper.name;

import com.minecraftcitiesnetwork.namebook.api.Namebook;
import java.time.Duration;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class NamebookNamesTest {

    private static final UUID ALEX = UUID.randomUUID();

    /** Answers from a fixed map, or never answers when {@code hang} is set. */
    private static final class FakeNamebook implements Namebook {

        private final boolean hang;

        FakeNamebook(boolean hang) {
            this.hang = hang;
        }

        private <T> @NotNull CompletableFuture<T> answer(@NotNull T value) {
            return this.hang ? new CompletableFuture<>() : CompletableFuture.completedFuture(value);
        }

        @Override
        public @NotNull CompletableFuture<Optional<String>> nameOf(@Nullable UUID player) {
            return answer(ALEX.equals(player) ? Optional.of("Alex") : Optional.empty());
        }

        @Override
        public @NotNull CompletableFuture<Optional<UUID>> uuidOf(@Nullable String name) {
            return answer("alex".equalsIgnoreCase(name) ? Optional.of(ALEX) : Optional.empty());
        }

        @Override
        public @NotNull CompletableFuture<Map<UUID, Optional<String>>> namesOf(@Nullable Collection<UUID> players) {
            Map<UUID, Optional<String>> result = new LinkedHashMap<>();
            if (players != null) {
                players.forEach(p -> result.put(p, ALEX.equals(p) ? Optional.of("Alex") : Optional.empty()));
            }
            return answer(result);
        }

        @Override
        public @NotNull CompletableFuture<Map<String, Optional<UUID>>> uuidsOf(@Nullable Collection<String> names) {
            return answer(Map.of());
        }
    }

    private static NamebookNames names(boolean hang) {
        return new NamebookNames(new FakeNamebook(hang), Duration.ofMillis(50), Logger.getLogger("test"));
    }

    @Test
    void namesComeFromNamebook() {
        UUID stranger = UUID.randomUUID();
        Map<UUID, Optional<String>> result = names(false).namesOf(List.of(ALEX, stranger));
        Assertions.assertEquals(Optional.of("Alex"), result.get(ALEX));
        Assertions.assertEquals(Optional.empty(), result.get(stranger));
        Assertions.assertEquals(Optional.of(ALEX), names(false).uuidOf("ALEX"));
    }

    @Test
    void aNamebookThatDoesNotAnswerInTimeMeansUnknown() {
        Map<UUID, Optional<String>> result = names(true).namesOf(List.of(ALEX));
        Assertions.assertEquals(Optional.empty(), result.get(ALEX));
        Assertions.assertEquals(Optional.empty(), names(true).uuidOf("Alex"));
    }
}
