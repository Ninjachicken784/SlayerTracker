package com.slayertracker;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.slayertracker.core.PriceBook;

/**
 * Downloads prices in the background: Hypixel's public item list and Bazaar, and a public lowest BIN list.
 * Nothing about the player is sent, and no API key is used.
 */
public final class PriceFetcher {
	private static final String ITEMS = "https://api.hypixel.net/v2/resources/skyblock/items";
	private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
	/** Tried in order until one answers. */
	private static final String[] LOWEST_BIN = {
		"https://moulberry.codes/lowestbin.json",
		"https://lb.tricked.pro/lowestbins",
		"https://lb.tricked.dev/lowestbins"
	};
	private static final long REFRESH_MS = 5 * 60_000;
	private static final long RETRY_MS = 60_000;

	private static final HttpClient CLIENT = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	private static volatile Map<String, Double> online = Map.of();
	private static volatile String status = "not loaded yet";
	private static volatile boolean running;
	private static volatile long nextTry;

	// Kept from the last good download, so one failed request does not remove prices.
	private static Map<String, String> idsByName = Map.of();
	private static Map<String, Double> bazaar = Map.of();
	private static Map<String, Double> lowestBin = Map.of();

	private PriceFetcher() { }

	/** Online prices by item name. */
	public static Map<String, Double> online() {
		return online;
	}

	/** Online prices with the player's own prices on top. */
	public static Map<String, Double> prices() {
		return PriceBook.combined(online, Config.get().prices);
	}

	public static String status() {
		return status;
	}

	public static void refreshIfOld() {
		if (!running && System.currentTimeMillis() >= nextTry) refresh();
	}

	public static synchronized void refresh() {
		if (running) return;
		running = true;
		status = "loading...";
		Thread thread = new Thread(PriceFetcher::download, "slayertracker-prices");
		thread.setDaemon(true);
		thread.start();
	}

	private static void download() {
		boolean bazaarOk = false;
		boolean binOk = false;
		try {
			if (idsByName.isEmpty()) {
				try {
					idsByName = readItems(get(ITEMS));
				} catch (Exception e) {
					warn(ITEMS, e);
				}
			}
			try {
				bazaar = readBazaar(get(BAZAAR));
				bazaarOk = true;
			} catch (Exception e) {
				warn(BAZAAR, e);
			}
			for (String url : LOWEST_BIN) {
				try {
					Map<String, Double> found = readLowestBin(get(url));
					if (found.isEmpty()) continue;
					lowestBin = found;
					binOk = true;
					break;
				} catch (Exception e) {
					warn(url, e);
				}
			}
			online = PriceBook.online(idsByName, bazaar, lowestBin);
		} finally {
			status = "Bazaar " + (bazaarOk ? "OK" : "failed") + ", AH " + (binOk ? "OK" : "failed");
			nextTry = System.currentTimeMillis() + (bazaarOk && binOk ? REFRESH_MS : RETRY_MS);
			running = false;
		}
	}

	private static JsonObject get(String url) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(30))
				.header("User-Agent", "SlayerTracker")
				.build();
		HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
		return JsonParser.parseString(response.body()).getAsJsonObject();
	}

	private static Map<String, String> readItems(JsonObject json) {
		Map<String, String> ids = new HashMap<>();
		for (JsonElement element : json.getAsJsonArray("items")) {
			JsonObject item = element.getAsJsonObject();
			if (item.has("name") && item.has("id")) {
				ids.putIfAbsent(PriceBook.key(item.get("name").getAsString()), item.get("id").getAsString());
			}
		}
		return ids;
	}

	/** sellPrice is what you get for selling instantly. */
	private static Map<String, Double> readBazaar(JsonObject json) {
		Map<String, Double> prices = new HashMap<>();
		for (Map.Entry<String, JsonElement> product : json.getAsJsonObject("products").entrySet()) {
			JsonObject quick = product.getValue().getAsJsonObject().getAsJsonObject("quick_status");
			prices.put(product.getKey(), quick.get("sellPrice").getAsDouble());
		}
		return prices;
	}

	private static Map<String, Double> readLowestBin(JsonObject json) {
		Map<String, Double> prices = new HashMap<>();
		for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
			JsonElement value = entry.getValue();
			if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
				prices.put(entry.getKey(), value.getAsDouble());
			}
		}
		return prices;
	}

	private static void warn(String url, Exception e) {
		System.err.println("[slayertracker] No prices from " + url + ": " + e);
	}
}
