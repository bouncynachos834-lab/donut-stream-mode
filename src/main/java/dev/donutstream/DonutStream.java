package dev.donutstream;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.util.regex.Pattern;

public class DonutStream implements ClientModInitializer {
    private static final Pattern COORDS_XYZ = Pattern.compile(
        "(?i)(?<![\\w.])(?:x[:= ]*)?-?\\d{1,8}(?:\\s*,\\s*|\\s+)(?:y[:= ]*)?-?\\d{1,4}(?:\\s*,\\s*|\\s+)(?:z[:= ]*)?-?\\d{1,8}(?!\\w)");
    private static final Pattern COORDS_XZ = Pattern.compile(
        "(?<![\\w.$])-?\\d{3,8}(?:\\s*,\\s*|\\s+)-?\\d{3,8}(?!\\w)");
    private static final Pattern MONEY = Pattern.compile("\\$\\s?\\d[\\d,.]*\\s?[KMBTkmbt]?");
    // Guesses at DonutSMP's formats; edit these if a message slips through.
    private static final Pattern PRIVATE = Pattern.compile(
        "(?i)(^\\s*(from|to)\\s+\\S+\\s*:|whispers? to|\\S+ -> \\S+|tpa(here)? request|wants to teleport)");

    @Override
    public void onInitializeClient() {
        Config.load();

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> !isPrivate(message));
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> !isPrivate(message));
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            String original = message.getString();
            String clean = original;
            if (Config.on("money")) clean = MONEY.matcher(clean).replaceAll("\\$???");
            if (Config.on("coords")) {
                clean = COORDS_XYZ.matcher(clean).replaceAll("[hidden]");
                clean = COORDS_XZ.matcher(clean).replaceAll("[hidden]");
            }
            // keep original colors and click actions unless something had to be hidden
            return clean.equals(original) ? message : Text.literal(clean);
        });

        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.donutstream.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8,
            KeyBinding.Category.create(Identifier.of("donutstream", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) {
                Config.enabled = !Config.enabled;
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("Stream mode " + (Config.enabled ? "ON" : "OFF")), true);
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            var root = ClientCommandManager.literal("stream");
            for (String key : Config.OPTIONS.keySet()) {
                root.then(ClientCommandManager.literal(key).executes(ctx -> {
                    boolean now = !Config.OPTIONS.get(key);
                    Config.OPTIONS.put(key, now);
                    Config.save();
                    ctx.getSource().sendFeedback(Text.literal("Hide " + key + ": " + (now ? "ON" : "OFF")));
                    return 1;
                }));
            }
            dispatcher.register(root);
        });
    }

    private static boolean isPrivate(Text message) {
        return Config.on("private") && PRIVATE.matcher(message.getString()).find();
    }
}
