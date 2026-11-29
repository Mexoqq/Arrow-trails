package com.example.arrowtrails;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ArrowTrailsClient implements ClientModInitializer {
    public static TrailConfig config;

    @Override
    public void onInitializeClient() {
        config = TrailConfig.load();
        TrailManager trails = new TrailManager();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("arrowtrails", "main"));

        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowtrails.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        KeyBinding settings = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.arrowtrails.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                config.enabled = !config.enabled;
                config.save();
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("Arrow Trails: " + (config.enabled ? "ON" : "OFF")), true);
                }
            }
            while (settings.wasPressed()) {
                client.setScreen(new TrailScreen(client.currentScreen));
            }
            trails.tick(client);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(trails::render);
    }
}
