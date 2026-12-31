package io.github.drophud;

import io.github.drophud.core.DropList;
import io.github.drophud.core.DropList.Row;
import io.github.drophud.core.ItemName;
import io.github.drophud.core.LootFinder;
import io.github.drophud.core.LootFinder.Mob;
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
		Mob near = mob(1, 3, 99);
		Mob far = mob(2, 12, 99);
		Mob pet = mob(3, 1, 99);
		check("the closest mob's drop counts", isLoot(near, 3, 0, 0, near, far, pet));
		check("a drop just before the death counts", isLoot(near, 3, 0, -5, near, far, pet));
		check("an item thrown far from it doesn't", !isLoot(near, 9, 0, 0, near, far, pet));
		check("an item long after it doesn't", !isLoot(near, 3, 0, 60, near, far, pet));
		check("a farther mob's drop doesn't", !isLoot(far, 12, 0, 0, near, far, pet));
		check("a farther mob's drop does after a hit on it", isLoot(far, 12, 2, 0, near, far, pet));
		check("a mob that someone else stands closer to doesn't count", !isLoot(mob(4, 6, 2), 6, 0, 0, mob(4, 6, 2)));
	}

	private static Mob mob(int id, double x, double nearestOther) {
		return new Mob(id, x, 0, 0, 0.3, x, nearestOther);
	}

	/** All but mob 3 are being fought. One dies at tick 100 and an item appears at x some ticks later. */
	private static boolean isLoot(Mob dies, double x, int hitsByPlayer, int later, Mob... mobs) {
		LootFinder finder = new LootFinder();

		for (int now = 90; now <= 200; now++) {
			int time = now;

			if (now == 95) {
				List.of(mobs).stream().filter(mob -> mob.id() != 3).forEach(mob -> finder.hurt(mob.id(), time));

				if (hitsByPlayer > 0) {
					finder.hitByPlayer(dies.id(), now);
				}
			}

			if (now == 100 + later) {
				finder.itemAppeared(7, x, 0.2, 0, now);
			}

			finder.tick(List.of(mobs).stream().filter(mob -> time < 100 || mob.id() != dies.id()).toList(), now);
		}

		return finder.isLoot(7);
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
