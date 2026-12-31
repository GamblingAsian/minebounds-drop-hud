package io.github.drophud.core;

import java.util.Locale;

/** Cleans the names that the server gives its items. */
public final class ItemName {
	private static final String COUNT = "[x×]\\s?[0-9][0-9,]*|[0-9][0-9,]*\\s?[x×]";
	private static final String ANY_COUNT = "(?:[(\\[]\\s?(?:" + COUNT + ")\\s?[)\\]]|" + COUNT + ")";
	private static final String SMALL_CAPITALS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
	private static final String LETTERS = "abcdefghijklmnopqrstuvwyz";

	private ItemName() { }

	/** Without color codes, the pack's pictures, extra spaces and a count such as "x5", which the HUD shows itself. */
	public static String readable(String name) {
		StringBuilder out = new StringBuilder();

		name.replaceAll("§.", "").codePoints().forEach(c -> {
			if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
				out.append(' ');
			} else if (c == '’' || c == '‘') {
				out.append('\'');
			} else if (SMALL_CAPITALS.indexOf(c) >= 0 || !isPicture(c)) {
				out.appendCodePoint(c);
			}
		});

		String clean = out.toString().replaceAll(" +", " ").strip();
		return clean.replaceFirst("^" + ANY_COUNT + " ", "").replaceFirst(" " + ANY_COUNT + "$", "").strip();
	}

	/** The same for every way to write one name. */
	static String key(String name) {
		StringBuilder out = new StringBuilder();
		readable(name).toLowerCase(Locale.ROOT).codePoints().forEach(c -> {
			int at = SMALL_CAPITALS.indexOf(c);
			out.appendCodePoint(at < 0 ? c : LETTERS.charAt(at));
		});
		return out.toString();
	}

	/** Packs draw pictures with private characters and with the rare scripts from U+A000 to U+ABFF. */
	private static boolean isPicture(int c) {
		return c >= 0xA000 && c <= 0xABFF || switch (Character.getType(c)) {
			case Character.PRIVATE_USE, Character.UNASSIGNED, Character.CONTROL, Character.FORMAT, Character.SURROGATE,
					Character.OTHER_SYMBOL -> true;
			default -> false;
		};
	}
}
