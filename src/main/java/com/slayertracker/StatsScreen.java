package com.slayertracker;

import com.slayertracker.core.BlazeDrops;
import com.slayertracker.core.SlayerType;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The bosses killed and the Blaze drops counted so far. */
public class StatsScreen extends Screen {
	public StatsScreen() {
		super(Component.literal("Drops & Bosses"));
	}

	@Override
	protected void init() {
		this.addRenderableWidget(Button.builder(Component.literal("Back"), button -> this.minecraft.setScreen(new MenuScreen()))
				.pos(this.width / 2 - 50, this.height - 28).size(100, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		int left = this.width / 2 - 170;
		int right = this.width / 2 + 10;

		graphics.text(this.font, "Bosses killed", left, 20, 0xFFFFAA00);
		int y = 34;
		for (SlayerType type : SlayerType.values()) {
			graphics.text(this.font, type.display + ": " + Config.get().kills(type), left, y, 0xFFFFFFFF);
			y += 11;
		}

		graphics.text(this.font, "Blaze drops", right, 20, 0xFFFFAA00);
		y = 34;
		for (BlazeDrops.Item item : BlazeDrops.Item.values()) {
			String count = BlazeDrops.shortNumber(Tracker.blazeDrops().count(item));
			graphics.text(this.font, item.display + ": " + count, right, y, 0xFFFFFFFF);
			y += 11;
		}
	}
}
