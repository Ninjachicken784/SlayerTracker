package com.slayertracker.core;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Counts Blaze slayer drops and works out profit from the prices the player set. */
public final class BlazeDrops {
	/** The counted drops, in the order the tracker shows them. A name that contains another name comes first. */
	public enum Item {
		FLAME_DYE("dye", "Flame Dye"),
		ASHE("ashe", "Derelict Ashe"),
		WILSON("wilson", "Wilson's Engineering Plans"),
		HIGH_CLASS("highclass", "High Class Archfiend Dice"),
		ARCHFIEND("dice", "Archfiend Dice"),
		SHARPNESS("sharpness", "Sharpness VII"),
		SMOLDERING("smoldering", "Smoldering VI"),
		DUPLEX("duplex", "Duplex"),
		SCORCHED_CRYSTAL("crystal", "Scorched Power Crystal"),
		PARAGON("paragon", "Paragon Shard"),
		SUBZERO("subzero", "Subzero Inverter"),
		GABAGOOL("gabagool", "Gabagool Distillate"),
		BLAZE_POWDER("blazepowder", "Enchanted Blaze Powder"),
		WISP("wisp", "Wisp's Ice-Flavored Water"),
		ARROWS("arrows", "Bundle of Magma Arrows"),
		LAVATEARS("lavatears", "Lavatears Rune"),
		MANA("disintegrator", "Mana Disintegrator"),
		SCORCHED_BOOKS("scorchedbooks", "Scorched Books"),
		SHARD("shard", "Inferno Demonlord Shard"),
		KELVIN("kelvin", "Kelvin Inverter"),
		FINE_OPAL("fineopal", "Fine Opal Gemstone"),
		FIERY_BURST("fieryburst", "Fiery Burst Rune");

		public final String id;
		public final String display;

		Item(String id, String display) {
			this.id = id;
			this.display = display;
		}

		public static Item fromId(String id) {
			for (Item item : values()) {
				if (item.id.equalsIgnoreCase(id)) return item;
			}
			return null;
		}
	}

	private static final Pattern DROP = Pattern.compile(
			"^(?:(?:VERY|CRAZY|EXTREMELY|INSANELY) RARE DROP!|RARE DROP!|INSANE DROP!|PRAY TO RNGESUS DROP!|RNGESUS INCARNATE(?: DROP)?!) (.+)$");
	private static final Pattern AMOUNT = Pattern.compile("(?<![\\d.,])(\\d+)x ");
	private static final Pattern SACK_ASHE = Pattern.compile("\\+([\\d,]+) Derelict Ashe");

	private final Map<String, Long> counts;

	/** The map is the saved counts. */
	public BlazeDrops(Map<String, Long> counts) {
		this.counts = counts;
	}

	public void set(Item item, long count) {
		counts.put(item.name(), Math.max(0, count));
	}

	public long count(Item item) {
		return counts.getOrDefault(item.name(), 0L);
	}

	/** An item and how many, typed like "High Class Archfiend Dice 11". */
	public record Typed(Item item, long amount) { }

	/** Null if there is no drop with that name, or the text does not end in a number above 0. */
	public static Typed parseTyped(String text) {
		String value = text.trim();
		int space = value.lastIndexOf(' ');
		if (space < 0) return null;
		String number = value.substring(space + 1);
		if (!number.matches("\\d{1,9}")) return null;
		long amount = Long.parseLong(number);
		Item item = find(value.substring(0, space));
		return item == null || amount == 0 ? null : new Typed(item, amount);
	}

	/** A drop by its short id, its name, or the start of its name if only one drop starts like that. */
	public static Item find(String text) {
		String wanted = plain(text).replace("archfined", "archfiend").replace("engineerings", "engineering");
		// The full item names end in a level or "Splash Potion", which the tracker leaves out.
		wanted = wanted.replaceAll("(splashpotion)$", "").replaceAll("(rune|duplex|water)i$", "$1");
		if (wanted.isEmpty()) return null;
		for (Item item : Item.values()) {
			if (wanted.equals(plain(item.id)) || wanted.equals(plain(item.display))) return item;
		}
		Item found = null;
		for (Item item : Item.values()) {
			if (!plain(item.display).startsWith(wanted)) continue;
			if (found != null) return null;
			found = item;
		}
		return found;
	}

	private static String plain(String text) {
		return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	/** One line of chat. True if a drop was counted. */
	public boolean chat(String rawLine) {
		Matcher drop = DROP.matcher(QuestInfo.clean(rawLine));
		if (!drop.matches()) return false;
		String rest = drop.group(1);
		for (Item item : Item.values()) {
			if (!rest.contains(item.display)) continue;
			Matcher amount = AMOUNT.matcher(rest);
			counts.merge(item.name(), amount.find() ? Long.parseLong(amount.group(1)) : 1L, Long::sum);
			return true;
		}
		return false;
	}

	/** The hover text of a "[Sacks]" message. Ashe is guaranteed, so it has no drop message. */
	public boolean sacks(String hoverText) {
		long total = 0;
		for (String line : hoverText.split("\n")) {
			Matcher ashe = SACK_ASHE.matcher(QuestInfo.clean(line));
			if (ashe.find()) total += Long.parseLong(ashe.group(1).replace(",", ""));
		}
		if (total == 0) return false;
		counts.merge(Item.ASHE.name(), total, Long::sum);
		return true;
	}

	/** Coins from every counted drop that has a price. Prices are saved by item name. */
	public double profit(Map<String, Double> prices) {
		double total = 0;
		for (Item item : Item.values()) total += count(item) * prices.getOrDefault(item.name(), 0.0);
		return total;
	}

	/** "500", "2.5k", "100m" or "1.2b". -1 if it is not a number. */
	public static double parseCoins(String text) {
		String value = text.trim().toLowerCase(Locale.ROOT).replace(",", "");
		double scale = 1;
		if (value.endsWith("k")) scale = 1e3;
		else if (value.endsWith("m")) scale = 1e6;
		else if (value.endsWith("b")) scale = 1e9;
		if (scale > 1) value = value.substring(0, value.length() - 1);
		if (!value.matches("\\d+(\\.\\d+)?")) return -1;
		return Double.parseDouble(value) * scale;
	}

	/** 950, 6.4k, 88.4M, 1.2B */
	public static String shortNumber(double value) {
		if (value >= 1e9) return trim(value / 1e9) + "B";
		if (value >= 999_950) return trim(value / 1e6) + "M";
		if (value >= 1000) return trim(value / 1e3) + "k";
		return Long.toString(Math.round(value));
	}

	private static String trim(double value) {
		String text = String.format(Locale.US, "%.1f", value);
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}
}
