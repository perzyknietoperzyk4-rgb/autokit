package pl.autokit;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class AutoKitClient implements ClientModInitializer {

	// Ustawienia (zapisywane w config/autokit.properties)
	private static String command = "kit";   // komenda bez ukosnika
	private static int intervalSeconds = 60; // co ile sekund
	private static boolean enabled = false;

	private static int tickCounter = 0;
	private static KeyBinding toggleKey;

	private static final Path CONFIG_PATH =
			FabricLoader.getInstance().getConfigDir().resolve("autokit.properties");

	@Override
	public void onInitializeClient() {
		loadConfig();

		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.autokit.toggle",
				InputUtil.Type.KEYSYM,
				GLFW.GLFW_KEY_K,
				"key.categories.autokit"
		));

		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

		// /autokit on|off|interval <sekundy>|command <tekst>|status
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommandManager.literal("autokit")
						.then(ClientCommandManager.literal("on").executes(ctx -> {
							setEnabled(true);
							return 1;
						}))
						.then(ClientCommandManager.literal("off").executes(ctx -> {
							setEnabled(false);
							return 1;
						}))
						.then(ClientCommandManager.literal("status").executes(ctx -> {
							ctx.getSource().sendFeedback(Text.literal(
									"[AutoKit] " + (enabled ? "WLACZONY" : "wylaczony")
											+ " | komenda: /" + command
											+ " | co " + intervalSeconds + "s"));
							return 1;
						}))
						.then(ClientCommandManager.literal("interval")
								.then(ClientCommandManager.argument("sekundy", IntegerArgumentType.integer(1, 86400))
										.executes(ctx -> {
											intervalSeconds = IntegerArgumentType.getInteger(ctx, "sekundy");
											tickCounter = 0;
											saveConfig();
											ctx.getSource().sendFeedback(Text.literal(
													"[AutoKit] Interwal: co " + intervalSeconds + "s"));
											return 1;
										})))
						.then(ClientCommandManager.literal("command")
								.then(ClientCommandManager.argument("tekst", StringArgumentType.greedyString())
										.executes(ctx -> {
											String text = StringArgumentType.getString(ctx, "tekst").trim();
											if (text.startsWith("/")) text = text.substring(1);
											command = text;
											saveConfig();
											ctx.getSource().sendFeedback(Text.literal(
													"[AutoKit] Komenda: /" + command));
											return 1;
										})))
				));
	}

	private void onTick(MinecraftClient client) {
		while (toggleKey.wasPressed()) {
			setEnabled(!enabled);
		}

		if (!enabled) return;
		if (client.player == null || client.getNetworkHandler() == null) {
			// nie jestesmy na serwerze (menu / ladowanie) - licznik stoi
			return;
		}

		tickCounter++;
		if (tickCounter >= intervalSeconds * 20) {
			tickCounter = 0;
			client.getNetworkHandler().sendChatCommand(command);
		}
	}

	private static void setEnabled(boolean value) {
		enabled = value;
		tickCounter = 0;
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null) {
			client.player.sendMessage(Text.literal(
					"[AutoKit] " + (enabled
							? "WLACZONY - /" + command + " co " + intervalSeconds + "s"
							: "wylaczony")), false);
		}
		// Pierwsze wyslanie od razu po wlaczeniu
		if (enabled && client.player != null && client.getNetworkHandler() != null) {
			client.getNetworkHandler().sendChatCommand(command);
		}
	}

	private static void loadConfig() {
		if (!Files.exists(CONFIG_PATH)) {
			saveConfig();
			return;
		}
		try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
			Properties p = new Properties();
			p.load(in);
			command = p.getProperty("command", command);
			intervalSeconds = Integer.parseInt(p.getProperty("intervalSeconds", String.valueOf(intervalSeconds)));
		} catch (IOException | NumberFormatException e) {
			System.err.println("[AutoKit] Blad wczytywania configu: " + e.getMessage());
		}
	}

	private static void saveConfig() {
		Properties p = new Properties();
		p.setProperty("command", command);
		p.setProperty("intervalSeconds", String.valueOf(intervalSeconds));
		try (OutputStream out = Files.newOutputStream(CONFIG_PATH)) {
			p.store(out, "AutoKit - komenda bez ukosnika, interwal w sekundach");
		} catch (IOException e) {
			System.err.println("[AutoKit] Blad zapisu configu: " + e.getMessage());
		}
	}
}
