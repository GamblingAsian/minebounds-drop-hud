package io.github.drophud.core;

/**
 * Tells the player's loot from what people throw on the ground, for items without the white glow that MineBounds gives
 * to loot. The server never shows other players' loot, so an item that newly appears is the player's own unless it
 * starts at somebody's hands.
 */
public final class LootRule {
	/** Weapons reach 16 blocks. */
	static final double REACH = 24;
	/** Closer than this, an item can't have come into view by walking up to it. */
	static final double SURELY_NEW = 16;

	/** Who threw an item. */
	public enum Thrower { NOBODY, YOU, SOMEONE_ELSE }

	private LootRule() { }

	/**
	 * Whether an item starts where a player throws from, 0.3 blocks below the eyes. Loot starts at the mob's feet.
	 *
	 * @param sideways between the player and the item
	 * @param belowEyes how far below the player's eyes it starts
	 * @param you whether it's about the player, whose place is known exactly. Others are drawn a little behind
	 */
	public static boolean isAtHands(double sideways, double belowEyes, boolean you) {
		return you ? sideways < 0.5 && Math.abs(belowEyes - 0.3) < 0.3 : sideways < 1.5 && belowEyes > -0.5 && belowEyes < 0.9;
	}

	/**
	 * @param distance from the player to the item
	 * @param arriving whether the player just joined or teleported, so that everything around appears at once
	 * @param newest whether no item seen before is newer
	 * @return why it is not the player's loot, or null if it is
	 */
	public static String whyNot(double distance, Thrower thrower, boolean arriving, boolean newest) {
		if (arriving) {
			return "it was there when you arrived";
		} else if (thrower == Thrower.YOU) {
			return "you threw it";
		} else if (thrower == Thrower.SOMEONE_ELSE) {
			return "another player threw it";
		} else if (distance > REACH) {
			return "it is too far away";
		} else if (distance > SURELY_NEW && !newest) {
			return "it was already lying there";
		}

		return null;
	}
}
