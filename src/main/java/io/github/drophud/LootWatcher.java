package io.github.drophud;

import io.github.drophud.core.LootRule;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Applies {@link LootRule} to every item the moment it appears. */
final class LootWatcher {
	/** A faster move than this in one tick is a teleport. */
	private static final double TELEPORT = 8;
	private static final int ARRIVING_TICKS = 40;
	/** Items are thrown from just below the eyes. Loot starts lower or away from the player. */
	private static final double BELOW_EYES = 0.3;

	/** Why an item on the ground is not the player's loot, by its id. Loot has an empty text. */
	private static final Map<Integer, String> SEEN = new HashMap<>();
	private static ClientLevel level;
	private static Vec3 position;
	private static int arriving = ARRIVING_TICKS;
	/** The server numbers everything in the order that it appears. */
	private static int newestItem = Integer.MIN_VALUE;
	private static int newestThisTick = Integer.MIN_VALUE;

	private LootWatcher() { }

	static void register() {
		ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity instanceof ItemEntity item) {
				appeared(Minecraft.getInstance(), item, world);
			}
		});
	}

	private static void appeared(Minecraft client, ItemEntity item, ClientLevel world) {
		boolean newest = item.getId() > newestItem;
		newestThisTick = Math.max(newestThisTick, item.getId());

		// One that left the view and came back stays what it was.
		if (client.player == null || SEEN.containsKey(item.getId())) {
			return;
		}

		double distance = client.player.distanceTo(item);
		double nearestOther = Double.POSITIVE_INFINITY;

		for (Player player : world.players()) {
			if (player != client.player && isPerson(client, player)) {
				nearestOther = Math.min(nearestOther, player.distanceTo(item));
			}
		}

		boolean here = world == level && arriving == 0 && !teleported(client);
		String whyNot = LootRule.whyNot(distance, nearestOther, isThrown(client.player, item), !here, newest);
		SEEN.put(item.getId(), whyNot == null ? "" : String.format(Locale.ROOT,
				"%s (item %.1f blocks from you, %.1f from the nearest other player)", whyNot, distance, nearestOther));
	}

	private static boolean isThrown(Player player, ItemEntity item) {
		return Math.hypot(item.getX() - player.getX(), item.getZ() - player.getZ()) < 0.5
				&& Math.abs(item.getY() - player.getEyeY() + BELOW_EYES) < 0.3;
	}

	/** Servers can make mobs and shopkeepers that look like players. */
	private static boolean isPerson(Minecraft client, Player player) {
		return player.getUUID().version() != 2 && client.getConnection() != null
				&& client.getConnection().getPlayerInfo(player.getUUID()) != null;
	}

	private static boolean teleported(Minecraft client) {
		return position == null || position.distanceTo(client.player.position()) > TELEPORT;
	}

	static void tick(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			position = null;
			SEEN.clear();
			newestThisTick = Integer.MIN_VALUE;
		}

		newestItem = newestThisTick;

		if (client.player == null) {
			return;
		}

		arriving = teleported(client) ? ARRIVING_TICKS : Math.max(0, arriving - 1);
		position = client.player.position();
	}

	static boolean isLoot(ItemEntity item) {
		return "".equals(SEEN.get(item.getId()));
	}

	/** Said once for each item, for the log. Null if there is nothing new to say. */
	static String takeReason(ItemEntity item) {
		String reason = SEEN.get(item.getId());

		if (reason == null || reason.isEmpty() || reason.equals("logged")) {
			return null;
		}

		SEEN.put(item.getId(), "logged");
		return reason;
	}
}
