package io.github.drophud;

import io.github.drophud.core.DropList;
import io.github.drophud.core.DropList.Row;
import io.github.drophud.core.ItemName;
import io.github.drophud.core.Rarity;
import io.github.drophud.core.WikiItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Reads the items that lie on the ground near the player. It only looks at what the server already sent. */
final class DropScanner {
	private static final WikiItems WIKI = new WikiItems();

	private DropScanner() { }

	static List<Row<ItemStack>> scan(Minecraft client, DropHudConfig config) {
		if (client.level == null || client.player == null) {
			return List.of();
		}

		List<Row<ItemStack>> found = new ArrayList<>();

		for (ItemEntity entity : client.level.getEntitiesOfClass(ItemEntity.class, client.player.getBoundingBox().inflate(config.range))) {
			double distance = client.player.distanceTo(entity);

			if (entity.isAlive() && distance <= config.range) {
				Row<ItemStack> row = row(entity, distance);

				if (row == null) {
					continue;
				}

				if (config.everything || LootWatcher.isLoot(entity)) {
					found.add(row);
				}

				String note = LootWatcher.takeNote(entity);

				if (note != null) {
					DropHudClient.LOGGER.info("{}: {}", row.name(), note);
				}
			}
		}

		return DropList.of(found, config.lowest);
	}

	/** Null for a normal Minecraft item. */
	private static Row<ItemStack> row(ItemEntity entity, double distance) {
		ItemStack stack = entity.getItem();

		if (stack.isEmpty()) {
			return null;
		}

		// The player's own loot is always listed, whatever its name is.
		boolean custom = hasOwnName(stack) || LootWatcher.hasLootGlow(entity);
		// Some servers put the name over the item instead of in it. That can also be a count over a normal
		// item, so then the wiki has to know it.
		Component name = custom ? stack.getHoverName() : entity.getCustomName();

		if (name == null) {
			return null;
		}

		String full = ItemName.readable(name.getString());
		WikiItems.Item item = WIKI.find(List.of(full, inNormalFont(name)));

		if (item != null) {
			return new Row<>(item.name(), item.rarity(), item.oneIn(), stack.getCount(), distance, stack);
		}

		return !custom || full.isEmpty() ? null : new Row<>(full, Rarity.UNKNOWN, 0, stack.getCount(), distance, stack);
	}

	private static boolean hasOwnName(ItemStack stack) {
		return stack.has(DataComponents.CUSTOM_NAME) || !new ItemStack(stack.getItem()).getItemName().equals(stack.getItemName());
	}

	/** Without the text in the pack's fonts, which can be labels and spacing around the name. */
	private static String inNormalFont(Component name) {
		StringBuilder text = new StringBuilder();
		name.visitWithoutResult((style, part) -> {
			if (style.getFont().equals(FontDescription.DEFAULT)) {
				text.append(part);
			}

			return Optional.empty();
		}, Style.EMPTY);
		return text.toString();
	}
}
