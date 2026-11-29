package com.slayertracker;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.slayertracker.core.BlazeDrops;
import com.slayertracker.core.SlayerType;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Type over the boss kill counts, or over the Blaze drop counts and their prices. */
public class EditScreen extends Screen {
	private record Label(String text, int x, int y, int color) { }

	private final boolean bosses;
	private final List<Label> labels = new ArrayList<>();

	public EditScreen(boolean bosses) {
		super(Component.literal(bosses ? "Boss kills" : "Blaze drops"));
		this.bosses = bosses;
	}

	@Override
	protected void init() {
		this.labels.clear();
		if (this.bosses) bossRows();
		else dropRows();
		this.addRenderableWidget(Button.builder(Component.literal("Back"), button -> {
			Config.save();
			this.minecraft.setScreen(new MenuScreen());
		}).pos(this.width / 2 - 50, this.height - 24).size(100, 20).build());
	}

	private void bossRows() {
		int x = this.width / 2 - 80;
		int y = 36;
		for (SlayerType type : SlayerType.values()) {
			this.labels.add(new Label(type.display, x, y + 5, 0xFFFFFFFF));
			box(x + 90, y, 70, Long.toString(Config.get().kills(type)), text -> {
				double value = text.isBlank() ? 0 : BlazeDrops.parseCoins(text);
				if (value >= 0) Config.get().bossKills.put(type.name(), Math.round(value));
			});
			y += 22;
		}
	}

	/** Two columns: name, how many, price of one. */
	private void dropRows() {
		BlazeDrops.Item[] items = BlazeDrops.Item.values();
		int rows = (items.length + 1) / 2;
		int rowHeight = Math.max(17, Math.min(22, (this.height - 62) / rows));
		for (int column = 0; column < 2; column++) {
			int x = this.width / 2 - 208 + column * 212;
			this.labels.add(new Label("Drop", x, 22, 0xFFFFAA00));
			this.labels.add(new Label("Count", x + 112, 22, 0xFFFFAA00));
			this.labels.add(new Label("Price", x + 156, 22, 0xFFFFAA00));
		}
		for (int i = 0; i < items.length; i++) {
			BlazeDrops.Item item = items[i];
			int x = this.width / 2 - 208 + i / rows * 212;
			int y = 33 + i % rows * rowHeight;
			this.labels.add(new Label(this.font.plainSubstrByWidth(item.display, 108), x, y + 4, 0xFFFFFFFF));
			box(x + 112, y, 40, Long.toString(Tracker.blazeDrops().count(item)), text -> {
				double value = text.isBlank() ? 0 : BlazeDrops.parseCoins(text);
				if (value >= 0) Tracker.blazeDrops().set(item, Math.round(value));
			});
			Double price = Config.get().prices.get(item.name());
			box(x + 156, y, 50, price == null ? "" : BigDecimal.valueOf(price).stripTrailingZeros().toPlainString(), text -> {
				if (text.isBlank()) {
					Config.get().prices.remove(item.name());
					return;
				}
				double value = BlazeDrops.parseCoins(text);
				if (value >= 0) Config.get().prices.put(item.name(), value);
			});
		}
	}

	private void box(int x, int y, int width, String value, Consumer<String> changed) {
		EditBox box = new EditBox(this.font, x, y, width, 16, Component.empty());
		box.setMaxLength(15);
		box.setValue(value);
		box.setResponder(changed);
		this.addRenderableWidget(box);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(this.font, this.bosses ? "Boss kills" : "Blaze drops (prices like 5k or 250m)",
				this.width / 2, 8, 0xFFFFFFFF);
		for (Label label : this.labels) graphics.text(this.font, label.text(), label.x(), label.y(), label.color());
	}

	@Override
	public void removed() {
		Config.save();
		super.removed();
	}
}
