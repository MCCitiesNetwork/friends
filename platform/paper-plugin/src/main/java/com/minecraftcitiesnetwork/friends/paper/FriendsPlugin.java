package com.minecraftcitiesnetwork.friends.paper;

import com.minecraftcitiesnetwork.friends.api.FriendsApi;
import com.minecraftcitiesnetwork.friends.core.friend.FriendCache;
import com.minecraftcitiesnetwork.friends.core.friend.FriendService;
import com.minecraftcitiesnetwork.friends.core.friend.Presence;
import com.minecraftcitiesnetwork.friends.core.friend.PresenceNotices;
import com.minecraftcitiesnetwork.friends.core.name.PlayerNames;
import com.minecraftcitiesnetwork.friends.core.settings.CoreSettings;
import com.minecraftcitiesnetwork.friends.core.settings.DatabaseSettings;
import com.minecraftcitiesnetwork.friends.core.storage.FriendsDatabase;
import com.minecraftcitiesnetwork.friends.paper.action.FriendActions;
import com.minecraftcitiesnetwork.friends.paper.command.FriendCommand;
import com.minecraftcitiesnetwork.friends.paper.command.MenuCommand;
import com.minecraftcitiesnetwork.friends.paper.config.ChatSettings;
import com.minecraftcitiesnetwork.friends.paper.config.ConfigFiles;
import com.minecraftcitiesnetwork.friends.paper.event.BukkitFriendEvents;
import com.minecraftcitiesnetwork.friends.paper.gui.GuiPack;
import com.minecraftcitiesnetwork.friends.paper.gui.MenuListener;
import com.minecraftcitiesnetwork.friends.paper.gui.Menus;
import com.minecraftcitiesnetwork.friends.paper.gui.NexoPackHook;
import com.minecraftcitiesnetwork.friends.paper.gui.SkinListener;
import com.minecraftcitiesnetwork.friends.paper.gui.Skins;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.name.NamebookNames;
import com.minecraftcitiesnetwork.friends.paper.name.ServerCacheNames;
import com.minecraftcitiesnetwork.friends.paper.placeholder.FriendPlaceholders;
import com.minecraftcitiesnetwork.friends.paper.placeholder.FriendsExpansion;
import com.minecraftcitiesnetwork.friends.paper.player.FriendNotifier;
import com.minecraftcitiesnetwork.friends.paper.player.PlayerConnectionListener;
import com.minecraftcitiesnetwork.friends.paper.player.Visibility;
import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.logging.Level;
import net.kyori.adventure.audience.Audience;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;

@SuppressWarnings("UnstableApiUsage")
public final class FriendsPlugin extends JavaPlugin {

    /** Skins kept for the menus' heads; each holds about 2 KB. */
    private static final int SKIN_CAPACITY = 2000;

    private static final long SHUTDOWN_TIMEOUT_SECONDS = 10;

    private final AtomicReference<CoreSettings> settings = new AtomicReference<>();
    private final AtomicReference<ChatSettings> chatSettings = new AtomicReference<>();
    private final MessageContainer messages = new MessageContainer();
    private ConfigFiles files;
    private FriendsDatabase database;
    private ExecutorService databaseExecutor;
    private FriendService service;

    @Override
    public void onEnable() {
        this.files = new ConfigFiles(getDataFolder().toPath(), getClass().getClassLoader(), getLogger());
        DatabaseSettings databaseSettings;
        try {
            databaseSettings = this.files.load("database.yml", DatabaseSettings.class);
            loadReloadable().apply();
        } catch (IOException ex) {
            getLogger().log(Level.SEVERE, "Could not load the config files; disabling.", ex);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            this.database = FriendsDatabase.open(databaseSettings, getLogger());
        } catch (SQLException | RuntimeException ex) {
            getLogger().log(Level.SEVERE, "Could not open the database at " + databaseSettings.url()
                    + "; check database.yml. Disabling.", ex);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // One thread: every database operation then runs after the one before it (see FriendService).
        ClassLoader pluginClassLoader = getClass().getClassLoader();
        this.databaseExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "Friends database");
            thread.setContextClassLoader(pluginClassLoader);
            return thread;
        });

        Executor mainThread = getServer().getScheduler().getMainThreadExecutor(this);
        Clock clock = Clock.systemUTC();
        Function<UUID, Optional<Audience>> onlinePlayers = uuid -> Optional.ofNullable(getServer().getPlayer(uuid));
        FriendReplies replies = new FriendReplies(this.messages, this.chatSettings, clock);
        // The filters other plugins register through the API: who may know that a player is online.
        Presence presence = new Presence();
        Visibility visibility = Visibility.of(onlinePlayers, presence);
        FriendCache cache = new FriendCache();
        FriendNotifier notifier = new FriendNotifier(cache::get, replies, this.chatSettings, onlinePlayers, visibility);
        PresenceNotices notices = (player, joined, recipients) ->
                mainThread.execute(() -> notifier.announce(player, joined, recipients));
        this.service = new FriendService(this.database, cache, playerNames(),
                new BukkitFriendEvents(getServer().getPluginManager(), mainThread), presence, notices,
                this.databaseExecutor, clock, this.settings, getLogger());
        getServer().getServicesManager().register(FriendsApi.class, this.service, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(
                new PlayerConnectionListener(this.service, getLogger()), this);
        getServer().getPluginManager().registerEvents(notifier, this);
        FriendActions actions = new FriendActions(this.service, replies, mainThread, onlinePlayers, visibility);
        FriendCommand.Dependencies commandDependencies = new FriendCommand.Dependencies(actions, replies, mainThread,
                () -> getServer().getOnlinePlayers().stream().map(Player::getName).toList(), this::reload);
        Skins skins = new Skins(uuid -> getServer().createProfile(uuid).update(), clock, SKIN_CAPACITY);
        Menus menus = new Menus(getServer(), actions, replies, this.messages, skins, mainThread);
        getServer().getPluginManager().registerEvents(new MenuListener(menus), this);
        getServer().getPluginManager().registerEvents(new SkinListener(skins), this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(FriendCommand.create(commandDependencies), FriendCommand.DESCRIPTION,
                    FriendCommand.ALIASES);
            event.registrar().register(MenuCommand.create(menus, replies), MenuCommand.DESCRIPTION);
        });

        GuiPack pack = new GuiPack(getDataFolder().toPath().resolve("pack"), getLogger());
        pack.extract(getFile().toPath());
        // Nexo loads first (paper-plugin.yml), so it is already enabled when it is installed at all.
        if (getServer().getPluginManager().isPluginEnabled("Nexo")) {
            getServer().getPluginManager().registerEvents(new NexoPackHook(pack.packFolder().toFile()), this);
            getLogger().info("The GUI resource pack will be added to Nexo's pack.");
        } else {
            getLogger().info("Nexo is not installed; the menus will show without their artwork.");
        }

        // Like Nexo, PlaceholderAPI loads first when installed; its types are only named in this branch.
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            FriendPlaceholders placeholders = new FriendPlaceholders(this.service::cached, visibility,
                    this.messages, clock);
            new FriendsExpansion(placeholders, getPluginMeta().getVersion()).register();
            getLogger().info("Registered the %friends_*% placeholders.");
        }

        // Players already online after a reload have no cached profile yet. Their sessions start a
        // tick later: a hiding plugin depends on Friends, so it registers its filter after this.
        List<UUID> alreadyOnline = new ArrayList<>();
        for (Player player : getServer().getOnlinePlayers()) {
            this.service.load(player.getUniqueId(), player.getName());
            alreadyOnline.add(player.getUniqueId());
        }
        // Only these: a player who joins in the meantime starts their session through the listener.
        mainThread.execute(() -> alreadyOnline.forEach(this.service::arrived));
    }

    /**
     * Reloads config.yml and messages.yml on the database thread, the plugin's only pool. Every file
     * is parsed before anything is swapped, so a broken file leaves the old settings in force.
     * Database settings are not reloadable.
     */
    private @NotNull CompletableFuture<Boolean> reload() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                loadReloadable().apply();
                return true;
            } catch (IOException ex) {
                getLogger().log(Level.WARNING, "Reload failed; keeping the previous settings.", ex);
                return false;
            }
        }, this.databaseExecutor);
    }

    /** config.yml and messages.yml, parsed and waiting to be put in place. */
    private record Reloadable(@NotNull CoreSettings core, @NotNull ChatSettings chat,
                              @NotNull ConfigurationNode messages, @NotNull FriendsPlugin plugin) {

        void apply() {
            this.plugin.settings.set(this.core);
            this.plugin.chatSettings.set(this.chat);
            this.plugin.messages.load(this.messages);
        }
    }

    /** Parses every reloadable file before anything is applied, so a broken file changes nothing. */
    private @NotNull Reloadable loadReloadable() throws IOException {
        String fileName = "config.yml";
        ConfigurationNode config = this.files.node(fileName);
        return new Reloadable(ConfigFiles.read(config, CoreSettings.class, fileName),
                ConfigFiles.read(config, ChatSettings.class, fileName), this.files.messagesNode(), this);
    }

    /**
     * Namebook when it is installed and registered, the server's user cache otherwise.
     * {@link NamebookNames} is only named after the presence check, so its class, and Namebook's,
     * never load on a server without Namebook.
     */
    private @NotNull PlayerNames playerNames() {
        if (getServer().getPluginManager().getPlugin("Namebook") != null) {
            try {
                PlayerNames namebook = NamebookNames.find(getServer().getServicesManager(), getLogger());
                if (namebook != null) {
                    getLogger().info("Player names come from Namebook.");
                    return namebook;
                }
                getLogger().warning("Namebook is installed but has not registered its service.");
            } catch (LinkageError ex) {
                getLogger().log(Level.WARNING, "Namebook is installed but its API could not be loaded.", ex);
            }
        } else {
            getLogger().info("Namebook is not installed.");
        }
        getLogger().info("Player names come from the server's user cache.");
        return new ServerCacheNames(getServer());
    }

    @Override
    public void onDisable() {
        if (this.service == null) {
            return;
        }
        this.service.unloadAll();
        // shutdown, not shutdownNow: the queued unloads still record each player's last-seen time.
        this.databaseExecutor.shutdown();
        try {
            if (!this.databaseExecutor.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                getLogger().severe("The database thread did not finish in time; stopping it.");
                this.databaseExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            getLogger().log(Level.SEVERE, "Interrupted while waiting for the database thread.", ex);
            this.databaseExecutor.shutdownNow();
        }
        this.database.close();
    }
}
