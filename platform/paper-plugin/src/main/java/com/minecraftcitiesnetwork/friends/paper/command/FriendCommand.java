package com.minecraftcitiesnetwork.friends.paper.command;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.paper.action.FriendActions;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.message.MessageKeys;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /friend}: requests, friendships, status and settings in chat. Translates arguments into
 * {@link FriendActions}, which hold the calls and replies the menus share.
 */
@SuppressWarnings("UnstableApiUsage")
public final class FriendCommand {

    public static final String DESCRIPTION = "Friends, friend requests and your status";
    public static final List<String> ALIASES = List.of("friends");
    public static final String PERMISSION = "friends.command.friend";
    public static final String REMOVE_STATUS_OTHERS_PERMISSION = "friends.command.removestatus.others";
    public static final String RELOAD_PERMISSION = "friends.command.reload";

    private static final String PLAYER_ARGUMENT = "player";
    private static final String PAGE_ARGUMENT = "page";
    private static final String STATUS_ARGUMENT = "status";

    /**
     * What the command needs from the plugin.
     *
     * @param mainThread  where the reload reply is sent
     * @param onlineNames the names of online players, for suggestions
     * @param reload      reloads config.yml and messages.yml; completes with whether it worked
     */
    public record Dependencies(@NotNull FriendActions actions, @NotNull FriendReplies replies,
                               @NotNull Executor mainThread, @NotNull Supplier<Collection<String>> onlineNames,
                               @NotNull Supplier<CompletableFuture<Boolean>> reload) {
    }

    private FriendCommand() {
    }

    public static @NotNull LiteralCommandNode<CommandSourceStack> create(@NotNull Dependencies deps) {
        FriendActions actions = deps.actions();
        FriendReplies replies = deps.replies();
        return Commands.literal("friend")
                .requires(source -> source.getSender().hasPermission(PERMISSION))
                .executes(context -> help(deps, context))
                .then(Commands.literal("help").executes(context -> help(deps, context)))
                .then(targeted("add", deps, onlineSuggestions(deps), actions::sendRequest))
                .then(targeted("accept", deps, requestSuggestions(deps), actions::accept))
                .then(targeted("deny", deps, requestSuggestions(deps), actions::deny))
                .then(targeted("remove", deps, friendSuggestions(deps), actions::remove))
                .then(targeted("favourite", deps, friendSuggestions(deps), actions::toggleFavourite))
                .then(listing("list", deps, (profile, page) -> replies.friendList(profile, page,
                        actions.onlineFriends(profile)::contains)))
                .then(listing("requests", deps, replies::requestList))
                .then(Commands.literal("status")
                        .then(Commands.argument(STATUS_ARGUMENT, StringArgumentType.greedyString())
                                .executes(context -> Senders.asPlayer(context.getSource(), deps.replies(), player ->
                                        actions.setStatus(player, StringArgumentType.getString(context, STATUS_ARGUMENT))))))
                .then(Commands.literal("removestatus")
                        .executes(context -> Senders.asPlayer(context.getSource(), deps.replies(), actions::clearStatus))
                        .then(targetArgument(deps, onlineSuggestions(deps), actions::clearStatusOf)
                                .requires(source -> source.getSender().hasPermission(REMOVE_STATUS_OTHERS_PERMISSION))))
                .then(toggle("toggleinvites", Setting.ALLOW_REQUESTS, deps))
                .then(toggle("togglenotifies", Setting.NOTIFY_ON_JOIN, deps))
                .then(toggle("togglelastseen", Setting.SHOW_LAST_SEEN, deps))
                .then(Commands.literal("reload")
                        .requires(source -> source.getSender().hasPermission(RELOAD_PERMISSION))
                        .executes(context -> reload(deps, context)))
                .build();
    }

    private static int help(@NotNull Dependencies deps, @NotNull CommandContext<CommandSourceStack> context) {
        context.getSource().getSender().sendMessage(deps.replies().message(MessageKeys.HELP_LINES));
        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull LiteralArgumentBuilder<CommandSourceStack> targeted(
            @NotNull String literal, @NotNull Dependencies deps,
            @NotNull SuggestionProvider<CommandSourceStack> suggestions, @NotNull FriendActions.Targeted action) {
        return Commands.literal(literal).then(targetArgument(deps, suggestions, action));
    }

    private static @NotNull RequiredArgumentBuilder<CommandSourceStack, String> targetArgument(
            @NotNull Dependencies deps, @NotNull SuggestionProvider<CommandSourceStack> suggestions,
            @NotNull FriendActions.Targeted action) {
        return Commands.argument(PLAYER_ARGUMENT, StringArgumentType.word())
                .suggests(suggestions)
                .executes(context -> Senders.asPlayer(context.getSource(), deps.replies(), player -> deps.actions().byName(player,
                        StringArgumentType.getString(context, PLAYER_ARGUMENT), action)));
    }

    private static @NotNull LiteralArgumentBuilder<CommandSourceStack> toggle(@NotNull String literal,
                                                                             @NotNull Setting setting,
                                                                             @NotNull Dependencies deps) {
        return Commands.literal(literal)
                .executes(context -> Senders.asPlayer(context.getSource(), deps.replies(), player -> deps.actions().toggle(player, setting)));
    }

    /** A paged list: {@code /friend <literal> [page]}. */
    private static @NotNull LiteralArgumentBuilder<CommandSourceStack> listing(
            @NotNull String literal, @NotNull Dependencies deps,
            @NotNull BiFunction<FriendProfile, Integer, List<Component>> render) {
        return Commands.literal(literal)
                .executes(context -> Senders.asPlayer(context.getSource(), deps.replies(), player -> showList(deps, player, 1, render)))
                .then(Commands.argument(PAGE_ARGUMENT, IntegerArgumentType.integer(1))
                        .executes(context -> Senders.asPlayer(context.getSource(), deps.replies(), player -> showList(deps, player,
                                IntegerArgumentType.getInteger(context, PAGE_ARGUMENT), render))));
    }

    private static void showList(@NotNull Dependencies deps, @NotNull Player player, int page,
                                 @NotNull BiFunction<FriendProfile, Integer, List<Component>> render) {
        // Rendered on the main thread: the online check reads the server's player list.
        deps.actions().withProfile(player, profile -> render.apply(profile, page).forEach(player::sendMessage));
    }

    private static int reload(@NotNull Dependencies deps, @NotNull CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        deps.reload().get().thenAcceptAsync(worked -> sender.sendMessage(deps.replies().message(
                worked ? MessageKeys.RELOAD_DONE : MessageKeys.RELOAD_FAILED)), deps.mainThread());
        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull SuggestionProvider<CommandSourceStack> onlineSuggestions(@NotNull Dependencies deps) {
        return (context, builder) -> {
            String self = context.getSource().getSender().getName();
            return suggest(deps.onlineNames().get().stream().filter(name -> !name.equalsIgnoreCase(self)), builder);
        };
    }

    private static @NotNull SuggestionProvider<CommandSourceStack> friendSuggestions(@NotNull Dependencies deps) {
        return (context, builder) -> suggest(cachedOf(deps, context.getSource().getSender())
                .stream().flatMap(profile -> profile.friends().stream()).map(Friend::name), builder);
    }

    private static @NotNull SuggestionProvider<CommandSourceStack> requestSuggestions(@NotNull Dependencies deps) {
        return (context, builder) -> suggest(cachedOf(deps, context.getSource().getSender())
                .stream().flatMap(profile -> profile.incomingRequests().stream()).map(FriendRequest::senderName),
                builder);
    }

    private static @NotNull Optional<FriendProfile> cachedOf(@NotNull Dependencies deps, @NotNull CommandSender sender) {
        return sender instanceof Player player ? deps.actions().cached(player.getUniqueId()) : Optional.empty();
    }

    private static @NotNull CompletableFuture<Suggestions> suggest(@NotNull Stream<@Nullable String> names,
                                                                   @NotNull SuggestionsBuilder builder) {
        String typed = builder.getRemainingLowerCase();
        names.filter(Objects::nonNull)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
                .forEach(builder::suggest);
        return builder.buildFuture();
    }
}
