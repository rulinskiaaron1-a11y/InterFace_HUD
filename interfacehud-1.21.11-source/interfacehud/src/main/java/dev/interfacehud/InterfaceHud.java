package dev.interfacehud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.interfacehud.mixin.KeyMappingAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class InterfaceHud implements ClientModInitializer {
    public static KeyMapping menuKey;

    @Override
    public void onInitializeClient() {
        BindingStore.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("interfacehud", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.interfacehud.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, category));

        // START tick runs before vanilla handles keybinds, so we can claim L first.
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            boolean open = false;
            while (menuKey.consumeClick()) open = true;
            if (!open || client.screen != null) return;
            // Advancements also defaults to L: stop it from opening over our menu.
            KeyMapping advancements = client.options.keyAdvancements;
            if (((KeyMappingAccessor) advancements).interfacehud$key()
                    .equals(((KeyMappingAccessor) menuKey).interfacehud$key())) {
                while (advancements.consumeClick()) { }
            }
            client.setScreen(new HudScreen());
        });
    }
}
