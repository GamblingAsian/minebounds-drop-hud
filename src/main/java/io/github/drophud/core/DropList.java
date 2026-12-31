package io.github.drophud.core;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns the items on the ground into the lines of the HUD. */
public final class DropList {
	/**
	 * One line.
	 *
	 * @param oneIn how rare the drop is among items of the same rarity
	 * @param distance to the nearest one, in blocks
	 * @param icon what to draw in front
	 */
	public record Row<T>(String name, Rarity rarity, double oneIn, int count, double distance, T icon) {
		private Row<T> plus(Row<T> other) {
			return new Row<>(name, rarity, oneIn, count + other.count, Math.min(distance, other.distance), icon);
		}
	}

	private static final Comparator<Row<?>> RAREST_FIRST = Comparator.<Row<?>, Rarity>comparing(Row::rarity)
			.thenComparingDouble(Row::oneIn).reversed()
			.thenComparing(Row::name);

	private DropList() { }

	/** One line for each item, rarest first. The order never depends on where the player stands, so lines don't jump. */
	public static <T> List<Row<T>> of(Collection<Row<T>> found, Rarity lowest) {
		Map<String, Row<T>> rows = new LinkedHashMap<>();

		for (Row<T> row : found) {
			if (row.rarity().compareTo(lowest) >= 0) {
				rows.merge(row.name(), row, Row::plus);
			}
		}

		return rows.values().stream().sorted(RAREST_FIRST).toList();
	}
}
