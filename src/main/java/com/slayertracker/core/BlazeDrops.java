package com.slayertracker.core;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Counts Blaze slayer drops and works out profit from the prices the player set. */
public final class BlazeDrops {
	/** The counted drops. Order matters: a name that contains another name comes first. */
	public enum Item {
		ASHE("ashe", "Derelict Ashe"),
		FLAME_DYE("dye", "Flame Dye"),
		HIGH_CLASS("highclass", "High Class Archfiend Dice"),
		ARCHFIEND("dice", "Archfiend Dice"),
		WILSON("wilson", "Wilson's Engineering Plans"),
		SUBZERO("subzero", "Subzero Inverter"),
		SCORCHED_CRYSTAL("crystal", "Scorched Power Crystal"),
		SMOLDERING("smoldering", "Smoldering VI"),
		DUPLEX("duplex", "Duplex"),
		FIERY_BURST("fieryburst", "Fiery Burst Rune"),
		LAVATEARS("lavatears", "Lavatears Rune"),
		MANA("disintegrator", "Mana Disintegrator"),
		SCORCHED_BOOKS("scorchedbooks", "Scorched Books"),
		KELVIN("kelvin", "Kelvin Inverter"),
		WISP("wisp", "Wisp's Ice-Flavored Water"),
		ARROWS("arrows", "Bundle of Magma Arrows"),
		SHARD("shard", "Inferno Demonlord Shard"),
		BLAZE_POWDER("blazepowder", "Enchanted Blaze Powder"),
		GABAGOOL("gabagool", "Gabagool Distillate"),
		BLAZE_ROD_DISTILLATE("blazeroddistillate", "Blaze Rod Distillate"),
		GLOWSTONE_DISTILLATE("glowstonedistillate", "Glowstone Distillate"),
		MAGMA_DISTILLATE("magmadistillate", "Magma Cream Distillate"),
		WART_DISTILLATE("wartdistillate", "Nether Wart Distillate"),
		FLAWED_OPAL("flawedopal", "Flawed Opal Gemstone"),
		FINE_OPAL("fineopal", "Fine Opal Gemstone");

		public final String id;
		public final String display;

		Item(String id, String display) {
			this.id = id;
			this.display = display;
		}

		public static Item fromName(String name) {
			return nameOrNull(name);
		}

		public static Item fromId(String id) {
			for (Item item : values()) {
				if (item.id.equalsIgnoreCase(id)) return item;
			}
			return null;
		}
	}

	/** The item with this saved name, or null. */
	public static Item nameOrNull(String name) {
		for (Item item : Item.values()) {
			if (item.name().equals(name)) return item;
		}
		return null;
	}

	/** For clicking through the choices: none, then every drop, then none again. Null means none. */
	public static Item cycle(Item current, int step) {
		Item[] all = Item.values();
		int index = current == null ? 0 : current.ordinal() + 1;
		index = Math.floorMod(index + step, all.length + 1);
		return index == 0 ? null : all[index - 1];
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
