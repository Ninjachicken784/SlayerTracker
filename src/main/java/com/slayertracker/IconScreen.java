package com.slayertracker;

import com.slayertracker.core.BlazeDrops;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Click an icon to choose which drop it counts. */
public class IconScreen extends Screen {
	private String selected;

	public IconScreen() {
		super(Component.literal("Match icons to drops"));
	}

	@Override
	protected void init() {
		this.addRenderableWidget(Button.builder(Component.literal("Back"), button -> this.minecraft.setScreen(new MenuScreen()))
				.pos(this.width / 2 - 50, this.height - 24).size(100, 20).build());
	}

	/** The tracker is shown as big as fits, up to 130%. */
	private float scale() {
		return Math.min(1.3f, (this.width - 8) / (float) DropHud.WIDTH);
	}

	private int left() {
		return (this.width - Math.round(DropHud.WIDTH * scale())) / 2;
	}

	private int top() {
		return 46;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		String icon = DropHud.iconAt((event.x() - left()) / scale(), (event.y() - top()) / scale());
		if (icon != null && (event.button() == 0 || event.button() == 1)) {
			BlazeDrops.Item next = BlazeDrops.cycle(DropHud.itemForIcon(icon), event.button() == 0 ? 1 : -1);
			Config.get().iconDrops.put(icon, next == null ? "" : next.name());
			Config.save();
			this.selected = icon;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		graphics.centeredText(this.font, "Left click an icon: next drop. Right click: back.", this.width / 2, 10, 0xFFFFFFFF);
		DropHud.draw(graphics, this.minecraft, left(), top(), scale());
		String icon = DropHud.iconAt((mouseX - left()) / scale(), (mouseY - top()) / scale());
		if (icon == null) icon = this.selected;
		if (icon != null) {
			BlazeDrops.Item item = DropHud.itemForIcon(icon);
			graphics.centeredText(this.font, "This icon counts: " + (item == null ? "nothing (grey 0)" : item.display),
					this.width / 2, 26, 0xFFFFFF55);
		}
	}
}
