package com.minecraftcitiesnetwork.friends.paper.gui;

import java.lang.reflect.Proxy;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class MenuTest {

    private final Menu menu = new Menu(fakeServer(), Component.empty());

    /** A server that only creates inventories, and inventories that ignore what is put in them. */
    private static @NotNull Server fakeServer() {
        Inventory inventory = (Inventory) Proxy.newProxyInstance(Inventory.class.getClassLoader(),
                new Class<?>[] {Inventory.class}, (proxy, method, args) -> null);
        return (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("createInventory")) {
                        return inventory;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    private static @NotNull ItemStack anyItem() {
        // The protected constructor needs no running server.
        return new ItemStack() { };
    }

    @Test
    void aSecondClickDoesNotStartTheTaskAgain() {
        AtomicInteger started = new AtomicInteger();
        this.menu.setTask(0, anyItem(), () -> {
            started.incrementAndGet();
            return new CompletableFuture<>();
        }, () -> { });

        this.menu.click(0, ClickType.LEFT);
        this.menu.click(0, ClickType.LEFT);
        Assertions.assertEquals(1, started.get());
    }
}
