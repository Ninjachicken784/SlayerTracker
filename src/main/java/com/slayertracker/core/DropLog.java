package com.slayertracker.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Counts bosses since the last time each very rare drop was seen.
 * The report waits a moment so that the boss which dropped the item is counted first,
 * whichever order the game sends the messages in.
 */
public final class DropLog {
	/** What to say about a drop. magicFind is -1 if the message had none. seenBefore is false for the first one. */
	public record Report(String item, int magicFind, int bosses, boolean seenBefore) { }

	/** The tracked drops: the text to look for in the drop message, and which slayer's bosses to count. */
	private enum Rare {
		WILSON("Wilson's Engineering Plans", SlayerType.BLAZE),
		HIGH_CLASS("High Class Archfiend Dice", SlayerType.BLAZE),
		SUBZERO("Subzero Inverter", SlayerType.BLAZE),
		SMOLDERING("Smoldering VI", SlayerType.BLAZE),
		SHARPNESS("Sharpness VII", SlayerType.BLAZE),
		PARAGON("Paragon Shard", SlayerType.BLAZE),
		FIERY_BURST("Fiery Burst Rune", SlayerType.BLAZE),
		JUDGEMENT("Judgement Core", SlayerType.ENDERMAN),
		ENDSTONE_IDOL("Endstone Idol", SlayerType.ENDERMAN),
		ENCHANT_RUNE("Enchant Rune", SlayerType.ENDERMAN),
		ENDER_ARTIFACT("Exceedingly Rare Ender Artifact", SlayerType.ENDERMAN),
		MATCHA_DYE("Matcha Dye", SlayerType.ZOMBIE),
		BRICK_RED_DYE("Brick Red Dye", SlayerType.SPIDER),
		CELESTE_DYE("Celeste Dye", SlayerType.WOLF),
		BYZANTIUM_DYE("Byzantium Dye", SlayerType.ENDERMAN),
		FLAME_DYE("Flame Dye", SlayerType.BLAZE);

		final String text;
		final SlayerType slayer;

		Rare(String text, SlayerType slayer) {
			this.text = text;
			this.slayer = slayer;
		}
	}

	private static final Pattern DROP = Pattern.compile(
			"^(?:(?:VERY|CRAZY|EXTREMELY|INSANELY) RARE DROP!|RARE DROP!|INSANE DROP!|PRAY TO RNGESUS DROP!|RNGESUS INCARNATE(?: DROP)?!) (.+)$");
	private static final Pattern MAGIC_FIND = Pattern.compile("\\s*\\(\\+(\\d+)%? Magic Find!?\\)");
	static final long REPORT_DELAY_MS = 1500;

	private record Pending(Rare rare, int magicFind, long time) { }

	private final Map<String, Integer> bossesSince;
	private final Map<String, Boolean> seen;
	private final List<Pending> pending = new ArrayList<>();

	/** The two maps are the saved counts. */
	public DropLog(Map<String, Integer> bossesSince, Map<String, Boolean> seen) {
		this.bossesSince = bossesSince;
		this.seen = seen;
	}

	public void bossKilled(SlayerType type) {
		for (Rare rare : Rare.values()) {
			if (rare.slayer == type) bossesSince.merge(rare.name(), 1, Integer::sum);
		}
	}

	/** One line of chat. Player messages do not match, because the line must start with the drop text. */
	public void chat(String rawLine, long now) {
		Matcher drop = DROP.matcher(QuestInfo.clean(rawLine));
		if (!drop.matches()) return;
		String rest = drop.group(1);
		int magicFind = -1;
		Matcher mf = MAGIC_FIND.matcher(rest);
		if (mf.find()) {
			magicFind = Integer.parseInt(mf.group(1));
			rest = rest.substring(0, mf.start());
		}
		for (Rare rare : Rare.values()) {
			if (!rest.contains(rare.text)) continue;
			if (pending.stream().noneMatch(p -> p.rare == rare)) pending.add(new Pending(rare, magicFind, now));
			return;
		}
	}

	/** Reports that are ready. Reporting a drop starts its count again. */
	public List<Report> due(long now) {
		List<Report> ready = new ArrayList<>();
		pending.removeIf(p -> {
			if (now - p.time < REPORT_DELAY_MS) return false;
			ready.add(new Report(p.rare.text, p.magicFind, bossesSince.getOrDefault(p.rare.name(), 0),
					seen.getOrDefault(p.rare.name(), false)));
			bossesSince.put(p.rare.name(), 0);
			seen.put(p.rare.name(), true);
			return true;
		});
		return ready;
	}
}
