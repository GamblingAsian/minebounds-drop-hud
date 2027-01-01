package io.github.drophud;

import io.github.drophud.core.DropList;
import io.github.drophud.core.DropList.Row;
import io.github.drophud.core.ItemName;
import io.github.drophud.core.LootRule;
import io.github.drophud.core.LootRule.Thrower;
import io.github.drophud.core.Rarity;
import io.github.drophud.core.Versions;
import io.github.drophud.core.WikiItems;
import java.util.List;

/** Checks of the names, the wiki's items and the list, without starting the game. */
public final class CoreCheck {
	private static final WikiItems WIKI = new WikiItems();

	private CoreCheck() { }

	public static void main(String[] args) {
		check("the wiki's items load: " + WIKI.size(), WIKI.size() > 600);
		finds("Mystic Ash", "Mystic Ash");
		finds("\uE001 §dMYSTIC  ash", "Mystic Ash");
		finds("\uA510 Mystic Ash x12", "Mystic Ash");
		finds("3x Mystic Ash", "Mystic Ash");
		finds("ᴍʏꜱᴛɪᴄ ᴀꜱʜ", "Mystic Ash");
		finds("Dead Man’s Dagger", "Dead Man's Dagger");
		finds("Mystic", null);
		check("small capitals stay readable", ItemName.readable("ꜱᴇᴡᴇʀ ᴋᴇʏ").equals("ꜱᴇᴡᴇʀ ᴋᴇʏ"));
		check("a number in a name stays", ItemName.readable("C-136 Blaster").equals("C-136 Blaster"));
		check("a level stays", ItemName.readable("Unstable Core Lv. IV").equals("Unstable Core Lv. IV"));

		List<Row<String>> found = List.of(
				row("Unlisted", Rarity.UNKNOWN, 0, 1, 1),
				row("Ash", Rarity.COMMON, 3, 4, 9),
				row("Key", Rarity.RARE, 40, 1, 7),
				row("Orb", Rarity.RARE, 900, 1, 20),
				row("Ash", Rarity.COMMON, 3, 2, 5));
		var rows = DropList.of(found, Rarity.UNKNOWN);
		check("rarest first: " + rows, rows.stream().map(Row::name).toList().equals(List.of("Orb", "Key", "Ash", "Unlisted")));
		check("the same items share a line", rows.get(2).count() == 6 && rows.get(2).distance() == 5);
		check("a lowest rarity hides the rest", DropList.of(found, Rarity.RARE).size() == 2);
		loot();
		check("1.10.0 is newer than 1.9.2", Versions.isNewer("1.10.0", "1.9.2"));
		check("1.0.0 is not newer than itself", !Versions.isNewer("1.0.0", "1.0.0"));
	}

	private static void loot() {
		check("a mob's drop counts", LootRule.whyNot(13, Thrower.NOBODY, false, false) == null);
		check("what the player throws doesn't", LootRule.whyNot(1.3, Thrower.YOU, false, true) != null);
		check("what another player throws doesn't", LootRule.whyNot(4, Thrower.SOMEONE_ELSE, false, true) != null);
		check("what lay there on arrival doesn't", LootRule.whyNot(4, Thrower.NOBODY, true, true) != null);
		check("an old item that comes into view doesn't", LootRule.whyNot(20, Thrower.NOBODY, false, false) != null);
		check("something far away doesn't", LootRule.whyNot(40, Thrower.NOBODY, false, true) != null);
		check("a throw starts at the hands", LootRule.isAtHands(0, 0.3, true) && LootRule.isAtHands(0, 0.3, false));
		check("also by a player who is running", LootRule.isAtHands(1, 0.5, false));
		check("loot of a mob that touches a player doesn't", !LootRule.isAtHands(0.4, 1.6, true) && !LootRule.isAtHands(0.4, 1.6, false));
		check("loot two blocks from a player doesn't", !LootRule.isAtHands(2, 0.3, false));
	}

	private static Row<String> row(String name, Rarity rarity, double oneIn, int count, double distance) {
		return new Row<>(name, rarity, oneIn, count, distance, "");
	}

	private static void finds(String name, String expected) {
		WikiItems.Item item = WIKI.find(List.of(name));
		check("\"" + name + "\" is " + expected, expected == null ? item == null : item != null && item.name().equals(expected));
	}

	private static void check(String what, boolean ok) {
		if (!ok) {
			throw new AssertionError(what);
		}

		System.out.println("[test] " + what + " OK");
	}
}
