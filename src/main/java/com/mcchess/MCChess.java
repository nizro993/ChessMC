package com.mcchess;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MCChess implements ModInitializer {
	public static final String MOD_ID = "mcchess";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("MC Chess загружен! (серверная часть минимальна, мод клиентский)");
	}
}
