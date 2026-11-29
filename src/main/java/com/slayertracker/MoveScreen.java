package com.slayertracker;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the displays that are turned on to where you want them. */
public class MoveScreen extends Screen {
	private enum Target { NONE, TEXT, DROPS }

	private Target dragging = Target.NONE;
	private int grabX;
	private int grabY;

	public MoveScreen() {
		super(Component.literal("Move Slayer GUI"));
	}

	@Override
	protected void init() {
		this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose())
				.pos(this.width / 2 - 50, this.height - 28).size(100, 20).build());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, this.width, this.height, 0x66000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		this.extractBackground(graphics, mouseX, mouseY, delta);
		graphics.centeredText(this.font, "Drag a display to move it", this.width / 2, 10, 0xFFFFFFFF);
		if (Config.get().showDrops) {
			DropHud.draw(graphics, this.minecraft, DropHud.x(this.width), DropHud.y(this.height));
		}
		if (Config.get().showHud) {
			Hud.draw(graphics, this.minecraft, Hud.x(this.minecraft, this.width), Hud.y(this.minecraft, this.height));
		}
		super.extractRenderState(graphics, mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			// The text is drawn on top, so it is picked first.
			if (Config.get().showHud && grab(Target.TEXT, event, Hud.x(this.minecraft, this.width),
					Hud.y(this.minecraft, this.height), Hud.width(this.minecraft), Hud.height(this.minecraft))) {
				return true;
			}
			if (Config.get().showDrops && grab(Target.DROPS, event, DropHud.x(this.width), DropHud.y(this.height),
					DropHud.WIDTH, DropHud.HEIGHT)) {
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private boolean grab(Target target, MouseButtonEvent event, int x, int y, int width, int height) {
		if (event.x() < x || event.x() > x + width || event.y() < y || event.y() > y + height) return false;
		this.dragging = target;
		this.grabX = (int) event.x() - x;
		this.grabY = (int) event.y() - y;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (this.dragging == Target.NONE) return super.mouseDragged(event, dragX, dragY);
		int x = Math.max(0, (int) event.x() - this.grabX);
		int y = Math.max(0, (int) event.y() - this.grabY);
		if (this.dragging == Target.TEXT) {
			Config.get().hudX = x;
			Config.get().hudY = y;
		} else {
			Config.get().dropsX = x;
			Config.get().dropsY = y;
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.dragging != Target.NONE) {
			this.dragging = Target.NONE;
			Config.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		Config.save();
		super.onClose();
	}
}
