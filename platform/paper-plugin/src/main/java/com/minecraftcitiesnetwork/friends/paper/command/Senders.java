package com.minecraftcitiesnetwork.friends.paper.command;

import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.message.MessageKeys;
import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.function.Consumer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** The player-only guard shared by the commands. */
@SuppressWarnings("UnstableApiUsage")
final class Senders {

    private Senders() {
    }

    /** Runs {@code action} for a player sender; anyone else is told the command is for players. */
    static int asPlayer(@NotNull CommandSourceStack source, @NotNull FriendReplies replies,
                        @NotNull Consumer<Player> action) {
        CommandSender sender = source.getSender();
        if (sender instanceof Player player) {
            action.accept(player);
        } else {
            sender.sendMessage(replies.message(MessageKeys.COMMON_PLAYERS_ONLY));
        }
        return Command.SINGLE_SUCCESS;
    }
}
