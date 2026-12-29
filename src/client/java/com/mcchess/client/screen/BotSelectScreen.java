package com.mcchess.client.screen;

import com.mcchess.client.chess.Style;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BotSelectScreen extends Screen {

	private final Screen parent;
	private final Style style;

	// Имя, рейтинг, сложность (влияет на силу бота через глубину/рандом)
	private static final Object[][] BOTS = {
			{"ItzRealMe", 2800, 3},
			{"Swight", 2400, 3},
			{"coldified", 2200, 2},
			{"Flowtives", 2000, 2},
			{"sweatgod", 1800, 2},
			{"Marlowww (хакер)", 3000, 4},
			{"Новичок", 400, 0},
			{"Средний", 1200, 1},
			{"Сильный", 1800, 2}
	};

	public BotSelectScreen(Screen parent, Style style) {
		super(Component.literal("Выбор бота"));
		this.parent = parent;
		this.style = style;
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int y = 40;

		for (Object[] bot : BOTS) {
			String name = (String) bot[0];
			int rating = (Integer) bot[1];
			int level = (Integer) bot[2];
			String label = name + "  (" + rating + ")";
			this.addRenderableWidget(Button.builder(Component.literal(label), btn -> {
				if (minecraft != null) {
					minecraft.setScreen(new ChessGameScreen(parent, style, false, name, rating));
				}
			}).bounds(centerX - 120, y, 240, 20).build());
			y += 24;
		}

		this.addRenderableWidget(Button.builder(Component.literal("Назад"), btn -> {
			if (minecraft != null) minecraft.setScreen(parent);
		}).bounds(centerX - 100, y + 10, 200, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.renderBackground(graphics, mouseX, mouseY, delta);
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, "Выбери бота и уровень", this.width / 2, 15, 0xFFFFFF);
		graphics.drawCenteredString(this.font, "Рейтинг влияет на силу игры", this.width / 2, this.height - 20, 0xAAAAAA);
	}
}
