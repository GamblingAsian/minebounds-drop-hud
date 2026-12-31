package io.github.drophud;

import io.github.drophud.core.DropList.Row;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DropHudClient implements ClientModInitializer {
	public static final String MOD_ID = "drophud";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	/** Five looks a second. */
	private static final int SCAN_TICKS = 4;

	static DropHudConfig config;
	static List<Row<ItemStack>> drops = List.of();
	private static int ticks;
	private static boolean openSettings;

	@Override
	public void onInitializeClient() {
		config = DropHudConfig.load();
		AutoUpdater.start();
		LootWatcher.register();
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), new DropHudRenderer());
		ClientTickEvents.END_CLIENT_TICK.register(DropHudClient::tick);
		registerCommands();
	}

	private static void tick(Minecraft client) {
		LootWatcher.tick(client);

		if (client.level == null) {
			drops = List.of();
		} else if (++ticks % SCAN_TICKS == 0) {
			drops = DropScanner.scan(client, config);
		}

		// The chat closes after a command, and would close a screen opened by it too.
		if (openSettings) {
			openSettings = false;
			client.gui.setScreen(new DropHudScreen());
		}

		// The updater runs on its own thread, and at launch there is no chat to write to yet.
		String notice = AutoUpdater.notice;

		if (notice != null && client.player != null) {
			AutoUpdater.notice = null;
			say(notice);
		}
	}

	private static void registerCommands() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(ClientCommands.literal("drophud")
					.executes(context -> {
						openSettings = true;
						return 1;
					})
					.then(ClientCommands.literal("toggle").executes(context -> {
						config.enabled = !config.enabled;
						config.save();
						say("The HUD is " + (config.enabled ? "on" : "off"));
						return 1;
					})));
			dispatcher.register(ClientCommands.literal("updatedrophud").executes(context -> {
				say("Checking GitHub for updates...");
				AutoUpdater.checkNow();
				return 1;
			}));
		});
	}

	/** Writes to the player's own chat. Nothing is sent to the server. */
	private static void say(String text) {
		Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(
				Component.literal("[Drop HUD] ").withStyle(ChatFormatting.GOLD)
						.append(Component.literal(text).withStyle(ChatFormatting.GRAY)));
	}
}
