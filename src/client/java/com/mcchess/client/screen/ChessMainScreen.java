package com.mcchess.client.screen;

import com.mcchess.client.chess.Style;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ChessMainScreen extends Screen {

	private Style currentStyle = Style.CHESSCOM;

	public ChessMainScreen() {
		super(Component.literal("MC Chess"));
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int y = 50;

		this.addRenderableWidget(Button.builder(
				Component.literal("Стиль доски: " + currentStyle.getDisplayName()),
				btn -> {
					Style[] all = Style.values();
					int idx = 0;
					for (int i = 0; i < all.length; i++) if (all[i] == currentStyle) { idx = (i + 1) % all.length; break; }
					currentStyle = all[idx];
					btn.setMessage(Component.literal("Стиль доски: " + currentStyle.getDisplayName()));
				}
		).bounds(centerX - 110, y, 220, 20).build());
		y += 35;

		this.addRenderableWidget(Button.builder(Component.literal("▶ Играть vs Бот"), btn -> {
			if (minecraft != null) {
				minecraft.setScreen(new BotSelectScreen(this, currentStyle));
			}
		}).bounds(centerX - 110, y, 220, 20).build());
		y += 25;

		this.addRenderableWidget(Button.builder(Component.literal("👥 Играть с другом (локально)"), btn -> {
			if (minecraft != null) {
				minecraft.setScreen(new ChessGameScreen(this, currentStyle, true, "Друг", 1000));
			}
		}).bounds(centerX - 110, y, 220, 20).build());
		y += 25;

		this.addRenderableWidget(Button.builder(Component.literal("🔍 Поиск игры (скоро)"), btn -> {
		}).bounds(centerX - 110, y, 220, 20).build());
		y += 40;

		this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), btn -> this.onClose())
				.bounds(centerX - 110, y, 220, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.renderBackground(graphics, mouseX, mouseY, delta);
		super.render(graphics, mouseX, mouseY, delta);

		graphics.drawCenteredString(this.font, "♟ MC Chess", this.width / 2, 18, 0xFFFFFF);
		graphics.drawCenteredString(this.font, "Стили: Chess.com / Классика / Пиксельный / Дерево", this.width / 2, this.height - 25, 0xAAAAAA);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
