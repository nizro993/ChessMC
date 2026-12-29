package com.mcchess.client;

import net.fabricmc.api.ClientModInitializer;

public class MCChessClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Клавиша C убрана. Меню открывается через кнопку-пешку в паузе
		// и через Mod Menu (если установлен).
	}
}
