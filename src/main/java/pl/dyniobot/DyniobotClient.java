package pl.dyniobot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class DyniobotClient implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("dyniobot", "main"));

    @Override
    public void onInitializeClient() {
        KeyBinding menu = key("Otwórz menu Dyniobota", GLFW.GLFW_KEY_O);
        KeyBinding stop = key("Zatrzymaj Dyniobota", GLFW.GLFW_KEY_K);
        ClientTickEvents.START_CLIENT_TICK.register(Bot::guard);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new MenuScreen());
            while (stop.wasPressed()) Bot.stop("Zatrzymano");
            Bot.tick(mc);
        });
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding(name, InputUtil.Type.KEYSYM, code, CATEGORY));
    }
}
