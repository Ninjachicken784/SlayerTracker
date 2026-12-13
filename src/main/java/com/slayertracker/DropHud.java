package com.slayertracker;

import java.util.Locale;
import java.util.Map;

import com.slayertracker.core.BlazeDrops;
import com.slayertracker.core.BlazeDrops.Item;
import com.slayertracker.core.SlayerType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The Blaze drop tracker. The background is the player's own picture with the numbers erased,
 * so only the numbers are drawn here. Positions below are in pixels of that picture.
 */
public final class DropHud {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GOLD = 0xFFFFAA00;
	private static final int YELLOW = 0xFFFFFF55;

	private static final Identifier PICTURE =
			Identifier.fromNamespaceAndPath("slayertracker", "textures/gui/tracker.png");
	private static final int PICTURE_WIDTH = 610;
	private static final int PICTURE_HEIGHT = 186;
	/** Picture pixels for each GUI pixel, chosen so the game font matches the picture's text. */
	private static final float ZOOM = 2.25f;

	public static final int WIDTH = Math.round(PICTURE_WIDTH / ZOOM);
	public static final int HEIGHT = Math.round(PICTURE_HEIGHT / ZOOM);

	private static final int COLUMNS = 11;
	/** Right and bottom edge of the number in the first slot, and the distance to the next slot. */
	private static final float COUNT_RIGHT = 60;
	private static final float COUNT_BOTTOM = 89;
	private static final float COLUMN_STEP = 53.7f;
	private static final float ROW_STEP = 55;

	private DropHud() { }

	private static float scale() {
		return (float) Config.get().dropsScale;
	}

	/** Size on screen. */
	public static int width() {
		return Math.round(WIDTH * scale());
	}

	public static int height() {
		return Math.round(HEIGHT * scale());
	}

	/** Saved position, kept inside the screen. */
	public static int x(int screenWidth) {
		return Math.max(0, Math.min(Config.get().dropsX, screenWidth - width()));
	}

	public static int y(int screenHeight) {
		return Math.max(0, Math.min(Config.get().dropsY, screenHeight - height()));
	}

	public static void draw(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate((float) x, (float) y);
		graphics.pose().scale(scale());
		drawFullSize(graphics, mc);
		graphics.pose().popMatrix();
	}

	private static void drawFullSize(GuiGraphicsExtractor graphics, Minecraft mc) {
		graphics.pose().pushMatrix();
		graphics.pose().scale(1 / ZOOM);
		graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, 0, 0, 0, 0, PICTURE_WIDTH, PICTURE_HEIGHT,
				PICTURE_WIDTH, PICTURE_HEIGHT, PICTURE_WIDTH, PICTURE_HEIGHT);

		BlazeDrops drops = Tracker.blazeDrops();
		// The items are listed in the same order as the slots in the picture.
		for (Item item : Item.values()) {
			String text = BlazeDrops.shortNumber(drops.count(item));
			int width = mc.font.width(text);
			float size = Math.min(ZOOM, 46f / width);
			float right = COUNT_RIGHT + item.ordinal() % COLUMNS * COLUMN_STEP;
			float bottom = COUNT_BOTTOM + item.ordinal() / COLUMNS * ROW_STEP;
			text(graphics, mc, text, right - width * size, bottom - 7 * size, size, WHITE);
		}

		Map<String, Double> prices = PriceFetcher.prices();
		boolean priced = !prices.isEmpty();
		double profit = drops.profit(prices);
		long kills = Config.get().kills(SlayerType.BLAZE);
		String total = priced ? BlazeDrops.shortNumber(profit) : "--";
		String perBoss = priced && kills > 0 ? perBoss(profit / kills) : "--";
		text(graphics, mc, total, 141, 156, 2, GOLD);
		text(graphics, mc, perBoss, 395, 156, 2, YELLOW);
		graphics.pose().popMatrix();
	}

	/** Millions get two decimals here, like 1.93M. */
	private static String perBoss(double value) {
		if (value >= 1e6 && value < 1e9) return String.format(Locale.US, "%.2fM", value / 1e6);
		return BlazeDrops.shortNumber(value);
	}

	private static void text(GuiGraphicsExtractor graphics, Minecraft mc, String text, float x, float y,
			float size, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(size);
		graphics.text(mc.font, text, 0, 0, color);
		graphics.pose().popMatrix();
	}
}
