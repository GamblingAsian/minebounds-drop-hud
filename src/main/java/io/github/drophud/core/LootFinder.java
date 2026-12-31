package io.github.drophud.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds out which items on the ground came from the player's mob. The server doesn't say it, so an item counts when it
 * appears where that mob dies, at that moment. All times are in ticks.
 */
public final class LootFinder {
	/** Loot can land a little before the game sees the death, and some of it later. */
	private static final int BEFORE_DEATH = 10;
	private static final int AFTER_DEATH = 40;
	private static final double REACH = 3;
	private static final double REACH_UP = 4;
	/** How long a hit counts as fighting. */
	private static final int FIGHTING = 200;

	/**
	 * A living mob.
	 *
	 * @param radius half of its width
	 * @param distance to the player
	 * @param nearestOther from the mob to the nearest other player, or infinite
	 */
	public record Mob(int id, double x, double y, double z, double radius, double distance, double nearestOther) { }

	private record Spot(double x, double y, double z, double reach, long time) { }

	private Map<Integer, Mob> alive = Map.of();
	private final Map<Integer, Long> hurt = new HashMap<>();
	private final Map<Integer, Long> hitByPlayer = new HashMap<>();
	private final List<Spot> deaths = new ArrayList<>();
	private final Map<Integer, Spot> newItems = new HashMap<>();
	private final Set<Integer> loot = new HashSet<>();

	/** A mob lost health, whoever did it. */
	public void hurt(int mob, long now) {
		hurt.put(mob, now);
	}

	/** The player hit it by hand. */
	public void hitByPlayer(int mob, long now) {
		hitByPlayer.put(mob, now);
		hurt.put(mob, now);
	}

	public void itemAppeared(int id, double x, double y, double z, long now) {
		newItems.put(id, new Spot(x, y, z, 0, now));
	}

	/** Call every tick with all living mobs around. */
	public void tick(Collection<Mob> mobs, long now) {
		Map<Integer, Mob> current = new HashMap<>();
		mobs.forEach(mob -> current.put(mob.id(), mob));

		for (Mob mob : alive.values()) {
			if (!current.containsKey(mob.id()) && isMine(mob, now)) {
				deaths.add(new Spot(mob.x(), mob.y(), mob.z(), REACH + mob.radius(), now));
			}
		}

		alive = current;
		newItems.forEach((id, item) -> {
			if (deaths.stream().anyMatch(death -> isFrom(item, death))) {
				loot.add(id);
			}
		});
		newItems.keySet().removeAll(loot);
		newItems.values().removeIf(item -> now - item.time > BEFORE_DEATH + AFTER_DEATH);
		deaths.removeIf(death -> now - death.time > AFTER_DEATH + BEFORE_DEATH);
		hurt.values().removeIf(time -> now - time > FIGHTING);
		hitByPlayer.values().removeIf(time -> now - time > FIGHTING);
	}

	/**
	 * Whether a mob that just died was the player's: one they hit, or else the closest of those being fought, unless
	 * someone else stood closer to it. Mobs that nobody fights, such as pets and shopkeepers, don't count as closest.
	 */
	private boolean isMine(Mob mob, long now) {
		if (hitByPlayer.containsKey(mob.id())) {
			return true;
		}

		return mob.distance() <= mob.nearestOther() && alive.values().stream()
				.filter(other -> other.id() == mob.id() || hurt.containsKey(other.id()))
				.min(Comparator.comparingDouble(Mob::distance)).orElseThrow().id() == mob.id();
	}

	private static boolean isFrom(Spot item, Spot death) {
		long after = item.time - death.time;
		return after >= -BEFORE_DEATH && after <= AFTER_DEATH && Math.abs(item.y - death.y) <= REACH_UP
				&& Math.hypot(item.x - death.x, item.z - death.z) <= death.reach;
	}

	public boolean isLoot(int item) {
		return loot.contains(item);
	}

	/** For another world. */
	public void clear() {
		alive = Map.of();
		hurt.clear();
		hitByPlayer.clear();
		deaths.clear();
		newItems.clear();
		loot.clear();
	}
}
