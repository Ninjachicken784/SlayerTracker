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

/** The Blaze drop tracker: a title, two rows of eleven slots and the profit. */
public final class DropHud {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GREY = 0xFFAAAAAA;
	private static final int GOLD = 0xFFFFAA00;
	private static final int YELLOW = 0xFFFFFF55;

	public static final int WIDTH = 230;
	public static final int HEIGHT = 70;

	private static final int COLUMNS = 11;
	private static final int LEFT = 6;
	private static final int TOP = 17;
	private static final int SLOT = 18;
	private static final int PITCH = 20;

	/** Slot colors, one for each item rarity. */
	private enum Rarity {
		COMMON(0xFF7A7A78, 0xFF3F3F3F),
		UNCOMMON(0xFF367331, 0xFF234922),
		RARE(0xFF2A4D79, 0xFF162C45),
		EPIC(0xFF6C286B, 0xFF39123C),
		LEGENDARY(0xFF7C4711, 0xFF472B0B);

		final int border;
		final int fill;

		Rarity(int border, int fill) {
			this.border = border;
			this.fill = fill;
		}
	}

	private record Look(String icon, Rarity rarity) { }

	private static Look look(Item item) {
		return switch (item) {
			case FLAME_DYE -> new Look("orangetop", Rarity.LEGENDARY);
			case ASHE -> new Look("ashe", Rarity.COMMON);
			case WILSON -> new Look("wilson", Rarity.COMMON);
			case HIGH_CLASS -> new Look("highclass", Rarity.LEGENDARY);
			case ARCHFIEND -> new Look("archfiend", Rarity.EPIC);
			case SHARPNESS -> new Look("book1", Rarity.EPIC);
			case SMOLDERING -> new Look("book1", Rarity.RARE);
			case DUPLEX -> new Look("book1", Rarity.COMMON);
			case SCORCHED_CRYSTAL -> new Look("pinkblock", Rarity.EPIC);
			case PARAGON -> new Look("greenpurple", Rarity.EPIC);
			case SUBZERO -> new Look("bluecube", Rarity.RARE);
			case GABAGOOL -> new Look("crate1", Rarity.COMMON);
			case BLAZE_POWDER -> new Look("flame", Rarity.UNCOMMON);
			case WISP -> new Look("bottle", Rarity.COMMON);
			case ARROWS -> new Look("greytop", Rarity.EPIC);
			case LAVATEARS -> new Look("redmarks", Rarity.LEGENDARY);
			case MANA -> new Look("redblock", Rarity.RARE);
			case SCORCHED_BOOKS -> new Look("furnace", Rarity.EPIC);
			case SHARD -> new Look("shard", Rarity.EPIC);
			case KELVIN -> new Look("whitecube", Rarity.RARE);
			case FINE_OPAL -> new Look("opal", Rarity.RARE);
			case FIERY_BURST -> new Look("blackyellow", Rarity.LEGENDARY);
		};
	}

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
		graphics.fill(0, 0, WIDTH, HEIGHT, 0xE0131313);

		icon(graphics, "shard", LEFT, 4, 9);
		graphics.text(mc.font, "\u00a7lBLAZE SLAYER DROPS", LEFT + 12, 5, GOLD);

		BlazeDrops drops = Tracker.blazeDrops();
		for (Item item : Item.values()) {
			int x = LEFT + item.ordinal() % COLUMNS * PITCH;
			int y = TOP + item.ordinal() / COLUMNS * PITCH;
			Look look = look(item);
			graphics.fill(x, y, x + SLOT, y + SLOT, look.rarity().border);
			graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, look.rarity().fill);
			icon(graphics, look.icon(), x + 1, y + 1, 16);
			count(graphics, mc, BlazeDrops.shortNumber(drops.count(item)), x + SLOT, y + SLOT);
		}

		Map<String, Double> prices = PriceFetcher.prices();
		boolean priced = !prices.isEmpty();
		double profit = drops.profit(prices);
		long kills = Config.get().kills(SlayerType.BLAZE);
		String total = priced ? BlazeDrops.shortNumber(profit) : "no prices yet";
		String perBoss = priced && kills > 0 ? perBoss(profit / kills) : "--";
		int y = TOP + PITCH * 2 + 2;
		int x = part(graphics, mc, "Total Profit: ", total, LEFT, y, GOLD);
		x = part(graphics, mc, " \u2022 ", "", x, y, GOLD);
		part(graphics, mc, "Avg Per Boss: ", perBoss, x, y, YELLOW);
	}

	/** Millions get two decimals here, like 1.93M. */
	private static String perBoss(double value) {
		if (value >= 1e6 && value < 1e9) return String.format(Locale.US, "%.2fM", value / 1e6);
		return BlazeDrops.shortNumber(value);
	}

	/** The number in the bottom right of a slot, made smaller if it is too wide. */
	private static void count(GuiGraphicsExtractor graphics, Minecraft mc, String text, int right, int bottom) {
		int width = mc.font.width(text);
		float shrink = Math.min(1f, (SLOT - 1) / (float) width);
		graphics.pose().pushMatrix();
		graphics.pose().translate((float) right, (float) bottom);
		graphics.pose().scale(shrink);
		graphics.text(mc.font, text, -width, -8, WHITE);
		graphics.pose().popMatrix();
	}

	private static int part(GuiGraphicsExtractor graphics, Minecraft mc, String label, String value, int x, int y, int color) {
		graphics.text(mc.font, label, x, y, GREY);
		x += mc.font.width(label);
		graphics.text(mc.font, value, x, y, color);
		return x + mc.font.width(value);
	}

	/** Every icon picture is 56 x 56 pixels. */
	private static void icon(GuiGraphicsExtractor graphics, String name, int x, int y, int size) {
		Identifier texture = Identifier.fromNamespaceAndPath("slayertracker", "textures/gui/" + name + ".png");
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, size, size, 56, 56, 56, 56);
	}
}
