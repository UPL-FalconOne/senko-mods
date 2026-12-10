package dev.senko.hud.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** In chat, suggestion lists and the command usage hint sit above the (moved) input field instead of the screen bottom. */
@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
	@Shadow @Final private Screen screen;
	@Shadow @Final private EditBox input;

	@ModifyExpressionValue(method = {"showSuggestions", "extractUsage"}, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/Screen;height:I"))
	private int senkohud$anchor(int height) {
		return screen instanceof ChatScreen ? input.getY() + 12 : height;
	}
}
