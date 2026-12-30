package dev.plutoclient.shulkermanifest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public final class Client implements ClientModInitializer {
    private boolean requested;
    private final Tool tool = new Tool();

    @Override public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.shulkermanifest.open", GLFW.GLFW_KEY_UNKNOWN, "key.categories.misc"));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("shulkermanifest").executes(context -> {
                requested = true;
                return 1;
            })));
        // Wait for chat to close before assigning the replacement screen.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) requested = true;
            if (requested) {
                requested = false;
                if (mc.currentScreen == null && mc.player != null) mc.setScreen(tool);
            }
        });
        System.getLogger("ShulkerManifest").log(System.Logger.Level.INFO, "ShulkerManifest 1.0.0 registered /shulkermanifest and key binding");
    }
}
