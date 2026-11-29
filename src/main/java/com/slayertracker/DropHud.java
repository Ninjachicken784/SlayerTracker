package com.slayertracker;

import java.util.Map;

import com.slayertracker.core.BlazeDrops;
import com.slayertracker.core.BlazeDrops.Item;
import com.slayertracker.core.SlayerType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The Blaze drop tracker, laid out like the preview. */
public final class DropHud {
	private static final int GREEN = 0xFF55FF55;
	private static final int GOLD = 0xFFFFAA00;
	private static final int PURPLE = 0xFFAA00AA;
	private static final int BLUE = 0xFF5555FF;
	private static final int PINK = 0xFFFF55FF;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFF777777;

	public static final int WIDTH = 312;
	public static final int HEIGHT = 106;
	private static final int GRID_X = 56;
	private static final int CELL = 27;
	private static final int ASHE_CELL = 42;

	/** One place in the grid. item is null until the player says which drop the picture belongs to. */
	private record Slot(String icon, Item item, int color) { }

	private static final Slot[][] ROWS = {
		{
			new Slot("ashe", Item.ASHE, GREEN),
			new Slot(null, Item.FLAME_DYE, GOLD),
			new Slot("highclass", Item.HIGH_CLASS, GOLD),
			new Slot("archfiend", Item.ARCHFIEND, PURPLE),
			new Slot("wilson", Item.WILSON, GOLD),
			new Slot("redmarks", null, GOLD),
			new Slot("bluecube", null, GOLD),
			new Slot("blackyellow", null, GOLD),
			new Slot("orangetop", null, GOLD)
		},
		{
			new Slot("greenpurple", null, GOLD),
			new Slot("pinkblock", null, GOLD)
		},
		{
			new Slot("flame", null, GREEN),
			new Slot("bottle", null, WHITE),
			new Slot("greytop", null, PURPLE),
			new Slot("redblock", null, BLUE),
			new Slot("furnace", null, PINK),
			new Slot("whitecube", null, BLUE),
			new Slot("crate1", null, BLUE),
			new Slot("crate2", null, BLUE),
			new Slot("book1", null, WHITE)
		},
		{
			new Slot("opal", null, GREEN),
			new Slot("book2", null, WHITE)
		}
	};
	private static final int[] ROW_Y = { 5, 24, 48, 67 };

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
		draw(graphics, mc, x, y, scale());
	}

	public static void draw(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y, float scale) {
		graphics.pose().pushMatrix();
		graphics.pose().translate((float) x, (float) y);
		graphics.pose().scale(scale);
		drawFullSize(graphics, mc);
		graphics.pose().popMatrix();
	}

	/** The drop an icon counts: the player's choice, otherwise the built-in one. */
	private static Item itemFor(Slot slot) {
		String chosen = slot.icon() == null ? null : Config.get().iconDrops.get(slot.icon());
		if (chosen == null) return slot.item();
		return chosen.isEmpty() ? null : Item.fromName(chosen);
	}

	/** The icon at a point inside the full-size tracker, or null. */
	public static String iconAt(double localX, double localY) {
		for (int row = 0; row < ROWS.length; row++) {
			int slotX = GRID_X;
			for (Slot slot : ROWS[row]) {
				int width = cellWidth(slot);
				if (slot.icon() != null && localX >= slotX && localX < slotX + width
						&& localY >= ROW_Y[row] && localY < ROW_Y[row] + 18) {
					return slot.icon();
				}
				slotX += width;
			}
		}
		return null;
	}

	/** What an icon counts now, or null. */
	public static Item itemForIcon(String icon) {
		for (Slot[] row : ROWS) {
			for (Slot slot : row) {
				if (icon.equals(slot.icon())) return itemFor(slot);
			}
		}
		return null;
	}

	private static int cellWidth(Slot slot) {
		return "ashe".equals(slot.icon()) ? ASHE_CELL : CELL;
	}

	private static void drawFullSize(GuiGraphicsExtractor graphics, Minecraft mc) {
		graphics.fill(0, 0, WIDTH, HEIGHT, 0xD0161513);

		// The blaze picture is 117 x 200 pixels.
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture("blaze"), 11, 8, 0, 0, 34, 58, 117, 200, 117, 200);
		long kills = Config.get().kills(SlayerType.BLAZE);
		graphics.centeredText(mc.font, kills + " Kills", 28, 72, WHITE);

		BlazeDrops drops = Tracker.blazeDrops();
		for (int row = 0; row < ROWS.length; row++) {
			int slotX = GRID_X;
			for (Slot slot : ROWS[row]) {
				int slotY = ROW_Y[row];
				if (slot.icon() == null) {
					graphics.text(mc.font, "Dye", slotX, slotY + 4, WHITE);
				} else {
					graphics.blit(RenderPipelines.GUI_TEXTURED, texture(slot.icon()), slotX, slotY, 0, 0, 16, 16, 56, 56, 56, 56);
				}
				Item item = itemFor(slot);
				// A grey 0 is an icon that is not matched to a drop.
				String count = item == null ? "0" : BlazeDrops.shortNumber(drops.count(item));
				int textX = slot.icon() == null ? slotX + 18 : slotX + 15;
				graphics.text(mc.font, count, textX, slotY + 8, item == null ? GREY : slot.color());
				slotX += cellWidth(slot);
			}
		}

		Map<String, Double> prices = PriceFetcher.prices();
		boolean priced = !prices.isEmpty();
		double profit = drops.profit(prices);
		String total = priced ? BlazeDrops.shortNumber(profit) : "no prices yet";
		String perBoss = priced && kills > 0 ? BlazeDrops.shortNumber(profit / kills) : "--";
		int textX = GRID_X + 20;
		textX = part(graphics, mc, "Profit: ", total, textX, 91);
		part(graphics, mc, "Profit/boss: ", perBoss, textX + 14, 91);
	}

	private static int part(GuiGraphicsExtractor graphics, Minecraft mc, String label, String value, int x, int y) {
		graphics.text(mc.font, label, x, y, WHITE);
		x += mc.font.width(label);
		graphics.text(mc.font, value, x, y, GREEN);
		return x + mc.font.width(value);
	}

	private static Identifier texture(String name) {
		return Identifier.fromNamespaceAndPath("slayertracker", "textures/gui/" + name + ".png");
	}
}
