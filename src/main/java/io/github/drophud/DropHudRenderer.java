package io.github.drophud;

import io.github.drophud.core.DropList.Row;
import io.github.drophud.core.Rarity;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws the list. Nothing is drawn while there are no drops. */
final class DropHudRenderer implements HudElement {
	private static final int LINE = 10;
	private static final int PAD = 4;
	private static final int ICON = 11;
	private static final int GAP = 8;
	private static final int TITLE = 0xFFFFD24A;
	private static final int GRAY = 0xFFA0A0A0;

	/** What was drawn in the last frame, for the in-game test. */
	static List<String> shown = List.of();
	/** Size in unscaled pixels, for the settings screen. */
	static int width = 130;
	static int height = 30;

	/** The place of the HUD on the screen. A saved position past the edge is pulled back in. */
	static int left(DropHudConfig config, int screenWidth) {
		return Math.clamp(config.x, 0, Math.max(0, screenWidth - Math.round(width * config.scale)));
	}

	static int top(DropHudConfig config, int screenHeight) {
		return Math.clamp(config.y, 0, Math.max(0, screenHeight - Math.round(height * config.scale)));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// These screens draw the HUD themselves, because everything behind a screen is blurred.
		if (Minecraft.getInstance().gui.screen() instanceof DropHudScreen || MenuHook.moving()) {
			return;
		}

		if (DropHudClient.config.enabled && !DropHudClient.drops.isEmpty()) {
			draw(graphics, DropHudClient.config, DropHudClient.drops);
		} else {
			shown = List.of();
		}
	}

	/** On the settings screen, also when it is off. Without drops it shows examples. */
	static void drawForSettings(GuiGraphicsExtractor graphics) {
		draw(graphics, DropHudClient.config, DropHudClient.drops.isEmpty() ? examples() : DropHudClient.drops);
	}

	private static List<Row<ItemStack>> examples() {
		return List.of(new Row<>("Example Hyper Rare", Rarity.HYPER_RARE, 0, 1, 12, new ItemStack(Items.NETHER_STAR)),
				new Row<>("Example Rare", Rarity.RARE, 0, 1, 8, new ItemStack(Items.DIAMOND)),
				new Row<>("Example Common", Rarity.COMMON, 0, 6, 3, new ItemStack(Items.GUNPOWDER)));
	}

	private static void draw(GuiGraphicsExtractor graphics, DropHudConfig config, List<Row<ItemStack>> all) {
		Font font = Minecraft.getInstance().font;
		List<Row<ItemStack>> rows = all.subList(0, Math.min(all.size(), config.maxLines));
		String title = "Drops nearby";
		String more = all.size() > rows.size() ? "+" + (all.size() - rows.size()) + " more" : null;
		int inner = font.width(title);

		for (Row<ItemStack> row : rows) {
			inner = Math.max(inner, ICON + font.width(name(row)) + GAP + font.width(distance(row)));
		}

		width = inner + PAD * 2;
		height = PAD * 2 + LINE * (rows.size() + (more == null ? 1 : 2)) - 1;

		graphics.pose().pushMatrix();
		graphics.pose().translate(left(config, graphics.guiWidth()), top(config, graphics.guiHeight()));
		graphics.pose().scale(config.scale, config.scale);
		graphics.fill(0, 0, width, height, config.panelOpacity * 255 / 100 << 24 | 0x141414);
		graphics.text(font, title, PAD, PAD, TITLE, true);
		int y = PAD + LINE;

		for (Row<ItemStack> row : rows) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(PAD, y);
			graphics.pose().scale(0.5f, 0.5f);
			graphics.item(row.icon(), 0, 0);
			graphics.pose().popMatrix();
			graphics.text(font, name(row), PAD + ICON, y, row.rarity().color, true);
			String distance = distance(row);
			graphics.text(font, distance, width - PAD - font.width(distance), y, GRAY, true);
			y += LINE;
		}

		if (more != null) {
			graphics.text(font, more, PAD + ICON, y, GRAY, true);
		}

		graphics.pose().popMatrix();
		shown = rows.stream().map(DropHudRenderer::name).toList();
	}

	private static String name(Row<ItemStack> row) {
		return row.count() > 1 ? row.name() + " x" + row.count() : row.name();
	}

	private static String distance(Row<ItemStack> row) {
		return Math.round(row.distance()) + "m";
	}
}
