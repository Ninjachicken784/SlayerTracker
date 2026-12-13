package com.slayertracker.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.slayertracker.core.BlazeDrops.Item;

/** Picks a price for each drop: the player's own price, then the Bazaar, then the lowest BIN on the Auction House. */
public final class PriceBook {
	private PriceBook() { }

	/** The ids the price lists may use for a drop. The id Hypixel gives for the name comes first. */
	public static List<String> ids(Item item, Map<String, String> idsByName) {
		List<String> ids = new ArrayList<>();
		String official = idsByName.get(key(item.display));
		if (official != null) ids.add(official);
		ids.addAll(switch (item) {
			case ASHE -> List.of("DERELICT_ASHE");
			case FLAME_DYE -> List.of("DYE_FLAME");
			case HIGH_CLASS -> List.of("HIGH_CLASS_ARCHFIEND_DICE");
			case ARCHFIEND -> List.of("ARCHFIEND_DICE");
			case SCORCHED_CRYSTAL -> List.of("SCORCHED_POWER_CRYSTAL");
			case SMOLDERING -> List.of("ENCHANTMENT_SMOLDERING_6");
			case SHARPNESS -> List.of("ENCHANTMENT_SHARPNESS_7");
			case PARAGON -> List.of("SHARD_PARAGON");
			case DUPLEX -> List.of("ENCHANTMENT_ULTIMATE_REITERATE_1");
			case FIERY_BURST -> List.of("RUNE_FIERY_BURST", "FIERY_BURST_RUNE;1", "RUNE_FIERY_BURST_1");
			case LAVATEARS -> List.of("RUNE_LAVATEARS", "LAVATEARS_RUNE;1", "RUNE_LAVATEARS_1");
			case BLAZE_POWDER -> List.of("ENCHANTED_BLAZE_POWDER");
			case GABAGOOL -> List.of("CRUDE_GABAGOOL_DISTILLATE");
			case FINE_OPAL -> List.of("FINE_OPAL_GEM");
			default -> List.<String>of();
		});
		return ids;
	}

	/** How item names are looked up: lower case, without color codes and symbols. */
	public static String key(String name) {
		return QuestInfo.clean(name).toLowerCase(Locale.ROOT);
	}

	/** Prices found online, saved by item name. A drop with no price is left out. */
	public static Map<String, Double> online(Map<String, String> idsByName, Map<String, Double> bazaar,
			Map<String, Double> lowestBin) {
		Map<String, Double> found = new HashMap<>();
		for (Item item : Item.values()) {
			List<String> ids = ids(item, idsByName);
			Double price = first(ids, bazaar);
			if (price == null) price = first(ids, lowestBin);
			if (price != null) found.put(item.name(), price);
		}
		return found;
	}

	private static Double first(List<String> ids, Map<String, Double> prices) {
		for (String id : ids) {
			Double price = prices.get(id);
			if (price != null && price > 0) return price;
		}
		return null;
	}

	/** The player's own prices win over the online ones. */
	public static Map<String, Double> combined(Map<String, Double> online, Map<String, Double> own) {
		Map<String, Double> all = new HashMap<>(online);
		all.putAll(own);
		return all;
	}
}
