package com.mcchess.client.chess;

public enum Style {
	CHESSCOM("Chess.com", 0xFFF0D9B5, 0xFFB58863),  // как на скриншоте
	CLASSIC("Классика", 0xFFEEEED2, 0xFF769656),
	PIXEL("Пиксельный", 0xFFC0C0C0, 0xFF606060),
	WOOD("Дерево", 0xFFE8C39E, 0xFF9C6B3F);

	private final String displayName;
	public final int lightColor;
	public final int darkColor;

	Style(String displayName, int light, int dark) {
		this.displayName = displayName;
		this.lightColor = light;
		this.darkColor = dark;
	}

	public String getDisplayName() {
		return displayName;
	}
}
