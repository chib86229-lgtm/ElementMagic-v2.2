package com.example.elementmagic;

import com.example.elementmagic.network.CastSkillPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class ElementMagicClient implements ClientModInitializer {
    private static final KeyMapping[] SKILL_KEYS = new KeyMapping[6];

    @Override
    public void onInitializeClient() {
        String category = "category.elementmagic.skills";
        int[] defaultKeys = {
                GLFW.GLFW_KEY_Z,
                GLFW.GLFW_KEY_X,
                GLFW.GLFW_KEY_C,
                GLFW.GLFW_KEY_V,
                GLFW.GLFW_KEY_B,
                GLFW.GLFW_KEY_F
        };

        for (int i = 0; i < 6; i++) {
            SKILL_KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                    "key.elementmagic.skill_" + (i + 1),
                    InputConstants.Type.KEYSYM,
                    defaultKeys[i],
                    category
            ));
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            for (int i = 0; i < 6; i++) {
                while (SKILL_KEYS[i].consumeClick()) {
                    ClientPlayNetworking.send(new CastSkillPayload(i + 1));
                }
            }
        });
    }
}
