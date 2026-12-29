package com.mcchess.client.screen;

import com.mcchess.client.chess.ChessGame;
import com.mcchess.client.chess.ChessGame.Analysis;
import com.mcchess.client.chess.ChessGame.Piece;
import com.mcchess.client.chess.Style;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ChessGameScreen extends Screen {

	private final Screen parent;
	private Style style;
	private final boolean vsFriend;
	private final String opponentName;
	private final int opponentRating;
	private final ChessGame game = new ChessGame();

	private int boardSize;
	private int boardX, boardY;
	private boolean showAnalysis = true;
	private String lastAnalysisMsg = "";
	private int playerRating = 800;
	private long whiteTimeMs = 10 * 60 * 1000L; // 10:00
	private long blackTimeMs = 10 * 60 * 1000L;
	private long lastTick = System.currentTimeMillis();

	public ChessGameScreen(Screen parent, Style style, boolean vsFriend, String opponentName) {
		this(parent, style, vsFriend, opponentName, 1200);
	}

	public ChessGameScreen(Screen parent, Style style, boolean vsFriend, String opponentName, int rating) {
		super(Component.literal("Партия"));
		this.parent = parent;
		this.style = style;
		this.vsFriend = vsFriend;
		this.opponentName = opponentName;
		this.opponentRating = rating;
	}

	@Override
	protected void init() {
		boardSize = Math.min(this.width - 40, this.height - 140);
		boardSize = (boardSize / 8) * 8;
		boardX = (this.width - boardSize) / 2;
		boardY = 55;

		int btnY = this.height - 28;

		this.addRenderableWidget(Button.builder(Component.literal(showAnalysis ? "Анализ ВКЛ" : "Анализ ВЫКЛ"), btn -> {
			showAnalysis = !showAnalysis;
			btn.setMessage(Component.literal(showAnalysis ? "Анализ ВКЛ" : "Анализ ВЫКЛ"));
		}).bounds(8, btnY, 90, 20).build());

		this.addRenderableWidget(Button.builder(Component.literal("Новая"), btn -> {
			game.reset();
			lastAnalysisMsg = "";
			whiteTimeMs = blackTimeMs = 10 * 60 * 1000L;
		}).bounds(105, btnY, 60, 20).build());

		this.addRenderableWidget(Button.builder(Component.literal("Стиль"), btn -> {
			Style[] all = Style.values();
			int idx = 0;
			for (int i = 0; i < all.length; i++) if (all[i] == style) { idx = (i + 1) % all.length; break; }
			style = all[idx];
		}).bounds(172, btnY, 55, 20).build());

		this.addRenderableWidget(Button.builder(Component.literal("Назад"), btn -> {
			if (minecraft != null) minecraft.setScreen(parent);
		}).bounds(this.width - 70, btnY, 60, 20).build());
	}

	private String formatTime(long ms) {
		long s = Math.max(0, ms / 1000);
		return String.format("%d:%02d", s / 60, s % 60);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// Тёмный фон как на chess.com
		g.fill(0, 0, this.width, this.height, 0xFF2C2118);

		// Тикает время
		long now = System.currentTimeMillis();
		long dt = now - lastTick;
		lastTick = now;
		if (!game.isGameOver()) {
			if (game.isWhiteToMove()) whiteTimeMs = Math.max(0, whiteTimeMs - dt);
			else blackTimeMs = Math.max(0, blackTimeMs - dt);
		}

		// === Верхняя панель соперника ===
		int panelH = 42;
		g.fill(0, 0, this.width, panelH, 0xFF1A140F);
		// Аватар-заглушка
		g.fill(8, 6, 38, 36, 0xFF444444);
		g.drawCenteredString(this.font, "♟", 23, 14, 0xFFFFFF);
		// Имя + рейтинг
		g.drawString(this.font, opponentName, 46, 10, 0xFFFFFF);
		g.drawString(this.font, String.valueOf(opponentRating), 46, 22, 0xAAAAAA);
		// Часы
		String blackClock = formatTime(blackTimeMs);
		int clockW = 70;
		g.fill(this.width - clockW - 10, 8, this.width - 10, 34, 0xFF3A2F25);
		g.drawCenteredString(this.font, blackClock, this.width - clockW / 2 - 10, 16, 0xFFFFFF);

		// === Нижняя панель игрока ===
		g.fill(0, this.height - 55, this.width, this.height - 30, 0xFF1A140F);
		g.fill(8, this.height - 52, 38, this.height - 32, 0xFF555555);
		g.drawCenteredString(this.font, "♟", 23, this.height - 48, 0xFFFFFF);
		g.drawString(this.font, "Вы", 46, this.height - 50, 0xFFFFFF);
		g.drawString(this.font, String.valueOf(playerRating), 46, this.height - 40, 0xAAAAAA);
		g.fill(this.width - clockW - 10, this.height - 52, this.width - 10, this.height - 32, 0xFF3A2F25);
		g.drawCenteredString(this.font, formatTime(whiteTimeMs), this.width - clockW / 2 - 10, this.height - 46, 0xFFFFFF);

		// === Доска ===
		int cell = boardSize / 8;
		for (int r = 0; r < 8; r++) {
			for (int c = 0; c < 8; c++) {
				boolean light = (r + c) % 2 == 0;
				int color = light ? style.lightColor : style.darkColor;
				int x = boardX + c * cell;
				int y = boardY + r * cell;
				g.fill(x, y, x + cell, y + cell, color);

				// Выделение выбранной клетки
				if (r == game.getSelectedRow() && c == game.getSelectedCol()) {
					g.fill(x, y, x + cell, y + cell, 0x88FFFF00);
				}

				// Фигура — рисуем крупно и с обводкой, чтобы не было прозрачности
				Piece p = game.get(r, c);
				if (p != Piece.EMPTY) {
					drawPiece(g, p, x, y, cell);
				}
			}
		}

		// Координаты
		for (int i = 0; i < 8; i++) {
			g.drawString(this.font, String.valueOf((char) ('a' + i)),
					boardX + i * cell + cell / 2 - 3, boardY + boardSize + 1, 0xCCCCCC);
			g.drawString(this.font, String.valueOf(8 - i),
					boardX - 9, boardY + i * cell + cell / 2 - 4, 0xCCCCCC);
		}

		// === История ходов сверху (как на скрине) ===
		var history = game.getMoveHistory();
		if (!history.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			int start = Math.max(0, history.size() - 8);
			for (int i = start; i < history.size(); i++) {
				if (i % 2 == 0) sb.append((i / 2 + 1)).append(". ");
				sb.append(history.get(i)).append("  ");
			}
			g.drawCenteredString(this.font, sb.toString(), this.width / 2, 44, 0xDDDDDD);
		}

		// Анализ последнего хода
		if (showAnalysis && !lastAnalysisMsg.isEmpty()) {
			g.drawCenteredString(this.font, lastAnalysisMsg, this.width / 2, boardY + boardSize + 14, 0xFFD700);
		}

		// Оценка
		int eval = game.evaluate();
		String evalStr = (eval >= 0 ? "+" : "") + String.format("%.1f", eval / 100.0);
		g.drawString(this.font, "Eval " + evalStr, 8, boardY + boardSize + 14, 0x55FF55);

		if (game.isGameOver()) {
			g.drawCenteredString(this.font, "Игра окончена: " + game.getResult(), this.width / 2, boardY + boardSize / 2, 0xFF5555);
		}

		super.render(g, mouseX, mouseY, delta);
	}

	/** Рисуем фигуру крупно, с тенью/обводкой — чтобы точно было видно */
	private void drawPiece(GuiGraphics g, Piece p, int x, int y, int cell) {
		String s = String.valueOf(p.unicode(style));
		int px = x + cell / 2 - 5;
		int py = y + cell / 2 - 5;

		// Обводка (чтобы не сливалось и не было "прозрачно")
		int outline = p.isWhite() ? 0xFF222222 : 0xFFEEEEEE;
		g.drawString(this.font, s, px - 1, py, outline, false);
		g.drawString(this.font, s, px + 1, py, outline, false);
		g.drawString(this.font, s, px, py - 1, outline, false);
		g.drawString(this.font, s, px, py + 1, outline, false);

		// Сама фигура
		int col = p.isWhite() ? 0xFFFFFFF0 : 0xFF111111;
		g.drawString(this.font, s, px, py, col, false);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button();
		if (button == 0 && !game.isGameOver()) {
			int cell = boardSize / 8;
			int c = (int) ((mouseX - boardX) / cell);
			int r = (int) ((mouseY - boardY) / cell);
			if (r >= 0 && r < 8 && c >= 0 && c < 8) {
				game.select(r, c);

				if (!game.isWhiteToMove() && !vsFriend && !game.isGameOver()) {
					game.makeBotMove();
				}

				var hist = game.getMoveHistory();
				if (!hist.isEmpty()) {
					String last = hist.get(hist.size() - 1);
					Analysis a = game.getAnalysis(last);
					if (a != null) {
						lastAnalysisMsg = a.name + "  " + last;
					}
				}
				return true;
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
