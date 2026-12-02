package com.minecraftcitiesnetwork.friends.core.friend;

import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Records each change it is told about, as a short line. */
final class RecordingFriendEvents implements FriendEvents {

    final List<String> recorded = new ArrayList<>();

    @Override
    public void requestSent(@NotNull FriendRequest request) {
        this.recorded.add("sent " + request.sender() + " " + request.target());
    }

    @Override
    public void accepted(@NotNull UUID accepter, @NotNull UUID sender) {
        this.recorded.add("accepted " + accepter + " " + sender);
    }

    @Override
    public void denied(@NotNull UUID denier, @NotNull UUID sender) {
        this.recorded.add("denied " + denier + " " + sender);
    }

    @Override
    public void removed(@NotNull UUID player, @NotNull UUID friend) {
        this.recorded.add("removed " + player + " " + friend);
    }

    @Override
    public void statusChanged(@NotNull UUID player, @Nullable String status) {
        this.recorded.add("status " + player + " " + status);
    }

    @Override
    public void settingChanged(@NotNull UUID player, @NotNull Setting setting, boolean value) {
        this.recorded.add("setting " + player + " " + setting + " " + value);
    }
}
