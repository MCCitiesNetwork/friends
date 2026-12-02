package com.minecraftcitiesnetwork.friends.paper.gui;

import com.minecraftcitiesnetwork.friends.paper.message.MessageKeys;
import com.minecraftcitiesnetwork.friends.paper.message.TestMessages;
import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ItemTextTest {

    private final ItemText text = new ItemText(TestMessages.shipped());

    private static List<String> plain(List<Component> lines) {
        return lines.stream().map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }

    @Test
    void loreIsOneComponentPerLineWithValuesAsPlainText() {
        List<Component> lore = this.text.lore(MessageKeys.GUI_MAIN_REQUESTS_LORE, MessageContainer.value("count", "<red>3"));
        Assertions.assertEquals(List.of("", "Open requests", "→ <red>3"), plain(lore));
    }

    @Test
    void theSpaceBetweenAValueAndTheTextAfterItIsKept() {
        List<Component> lore = this.text.lore(MessageKeys.GUI_REQUESTS_HEAD_LORE,
                MessageContainer.markup("time", Component.text("3 seconds")));
        Assertions.assertEquals("→ 3 seconds ago", plain(lore).get(2));
    }

    @Test
    void namesAndLoreAreNotItalic() {
        Component name = this.text.name(MessageKeys.GUI_MAIN_SETTINGS);
        Assertions.assertEquals(TextDecoration.State.FALSE, name.decoration(TextDecoration.ITALIC));
        this.text.lore(MessageKeys.GUI_SETTINGS_NOTIFY_ON_LORE).forEach(line ->
                Assertions.assertEquals(TextDecoration.State.FALSE, line.decoration(TextDecoration.ITALIC)));
    }
}
