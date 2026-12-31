package io.github.drophud.core;

/** The rarities on MineBounds' tooltips, most common first. */
public enum Rarity {
	/** Not on the wiki when this version was made. */
	UNKNOWN("Every drop", 0xFFFFFFFF),
	COMMON("Common and up", 0xFFC8C8C8),
	UNCOMMON("Uncommon and up", 0xFF6BE675),
	RARE("Rare and up", 0xFF4AB4FF),
	ULTRA_RARE("Ultra Rare and up", 0xFFD07DFF),
	HYPER_RARE("Hyper Rare only", 0xFFFF5C7A);

	/** For the setting of the lowest rarity shown. */
	public final String asLowest;
	/** ARGB. */
	public final int color;

	Rarity(String asLowest, int color) {
		this.asLowest = asLowest;
		this.color = color;
	}
}
