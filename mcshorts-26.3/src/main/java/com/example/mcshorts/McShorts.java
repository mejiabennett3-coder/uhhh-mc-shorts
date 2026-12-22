package com.example.mcshorts;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class McShorts implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mcshorts", "keys"));

    private static KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping(name, code, CATEGORY));
    }

    @Override
    public void onInitializeClient() {
        KeyMapping open = key("Open / use YouTube window", InputConstants.KEY_Y);
        KeyMapping next = key("Next Short", InputConstants.KEY_DOWN);
        KeyMapping prev = key("Previous Short", InputConstants.KEY_UP);
        KeyMapping auto = key("Toggle auto scroll", InputConstants.KEY_RSHIFT);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) if (Player.open()) mc.gui.setScreen(new PlayerScreen());
            while (next.consumeClick()) Player.scroll(true);
            while (prev.consumeClick()) Player.scroll(false);
            while (auto.consumeClick()) Player.toggleAuto();
            Player.tick();
        });

        // Keeps the window on screen while you play
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mcshorts", "window"), (g, delta) -> {
            if (Minecraft.getInstance().gui.screen() == null) Player.draw(g);
        });
    }
}
