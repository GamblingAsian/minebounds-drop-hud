package io.github.drophud.core;

/**
 * Guesses whether an item that just appeared is the player's loot, for items without the white glow that MineBounds
 * gives to loot. Without it, nothing says where an item came from, and
 * its mobs can be models that the game doesn't know as mobs. So this goes by who is around: what someone else throws or
 * earns lands closer to them than to the player.
 */
public final class LootRule {
	/** Weapons reach 16 blocks. */
	static final double REACH = 24;
	/** Closer than this, an item can't have come into view by walking up to it. */
	static final double SURELY_NEW = 10;

	private LootRule() { }

	/**
	 * @param distance from the player to the item
	 * @param nearestOther from the nearest other player to the item, or infinite
	 * @param thrown whether it started at the player's own hands
	 * @param arriving whether the player just joined or teleported, so that everything around appears at once
	 * @param newest whether no item seen before is newer
	 * @return why it is not the player's loot, or null if it is
	 */
	public static String whyNot(double distance, double nearestOther, boolean thrown, boolean arriving, boolean newest) {
		if (arriving) {
			return "it was there when you arrived";
		} else if (thrown) {
			return "you threw it";
		} else if (nearestOther < distance) {
			return "another player was closer";
		} else if (distance > REACH) {
			return "it is too far away";
		} else if (distance > SURELY_NEW && !newest) {
			return "it was already lying there";
		}

		return null;
	}
}
