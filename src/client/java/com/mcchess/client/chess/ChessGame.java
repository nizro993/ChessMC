package com.mcchess.client.chess;

import java.util.*;

/**
 * Шахматная логика + оценка позиции в стиле Stockfish (material + PST).
 * Классификация ходов: Brilliant / Great / Good / Book / Inaccuracy / Mistake / Blunder / Miss
 * на основе изменения оценки в сантипешках.
 */
public class ChessGame {

	public enum Piece {
		EMPTY, W_PAWN, W_KNIGHT, W_BISHOP, W_ROOK, W_QUEEN, W_KING,
		B_PAWN, B_KNIGHT, B_BISHOP, B_ROOK, B_QUEEN, B_KING;

		public boolean isWhite() { return this.ordinal() >= 1 && this.ordinal() <= 6; }
		public boolean isBlack() { return this.ordinal() >= 7; }

		public char unicode(Style style) {
			return switch (this) {
				case W_PAWN -> '♙'; case W_KNIGHT -> '♘'; case W_BISHOP -> '♗';
				case W_ROOK -> '♖'; case W_QUEEN -> '♕'; case W_KING -> '♔';
				case B_PAWN -> '♟'; case B_KNIGHT -> '♞'; case B_BISHOP -> '♝';
				case B_ROOK -> '♜'; case B_QUEEN -> '♛'; case B_KING -> '♚';
				default -> ' ';
			};
		}

		public int material() {
			return switch (this) {
				case W_PAWN, B_PAWN -> 100;
				case W_KNIGHT, B_KNIGHT -> 320;
				case W_BISHOP, B_BISHOP -> 330;
				case W_ROOK, B_ROOK -> 500;
				case W_QUEEN, B_QUEEN -> 900;
				case W_KING, B_KING -> 20000;
				default -> 0;
			};
		}
	}

	public enum Analysis {
		BRILLIANT("Brilliant", 0x00E5E5),
		GREAT("Great", 0x22C55E),
		GOOD("Good", 0x86EFAC),
		BOOK("Book", 0xA3A3A3),
		INACCURACY("Inaccuracy", 0xFACC15),
		MISTAKE("Mistake", 0xFB923C),
		BLUNDER("Blunder", 0xEF4444),
		MISS("Miss", 0xF472B6);

		public final String name;
		public final int color;

		Analysis(String name, int color) {
			this.name = name;
			this.color = color;
		}
	}

	// Простые Piece-Square Tables (для белых, для чёрных зеркалим)
	private static final int[] PAWN_PST = {
			0,  0,  0,  0,  0,  0,  0,  0,
			50, 50, 50, 50, 50, 50, 50, 50,
			10, 10, 20, 30, 30, 20, 10, 10,
			5,  5, 10, 25, 25, 10,  5,  5,
			0,  0,  0, 20, 20,  0,  0,  0,
			5, -5,-10,  0,  0,-10, -5,  5,
			5, 10, 10,-20,-20, 10, 10,  5,
			0,  0,  0,  0,  0,  0,  0,  0
	};
	private static final int[] KNIGHT_PST = {
			-50,-40,-30,-30,-30,-30,-40,-50,
			-40,-20,  0,  0,  0,  0,-20,-40,
			-30,  0, 10, 15, 15, 10,  0,-30,
			-30,  5, 15, 20, 20, 15,  5,-30,
			-30,  0, 15, 20, 20, 15,  0,-30,
			-30,  5, 10, 15, 15, 10,  5,-30,
			-40,-20,  0,  5,  5,  0,-20,-40,
			-50,-40,-30,-30,-30,-30,-40,-50
	};
	private static final int[] BISHOP_PST = {
			-20,-10,-10,-10,-10,-10,-10,-20,
			-10,  0,  0,  0,  0,  0,  0,-10,
			-10,  0,  5, 10, 10,  5,  0,-10,
			-10,  5,  5, 10, 10,  5,  5,-10,
			-10,  0, 10, 10, 10, 10,  0,-10,
			-10, 10, 10, 10, 10, 10, 10,-10,
			-10,  5,  0,  0,  0,  0,  5,-10,
			-20,-10,-10,-10,-10,-10,-10,-20
	};
	private static final int[] ROOK_PST = {
			0,  0,  0,  0,  0,  0,  0,  0,
			5, 10, 10, 10, 10, 10, 10,  5,
			-5,  0,  0,  0,  0,  0,  0, -5,
			-5,  0,  0,  0,  0,  0,  0, -5,
			-5,  0,  0,  0,  0,  0,  0, -5,
			-5,  0,  0,  0,  0,  0,  0, -5,
			-5,  0,  0,  0,  0,  0,  0, -5,
			0,  0,  0,  5,  5,  0,  0,  0
	};
	private static final int[] QUEEN_PST = {
			-20,-10,-10, -5, -5,-10,-10,-20,
			-10,  0,  0,  0,  0,  0,  0,-10,
			-10,  0,  5,  5,  5,  5,  0,-10,
			-5,  0,  5,  5,  5,  5,  0, -5,
			0,  0,  5,  5,  5,  5,  0, -5,
			-10,  5,  5,  5,  5,  5,  0,-10,
			-10,  0,  5,  0,  0,  0,  0,-10,
			-20,-10,-10, -5, -5,-10,-10,-20
	};
	private static final int[] KING_PST = {
			-30,-40,-40,-50,-50,-40,-40,-30,
			-30,-40,-40,-50,-50,-40,-40,-30,
			-30,-40,-40,-50,-50,-40,-40,-30,
			-30,-40,-40,-50,-50,-40,-40,-30,
			-20,-30,-30,-40,-40,-30,-30,-20,
			-10,-20,-20,-20,-20,-20,-20,-10,
			20, 20,  0,  0,  0,  0, 20, 20,
			20, 30, 10,  0,  0, 10, 30, 20
	};

	private final Piece[][] board = new Piece[8][8];
	private boolean whiteToMove = true;
	private int selectedRow = -1, selectedCol = -1;
	private final List<String> moveHistory = new ArrayList<>();
	private final Map<String, Analysis> analysisMap = new HashMap<>();
	private final Map<String, Integer> evalMap = new HashMap<>(); // eval after move (cp, white perspective)
	private boolean gameOver = false;
	private String result = "";
	private final Random random = new Random();
	private int lastEval = 0;

	public ChessGame() {
		reset();
	}

	public void reset() {
		for (int r = 0; r < 8; r++)
			for (int c = 0; c < 8; c++) board[r][c] = Piece.EMPTY;

		board[7][0] = Piece.W_ROOK; board[7][1] = Piece.W_KNIGHT; board[7][2] = Piece.W_BISHOP;
		board[7][3] = Piece.W_QUEEN; board[7][4] = Piece.W_KING; board[7][5] = Piece.W_BISHOP;
		board[7][6] = Piece.W_KNIGHT; board[7][7] = Piece.W_ROOK;
		for (int c = 0; c < 8; c++) board[6][c] = Piece.W_PAWN;

		board[0][0] = Piece.B_ROOK; board[0][1] = Piece.B_KNIGHT; board[0][2] = Piece.B_BISHOP;
		board[0][3] = Piece.B_QUEEN; board[0][4] = Piece.B_KING; board[0][5] = Piece.B_BISHOP;
		board[0][6] = Piece.B_KNIGHT; board[0][7] = Piece.B_ROOK;
		for (int c = 0; c < 8; c++) board[1][c] = Piece.B_PAWN;

		whiteToMove = true;
		selectedRow = selectedCol = -1;
		moveHistory.clear();
		analysisMap.clear();
		evalMap.clear();
		gameOver = false;
		result = "";
		lastEval = evaluate();
	}

	public Piece get(int row, int col) {
		if (row < 0 || row > 7 || col < 0 || col > 7) return Piece.EMPTY;
		return board[row][col];
	}

	public boolean isWhiteToMove() { return whiteToMove; }
	public boolean isGameOver() { return gameOver; }
	public String getResult() { return result; }
	public List<String> getMoveHistory() { return moveHistory; }
	public Analysis getAnalysis(String move) { return analysisMap.get(move); }
	public Integer getEval(String move) { return evalMap.get(move); }

	public void select(int row, int col) {
		if (gameOver) return;
		Piece p = get(row, col);
		if (selectedRow == -1) {
			if (p != Piece.EMPTY && ((whiteToMove && p.isWhite()) || (!whiteToMove && p.isBlack()))) {
				selectedRow = row;
				selectedCol = col;
			}
		} else {
			if (selectedRow == row && selectedCol == col) {
				selectedRow = selectedCol = -1;
			} else if (tryMove(selectedRow, selectedCol, row, col)) {
				selectedRow = selectedCol = -1;
			} else if (p != Piece.EMPTY && ((whiteToMove && p.isWhite()) || (!whiteToMove && p.isBlack()))) {
				selectedRow = row;
				selectedCol = col;
			} else {
				selectedRow = selectedCol = -1;
			}
		}
	}

	public int getSelectedRow() { return selectedRow; }
	public int getSelectedCol() { return selectedCol; }

	private boolean tryMove(int fromR, int fromC, int toR, int toC) {
		Piece moving = board[fromR][fromC];
		if (moving == Piece.EMPTY) return false;
		if (!isPseudoLegal(fromR, fromC, toR, toC, moving)) return false;

		int evalBefore = lastEval;
		Piece captured = board[toR][toC];
		boolean wasCapture = captured != Piece.EMPTY;
		boolean wasSacrifice = wasCapture && moving.material() < captured.material() - 50;

		board[toR][toC] = moving;
		board[fromR][fromC] = Piece.EMPTY;

		int evalAfter = evaluate();
		lastEval = evalAfter;

		// С точки зрения того, кто ходил
		int delta = whiteToMove ? (evalAfter - evalBefore) : (evalBefore - evalAfter);

		String san = toSan(fromR, fromC, toR, toC, moving, captured);
		moveHistory.add(san);

		Analysis a = classify(delta, wasCapture, wasSacrifice, moveHistory.size());
		analysisMap.put(san, a);
		evalMap.put(san, evalAfter);

		whiteToMove = !whiteToMove;

		if (moveHistory.size() > 100) {
			gameOver = true;
			result = "Ничья (слишком много ходов)";
		}
		return true;
	}

	/** Классификация как на chess.com примерно по centipawn loss / gain */
	private Analysis classify(int delta, boolean capture, boolean sacrifice, int moveNum) {
		// delta > 0 = улучшение позиции для того, кто ходил
		if (moveNum <= 8 && Math.abs(delta) < 40) return Analysis.BOOK;

		if (delta >= 250 || (sacrifice && delta >= 80)) return Analysis.BRILLIANT;
		if (delta >= 120) return Analysis.GREAT;
		if (delta >= 40) return Analysis.GOOD;
		if (delta >= -30) return Analysis.BOOK; // или просто нормальный ход
		if (delta >= -80) return Analysis.INACCURACY;
		if (delta >= -180) return Analysis.MISTAKE;
		if (delta >= -350) return Analysis.BLUNDER;
		return Analysis.MISS;
	}

	/** Оценка позиции: + = белые лучше (в сантипешках) */
	public int evaluate() {
		int score = 0;
		for (int r = 0; r < 8; r++) {
			for (int c = 0; c < 8; c++) {
				Piece p = board[r][c];
				if (p == Piece.EMPTY) continue;
				int mat = p.material();
				int pst = getPst(p, r, c);
				if (p.isWhite()) {
					score += mat + pst;
				} else {
					score -= mat + pst;
				}
			}
		}
		return score;
	}

	private int getPst(Piece p, int r, int c) {
		int idx = r * 8 + c;
		int mirror = (7 - r) * 8 + c;
		return switch (p) {
			case W_PAWN -> PAWN_PST[idx];
			case B_PAWN -> PAWN_PST[mirror];
			case W_KNIGHT -> KNIGHT_PST[idx];
			case B_KNIGHT -> KNIGHT_PST[mirror];
			case W_BISHOP -> BISHOP_PST[idx];
			case B_BISHOP -> BISHOP_PST[mirror];
			case W_ROOK -> ROOK_PST[idx];
			case B_ROOK -> ROOK_PST[mirror];
			case W_QUEEN -> QUEEN_PST[idx];
			case B_QUEEN -> QUEEN_PST[mirror];
			case W_KING -> KING_PST[idx];
			case B_KING -> KING_PST[mirror];
			default -> 0;
		};
	}

	private boolean isPseudoLegal(int fr, int fc, int tr, int tc, Piece p) {
		int dr = tr - fr;
		int dc = tc - fc;
		Piece target = board[tr][tc];
		if (target != Piece.EMPTY && ((p.isWhite() && target.isWhite()) || (p.isBlack() && target.isBlack()))) {
			return false;
		}

		switch (p) {
			case W_PAWN -> {
				if (dc == 0 && target == Piece.EMPTY) {
					if (dr == -1) return true;
					if (fr == 6 && dr == -2 && board[5][fc] == Piece.EMPTY) return true;
				}
				if (Math.abs(dc) == 1 && dr == -1 && target.isBlack()) return true;
			}
			case B_PAWN -> {
				if (dc == 0 && target == Piece.EMPTY) {
					if (dr == 1) return true;
					if (fr == 1 && dr == 2 && board[2][fc] == Piece.EMPTY) return true;
				}
				if (Math.abs(dc) == 1 && dr == 1 && target.isWhite()) return true;
			}
			case W_KNIGHT, B_KNIGHT -> {
				return (Math.abs(dr) == 2 && Math.abs(dc) == 1) || (Math.abs(dr) == 1 && Math.abs(dc) == 2);
			}
			case W_BISHOP, B_BISHOP -> {
				return Math.abs(dr) == Math.abs(dc) && pathClear(fr, fc, tr, tc);
			}
			case W_ROOK, B_ROOK -> {
				return (dr == 0 || dc == 0) && pathClear(fr, fc, tr, tc);
			}
			case W_QUEEN, B_QUEEN -> {
				return ((dr == 0 || dc == 0) || Math.abs(dr) == Math.abs(dc)) && pathClear(fr, fc, tr, tc);
			}
			case W_KING, B_KING -> {
				return Math.abs(dr) <= 1 && Math.abs(dc) <= 1;
			}
			default -> {}
		}
		return false;
	}

	private boolean pathClear(int fr, int fc, int tr, int tc) {
		int dr = Integer.compare(tr, fr);
		int dc = Integer.compare(tc, fc);
		int r = fr + dr, c = fc + dc;
		while (r != tr || c != tc) {
			if (board[r][c] != Piece.EMPTY) return false;
			r += dr;
			c += dc;
		}
		return true;
	}

	private String toSan(int fr, int fc, int tr, int tc, Piece p, Piece captured) {
		char file = (char) ('a' + tc);
		int rank = 8 - tr;
		String piece = switch (p) {
			case W_KNIGHT, B_KNIGHT -> "N";
			case W_BISHOP, B_BISHOP -> "B";
			case W_ROOK, B_ROOK -> "R";
			case W_QUEEN, B_QUEEN -> "Q";
			case W_KING, B_KING -> "K";
			default -> "";
		};
		String capture = captured != Piece.EMPTY ? "x" : "";
		if (p == Piece.W_PAWN || p == Piece.B_PAWN) {
			if (captured != Piece.EMPTY) return (char) ('a' + fc) + "x" + file + rank;
			return "" + file + rank;
		}
		return piece + capture + file + rank;
	}

	/** Бот делает лучший ход по оценке (глубина 1) */
	public void makeBotMove() {
		if (gameOver || whiteToMove) return;

		List<int[]> moves = new ArrayList<>();
		for (int r = 0; r < 8; r++) {
			for (int c = 0; c < 8; c++) {
				Piece p = board[r][c];
				if (!p.isBlack()) continue;
				for (int tr = 0; tr < 8; tr++) {
					for (int tc = 0; tc < 8; tc++) {
						if (isPseudoLegal(r, c, tr, tc, p)) {
							moves.add(new int[]{r, c, tr, tc});
						}
					}
				}
			}
		}

		if (moves.isEmpty()) {
			gameOver = true;
			result = "Мат / Пат";
			return;
		}

		// Выбираем ход с лучшей оценкой для чёрных (минимизируем score)
		int bestScore = Integer.MAX_VALUE;
		List<int[]> bestMoves = new ArrayList<>();

		for (int[] m : moves) {
			Piece moving = board[m[0]][m[1]];
			Piece captured = board[m[2]][m[3]];
			board[m[2]][m[3]] = moving;
			board[m[0]][m[1]] = Piece.EMPTY;

			int score = evaluate();

			board[m[0]][m[1]] = moving;
			board[m[2]][m[3]] = captured;

			if (score < bestScore) {
				bestScore = score;
				bestMoves.clear();
				bestMoves.add(m);
			} else if (score == bestScore) {
				bestMoves.add(m);
			}
		}

		int[] chosen = bestMoves.get(random.nextInt(bestMoves.size()));
		tryMove(chosen[0], chosen[1], chosen[2], chosen[3]);
	}
}
