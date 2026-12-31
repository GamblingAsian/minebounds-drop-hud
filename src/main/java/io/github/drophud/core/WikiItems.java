package io.github.drophud.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The items on the MineBounds wiki, made by scripts/items.py. */
public final class WikiItems {
	/** @param oneIn the best odds of any mob that drops it, or 0 if none does */
	public record Item(String name, Rarity rarity, double oneIn) { }

	private final Map<String, Item> byName = new HashMap<>();

	public WikiItems() {
		try (InputStream in = WikiItems.class.getResourceAsStream("/drophud/items.tsv");
				BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			reader.lines().filter(line -> !line.startsWith("#")).map(line -> line.split("\t")).forEach(cells ->
					byName.put(ItemName.key(cells[0]), new Item(cells[0],
							Rarity.values()[Integer.parseInt(cells[1]) + 1], Double.parseDouble(cells[2]))));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The first of these names that the wiki has, or null. */
	public Item find(List<String> names) {
		for (String name : names) {
			Item item = byName.get(ItemName.key(name));

			if (item != null) {
				return item;
			}
		}

		return null;
	}

	public int size() {
		return byName.size();
	}
}
