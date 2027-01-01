package io.github.drophud;

import static io.github.drophud.MenuHook.choice;
import static io.github.drophud.MenuHook.number;
import static io.github.drophud.MenuHook.toggle;

import io.github.drophud.core.Rarity;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** This mod's page in the MineBounds Mod Menu. Only loaded when that mod is installed. */
public final class MenuEntry implements Supplier<Map<String, Object>> {
	/** Common and up would only hide what the wiki doesn't list. */
	private static final List<Rarity> LOWEST = Arrays.stream(Rarity.values()).filter(rarity -> rarity != Rarity.COMMON).toList();

	@Override
	public Map<String, Object> get() {
		return MenuHook.page(() -> c().save(), MenuHook.hud(() -> c().enabled, MenuEntry::draw, MenuEntry::move,
				steps -> c().scale = MenuHook.resized(c().scale, steps, 0.5f, 2f)), List.of(
				toggle("Show HUD", () -> c().enabled, value -> c().enabled = value),
				choice("Show", LOWEST.stream().map(rarity -> rarity.asLowest).toList(), () -> LOWEST.indexOf(c().lowest),
						value -> c().lowest = LOWEST.get(value)),
				choice("From", List.of("My mob only", "Everything nearby"), () -> c().everything ? 1 : 0,
						value -> c().everything = value == 1),
				number("Range", 8, 64, 8, " blocks", () -> c().range, value -> c().range = value),
				number("Most lines", 1, 20, 1, "", () -> c().maxLines, value -> c().maxLines = value),
				number("Size", 50, 200, 5, "%", () -> Math.round(c().scale * 100), value -> c().scale = value / 100f),
				number("Background", 0, 100, 5, "%", () -> c().panelOpacity, value -> c().panelOpacity = value)));
	}

	private static DropHudConfig c() {
		return DropHudClient.config;
	}

	private static float[] draw(GuiGraphicsExtractor graphics) {
		DropHudRenderer.drawForSettings(graphics);
		return new float[] {DropHudRenderer.left(c(), graphics.guiWidth()), DropHudRenderer.top(c(), graphics.guiHeight()),
				DropHudRenderer.width * c().scale, DropHudRenderer.height * c().scale};
	}

	/** Stops at the edges, so the saved position is where the HUD is drawn. */
	private static void move(double x, double y) {
		var window = Minecraft.getInstance().getWindow();
		c().x = (int) Math.round(x);
		c().y = (int) Math.round(y);
		c().x = DropHudRenderer.left(c(), window.getGuiScaledWidth());
		c().y = DropHudRenderer.top(c(), window.getGuiScaledHeight());
	}
}
