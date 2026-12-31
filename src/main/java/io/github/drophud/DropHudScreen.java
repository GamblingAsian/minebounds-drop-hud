package io.github.drophud;

import io.github.drophud.core.Rarity;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD to move it. Buttons cycle through settings. */
final class DropHudScreen extends Screen {
	private boolean dragging;
	private double grabX;
	private double grabY;
	private int count;

	DropHudScreen() {
		super(Component.literal("MineBounds Drop HUD"));
	}

	@Override
	protected void init() {
		DropHudConfig c = DropHudClient.config;
		count = 0;
		option(() -> "HUD: " + (c.enabled ? "on" : "off"), () -> c.enabled = !c.enabled);
		option(() -> "Show: " + c.lowest.asLowest, () -> {
			// Common and up would only hide what the wiki doesn't list.
			int next = (c.lowest.ordinal() + 1) % Rarity.values().length;
			c.lowest = Rarity.values()[next == Rarity.COMMON.ordinal() ? next + 1 : next];
		});
		option(() -> "Range: " + c.range + " blocks", () -> c.range = c.range >= 64 ? 16 : c.range + 16);
		option(() -> "Most lines: " + c.maxLines, () -> c.maxLines = c.maxLines >= 20 ? 5 : c.maxLines + 5);
		option(() -> "Scale: " + c.scale, () -> c.scale = c.scale >= 2f ? 0.5f : c.scale + 0.25f);
		option(() -> "Background: " + c.panelOpacity + "%", () -> c.panelOpacity = c.panelOpacity >= 100 ? 0 : c.panelOpacity + 20);
		option(() -> "From: " + (c.everything ? "everything nearby" : "my mob only"), () -> c.everything = !c.everything);
	}

	private void option(Supplier<String> label, Runnable change) {
		int column = count % 2;
		int row = count / 2;
		count++;
		addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
			change.run();
			button.setMessage(Component.literal(label.get()));
		}).pos(width / 2 - 152 + column * 154, height - 98 + row * 22).size(150, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		DropHudRenderer.drawForSettings(graphics);
		super.extractRenderState(graphics);
		String help = "Drag the HUD to move it. Esc saves.";
		graphics.text(font, help, (width - font.width(help)) / 2, height - 112, 0xFFFFFFFF, true);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		DropHudConfig c = DropHudClient.config;
		int x = DropHudRenderer.left(c, width);
		int y = DropHudRenderer.top(c, height);

		if (event.x() >= x && event.x() <= x + DropHudRenderer.width * c.scale
				&& event.y() >= y && event.y() <= y + DropHudRenderer.height * c.scale) {
			dragging = true;
			grabX = event.x() - x;
			grabY = event.y() - y;
			return true;
		}

		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (!dragging) {
			return super.mouseDragged(event, deltaX, deltaY);
		}

		// Stop at the edges, so the saved position is where the HUD is drawn.
		DropHudConfig c = DropHudClient.config;
		c.x = (int) (event.x() - grabX);
		c.y = (int) (event.y() - grabY);
		c.x = DropHudRenderer.left(c, width);
		c.y = DropHudRenderer.top(c, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		return super.mouseReleased(event);
	}

	@Override
	public void removed() {
		DropHudClient.config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
