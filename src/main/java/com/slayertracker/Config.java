package com.slayertracker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.slayertracker.core.SlayerType;

import net.fabricmc.loader.api.FabricLoader;

/** Saved settings and total XP (config/slayertracker.json). */
public final class Config {
	public boolean showHud = true;
	public int hudX = 4;
	public int hudY = 40;
	public double xpBuffPercent = 0;
	public String lastSlayer = "";
	public Map<String, Long> totalXp = new HashMap<>();
	public Map<String, Integer> bossesSinceDrop = new HashMap<>();
	public Map<String, Boolean> dropSeen = new HashMap<>();
	public boolean showDrops = true;
	public int dropsX = 4;
	public int dropsY = 130;
	public double hudScale = 1.0;
	public double dropsScale = 1.0;
	/** Which drop each tracker icon counts, for icons the player matched ("" means none). */
	public Map<String, String> iconDrops = new HashMap<>();
	public Map<String, Long> bossKills = new HashMap<>();
	public Map<String, Long> dropCounts = new HashMap<>();
	public Map<String, Double> prices = new HashMap<>();

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance = new Config();

	public static Config get() {
		return instance;
	}

	public long xp(SlayerType type) {
		Long value = totalXp.get(type.name());
		return value == null ? -1 : value;
	}

	public static final double MIN_SCALE = 0.5;
	public static final double MAX_SCALE = 2.0;

	/** One or more 10% steps bigger or smaller, kept between 50% and 200%. */
	public static double resize(double scale, int steps) {
		double next = Math.round(scale * 10 + steps) / 10.0;
		return Math.max(MIN_SCALE, Math.min(MAX_SCALE, next));
	}

	/** Bosses killed since the mod started counting. */
	public long kills(SlayerType type) {
		return bossKills.getOrDefault(type.name(), 0L);
	}

	public void setXp(SlayerType type, long xp) {
		Long previous = totalXp.put(type.name(), xp);
		if (previous == null || previous != xp) save();
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("slayertracker.json");
	}

	public static void load() {
		Path path = file();
		if (!Files.exists(path)) return;
		try {
			Config loaded = GSON.fromJson(Files.readString(path), Config.class);
			if (loaded != null) instance = loaded;
		} catch (Exception e) {
			System.err.println("[slayertracker] Could not read config, using defaults: " + e);
		}
		if (instance.totalXp == null) instance.totalXp = new HashMap<>();
		if (instance.bossesSinceDrop == null) instance.bossesSinceDrop = new HashMap<>();
		if (instance.dropSeen == null) instance.dropSeen = new HashMap<>();
		if (instance.iconDrops == null) instance.iconDrops = new HashMap<>();
		if (instance.bossKills == null) instance.bossKills = new HashMap<>();
		if (instance.dropCounts == null) instance.dropCounts = new HashMap<>();
		if (instance.prices == null) instance.prices = new HashMap<>();
		if (instance.lastSlayer == null) instance.lastSlayer = "";
	}

	public static void save() {
		try {
			Files.writeString(file(), GSON.toJson(instance));
		} catch (IOException e) {
			System.err.println("[slayertracker] Could not save config: " + e);
		}
	}
}
