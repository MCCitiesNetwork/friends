package com.minecraftcitiesnetwork.friends.core.name;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

/** Names from a map; counts namesOf calls so a test can check lookups are batched. */
public final class FakePlayerNames implements PlayerNames {

    private final Map<UUID, String> names = new HashMap<>();
    private int namesOfCalls;

    public @NotNull FakePlayerNames with(@NotNull UUID player, @NotNull String name) {
        this.names.put(player, name);
        return this;
    }

    public int namesOfCalls() {
        return this.namesOfCalls;
    }

    @Override
    public @NotNull Map<UUID, Optional<String>> namesOf(@NotNull Collection<UUID> players) {
        this.namesOfCalls++;
        Map<UUID, Optional<String>> result = new LinkedHashMap<>();
        players.forEach(player -> result.put(player, Optional.ofNullable(this.names.get(player))));
        return result;
    }

    @Override
    public @NotNull Optional<UUID> uuidOf(@NotNull String name) {
        String wanted = name.toLowerCase(Locale.ROOT);
        return this.names.entrySet().stream()
                .filter(entry -> entry.getValue().toLowerCase(Locale.ROOT).equals(wanted))
                .map(Map.Entry::getKey)
                .findFirst();
    }
}
