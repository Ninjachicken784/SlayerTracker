package com.slayertracker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The Blaze drop tracker: the player's own picture, shown exactly as it is. */
public final class DropHud {
	private static final Identifier PICTURE =
			Identifier.fromNamespaceAndPath("slayertracker", "textures/gui/tracker.png");
	private static final int PICTURE_WIDTH = 609;
	private static final int PICTURE_HEIGHT = 182;
	/** Picture pixels for each GUI pixel at 100% size. */
	private static final float ZOOM = 2.25f;

	public static final int WIDTH = Math.round(PICTURE_WIDTH / ZOOM);
	public static final int HEIGHT = Math.round(PICTURE_HEIGHT / ZOOM);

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
		drawFullSize(graphics);
		graphics.pose().popMatrix();
	}

	private static void drawFullSize(GuiGraphicsExtractor graphics) {
		graphics.pose().pushMatrix();
		graphics.pose().scale(1 / ZOOM);
		graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, 0, 0, 0, 0, PICTURE_WIDTH, PICTURE_HEIGHT,
				PICTURE_WIDTH, PICTURE_HEIGHT, PICTURE_WIDTH, PICTURE_HEIGHT);
		graphics.pose().popMatrix();
	}
}
