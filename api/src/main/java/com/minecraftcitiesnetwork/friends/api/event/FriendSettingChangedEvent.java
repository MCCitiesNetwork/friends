package com.minecraftcitiesnetwork.friends.api.event;

import com.minecraftcitiesnetwork.friends.api.Setting;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A player changed one of their settings. Fired on the main thread after the change is committed. Not cancellable:
 * it reports what happened.
 */
public final class FriendSettingChangedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final Setting setting;
    private final boolean value;

    public FriendSettingChangedEvent(@NotNull UUID player, @NotNull Setting setting, boolean value) {
        this.player = player;
        this.setting = setting;
        this.value = value;
    }

    /** @return the player */
    public @NotNull UUID player() {
        return this.player;
    }

    /** @return the setting */
    public @NotNull Setting setting() {
        return this.setting;
    }

    /** @return its new value */
    public boolean value() {
        return this.value;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
