package io.github.drophud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.drophud.core.Rarity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Saved to config/drophud.json. */
final class DropHudConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	boolean enabled = true;
	int x = 6;
	int y = 120;
	float scale = 1f;
	/** 0 is fully transparent. */
	int panelOpacity = 40;
	int maxLines = 10;
	/** In blocks. The server may send items from less far away. */
	int range = 48;
	Rarity lowest = Rarity.UNKNOWN;
	/** Also what other mobs dropped and what players threw away. */
	boolean everything = false;

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("drophud.json");
	}

	static DropHudConfig load() {
		if (Files.exists(path())) {
			try {
				DropHudConfig loaded = GSON.fromJson(Files.readString(path()), DropHudConfig.class);

				if (loaded != null) {
					loaded.scale = Math.clamp(loaded.scale, 0.5f, 2f);
					loaded.panelOpacity = Math.clamp(loaded.panelOpacity, 0, 100);
					loaded.maxLines = Math.clamp(loaded.maxLines, 1, 50);
					loaded.range = Math.clamp(loaded.range, 1, 256);
					loaded.lowest = loaded.lowest == null ? Rarity.UNKNOWN : loaded.lowest;
					return loaded;
				}
			} catch (IOException | RuntimeException e) {
				DropHudClient.LOGGER.warn("Could not read the config, using defaults", e);
			}
		}

		return new DropHudConfig();
	}

	void save() {
		try {
			Files.writeString(path(), GSON.toJson(this));
		} catch (IOException e) {
			DropHudClient.LOGGER.warn("Could not save the config", e);
		}
	}
}
