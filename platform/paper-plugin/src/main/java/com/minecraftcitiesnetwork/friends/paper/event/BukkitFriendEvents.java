package com.minecraftcitiesnetwork.friends.paper.event;

import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.api.event.FriendRemovedEvent;
import com.minecraftcitiesnetwork.friends.api.event.FriendRequestAcceptedEvent;
import com.minecraftcitiesnetwork.friends.api.event.FriendRequestDeniedEvent;
import com.minecraftcitiesnetwork.friends.api.event.FriendRequestSentEvent;
import com.minecraftcitiesnetwork.friends.api.event.FriendSettingChangedEvent;
import com.minecraftcitiesnetwork.friends.api.event.FriendStatusChangedEvent;
import com.minecraftcitiesnetwork.friends.core.friend.FriendEvents;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.bukkit.event.Event;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Fires the API's Bukkit events. Told on the database thread; fires each event on the main thread. */
public final class BukkitFriendEvents implements FriendEvents {

    private final PluginManager pluginManager;
    private final Executor mainThread;

    public BukkitFriendEvents(@NotNull PluginManager pluginManager, @NotNull Executor mainThread) {
        this.pluginManager = pluginManager;
        this.mainThread = mainThread;
    }

    @Override
    public void requestSent(@NotNull FriendRequest request) {
        fire(new FriendRequestSentEvent(request));
    }

    @Override
    public void accepted(@NotNull UUID accepter, @NotNull UUID sender) {
        fire(new FriendRequestAcceptedEvent(accepter, sender));
    }

    @Override
    public void denied(@NotNull UUID denier, @NotNull UUID sender) {
        fire(new FriendRequestDeniedEvent(denier, sender));
    }

    @Override
    public void removed(@NotNull UUID player, @NotNull UUID friend) {
        fire(new FriendRemovedEvent(player, friend));
    }

    @Override
    public void statusChanged(@NotNull UUID player, @Nullable String status) {
        fire(new FriendStatusChangedEvent(player, status));
    }

    @Override
    public void settingChanged(@NotNull UUID player, @NotNull Setting setting, boolean value) {
        fire(new FriendSettingChangedEvent(player, setting, value));
    }

    private void fire(@NotNull Event event) {
        this.mainThread.execute(() -> this.pluginManager.callEvent(event));
    }
}
