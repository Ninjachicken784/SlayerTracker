package com.slayertracker;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Turns the two displays on and off, resizes them, and opens the other screens. */
public class MenuScreen extends Screen {
	private static final int ROW = 22;

	public MenuScreen() {
		super(Component.literal("Slayer Tracker"));
	}

	private int top() {
		return Math.max(16, this.height / 2 - 99);
	}

	@Override
	protected void init() {
		int x = this.width / 2 - 100;
		int y = top();
		toggle("Slayer GUI", () -> Config.get().showHud, () -> Config.get().showHud = !Config.get().showHud, x, y);
		size(() -> Config.get().hudScale,
				step -> Config.get().hudScale = Config.resize(Config.get().hudScale, step), x, y + ROW);
		toggle("Blaze Drop Tracker", () -> Config.get().showDrops,
				() -> Config.get().showDrops = !Config.get().showDrops, x, y + ROW * 2);
		size(() -> Config.get().dropsScale,
				step -> Config.get().dropsScale = Config.resize(Config.get().dropsScale, step), x, y + ROW * 3);
		button("Move displays", () -> this.minecraft.setScreen(new MoveScreen()), x, y + ROW * 4, 200);
		button("Edit drops & prices", () -> this.minecraft.setScreen(new EditScreen(false)), x, y + ROW * 5, 200);
		button("Edit boss kills", () -> this.minecraft.setScreen(new EditScreen(true)), x, y + ROW * 6, 200);
		button("Match icons to drops", () -> this.minecraft.setScreen(new IconScreen()), x, y + ROW * 7, 200);
		button("Done", this::onClose, x, y + ROW * 8, 200);
	}

	private Button button(String label, Runnable action, int x, int y, int width) {
		return this.addRenderableWidget(Button.builder(Component.literal(label), button -> action.run())
				.pos(x, y).size(width, 20).build());
	}

	private void toggle(String name, BooleanSupplier on, Runnable flip, int x, int y) {
		this.addRenderableWidget(Button.builder(label(name, on), button -> {
			flip.run();
			Config.save();
			button.setMessage(label(name, on));
		}).pos(x, y).size(200, 20).build());
	}

	/** Smaller button, current size, bigger button. */
	private void size(DoubleSupplier scale, IntConsumer change, int x, int y) {
		Button middle = button(sizeText(scale), () -> { }, x + 42, y, 116);
		middle.active = false;
		button("-", () -> {
			change.accept(-1);
			Config.save();
			middle.setMessage(Component.literal(sizeText(scale)));
		}, x, y, 40);
		button("+", () -> {
			change.accept(1);
			Config.save();
			middle.setMessage(Component.literal(sizeText(scale)));
		}, x + 160, y, 40);
	}

	private static String sizeText(DoubleSupplier scale) {
		return "Size: " + Math.round(scale.getAsDouble() * 100) + "%";
	}

	private static Component label(String name, BooleanSupplier on) {
		return Component.literal(name + ": " + (on.getAsBoolean() ? "§aON" : "§cOFF"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(this.font, "Slayer Tracker", this.width / 2, top() - 12, 0xFFFFAA00);
	}
}
