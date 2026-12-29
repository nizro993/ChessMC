package com.mcchess.client.mixin;

import com.mcchess.client.screen.ChessMainScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {

	protected PauseScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("RETURN"))
	private void mcchess$addChessButton(CallbackInfo ci) {
		// Маленькая кнопка-пешка
		int size = 20;
		int x = this.width - size - 8;
		int y = 8;

		this.addRenderableWidget(Button.builder(Component.literal("♟"), button -> {
			this.minecraft.setScreen(new ChessMainScreen());
		}).bounds(x, y, size, size).build());
	}
}
