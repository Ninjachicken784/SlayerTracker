package com.slayertracker;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Turns the two displays on and off, and opens the other screens. */
public class MenuScreen extends Screen {
	public MenuScreen() {
		super(Component.literal("Slayer Tracker"));
	}

	@Override
	protected void init() {
		int x = this.width / 2 - 100;
		int y = this.height / 2 - 60;
		toggle("Slayer GUI", () -> Config.get().showHud, () -> Config.get().showHud = !Config.get().showHud, x, y);
		toggle("Blaze Drop Tracker", () -> Config.get().showDrops, () -> Config.get().showDrops = !Config.get().showDrops, x, y + 24);
		button("Move displays", () -> this.minecraft.setScreen(new MoveScreen()), x, y + 48);
		button("Drops & Bosses", () -> this.minecraft.setScreen(new StatsScreen()), x, y + 72);
		button("Done", this::onClose, x, y + 104);
	}

	private void button(String label, Runnable action, int x, int y) {
		this.addRenderableWidget(Button.builder(Component.literal(label), button -> action.run())
				.pos(x, y).size(200, 20).build());
	}

	private void toggle(String name, BooleanSupplier on, Runnable flip, int x, int y) {
		this.addRenderableWidget(Button.builder(label(name, on), button -> {
			flip.run();
			Config.save();
			button.setMessage(label(name, on));
		}).pos(x, y).size(200, 20).build());
	}

	private static Component label(String name, BooleanSupplier on) {
		return Component.literal(name + ": " + (on.getAsBoolean() ? "§aON" : "§cOFF"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(this.font, "Slayer Tracker", this.width / 2, this.height / 2 - 78, 0xFFFFAA00);
	}
}
