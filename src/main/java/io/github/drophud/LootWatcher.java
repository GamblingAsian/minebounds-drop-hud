package io.github.drophud;

import io.github.drophud.core.LootFinder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/** Tells {@link LootFinder} what happens in the game. */
final class LootWatcher {
	private static final double RANGE = 64;
	/** Items are thrown from just below the eyes. Loot starts at the mob's feet. */
	private static final double THROW_HEIGHT = 1.3;
	private static final LootFinder FINDER = new LootFinder();
	private static ClientLevel level;
	private static Map<Integer, Float> health = new HashMap<>();
	private static long now;

	private LootWatcher() { }

	static void register() {
		ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity instanceof ItemEntity && !isThrown(entity, world)) {
				FINDER.itemAppeared(entity.getId(), entity.getX(), entity.getY(), entity.getZ(), now);
			}
		});
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide() && entity instanceof LivingEntity) {
				FINDER.hitByPlayer(entity.getId(), now);
			}

			return InteractionResult.PASS;
		});
	}

	private static boolean isThrown(Entity item, ClientLevel world) {
		for (Player player : world.players()) {
			if (Math.hypot(item.getX() - player.getX(), item.getZ() - player.getZ()) < 0.5
					&& Math.abs(item.getY() - player.getY() - THROW_HEIGHT) < 0.3) {
				return true;
			}
		}

		return false;
	}

	static void tick(Minecraft client) {
		now++;

		if (client.level != level) {
			level = client.level;
			health.clear();
			FINDER.clear();
		}

		if (level == null || client.player == null) {
			return;
		}

		List<Player> others = new ArrayList<>();

		for (Player player : level.players()) {
			if (player != client.player && !isNpc(client, player)) {
				others.add(player);
			}
		}

		List<LootFinder.Mob> mobs = new ArrayList<>();
		Map<Integer, Float> healthNow = new HashMap<>();

		for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(RANGE))) {
			if (!mob.isAlive() || mob instanceof ArmorStand || mob instanceof Player player && !isNpc(client, player)) {
				continue;
			}

			Float before = health.get(mob.getId());
			healthNow.put(mob.getId(), mob.getHealth());

			if (mob.hurtTime > 0 || before != null && mob.getHealth() < before) {
				FINDER.hurt(mob.getId(), now);
			}

			double nearestOther = others.stream().mapToDouble(mob::distanceTo).min().orElse(Double.POSITIVE_INFINITY);
			mobs.add(new LootFinder.Mob(mob.getId(), mob.getX(), mob.getY(), mob.getZ(), mob.getBbWidth() / 2,
					client.player.distanceTo(mob), nearestOther));
		}

		health = healthNow;
		FINDER.tick(mobs, now);
	}

	/** Servers can make mobs that look like players. Those aren't in the player list. */
	private static boolean isNpc(Minecraft client, Player player) {
		return player instanceof AbstractClientPlayer && player != client.player && client.getConnection() != null
				&& client.getConnection().getPlayerInfo(player.getUUID()) == null;
	}

	static boolean isLoot(ItemEntity item) {
		return FINDER.isLoot(item.getId());
	}
}
