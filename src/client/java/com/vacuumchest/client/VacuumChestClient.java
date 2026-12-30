package com.vacuumchest.client;

import com.vacuumchest.client.screen.VacuumChestScreen;
import com.vacuumchest.client.screen.BlockExclusionScreen;
import com.vacuumchest.network.SyncFilterPayload;
import com.vacuumchest.network.RemoteStopPayload;
import com.vacuumchest.screen.ModScreenHandlers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import org.lwjgl.glfw.GLFW;

public class VacuumChestClient implements ClientModInitializer {
    public static KeyMapping TOGGLE_KEY;
    public static KeyMapping REMOTE_STOP_KEY;

    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModScreenHandlers.VACUUM_CHEST, VacuumChestScreen::new);
        TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vacuumchest.toggle", GLFW.GLFW_KEY_V, "category.vacuumchest"));
        REMOTE_STOP_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vacuumchest.remote_stop", GLFW.GLFW_KEY_H, "category.vacuumchest"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (REMOTE_STOP_KEY.consumeClick()) {
                if (client.player != null && client.level != null) {
                    ClientPlayNetworking.send(new RemoteStopPayload());
                }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(SyncFilterPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (context.client().screen instanceof BlockExclusionScreen screen) {
                        screen.applyServerSelection(payload.excluded());
                    }
                }));
    }
}
