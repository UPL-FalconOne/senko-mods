package dev.senko.hud.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.senko.hud.Boot;
import dev.senko.hud.ChatHud;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Moves the vanilla chat onto the Senkō CHAT element and restyles it (see ChatHud). */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	private static final String DRAW = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V";

	@Shadow public abstract boolean isChatFocused();

	@Inject(method = "getWidth()I", at = @At("HEAD"), cancellable = true)
	private void senkohud$width(CallbackInfoReturnable<Integer> cir) { cir.setReturnValue(ChatHud.width()); }

	@Inject(method = "getHeight()I", at = @At("HEAD"), cancellable = true)
	private void senkohud$height(CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(isChatFocused() ? ChatHud.heightFocused() : ChatHud.heightUnfocused());
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
			at = @At("HEAD"), cancellable = true)
	private void senkohud$panel(GuiGraphicsExtractor g, Font font, int ticks, int mx, int my, ChatComponent.DisplayMode mode, boolean ins, CallbackInfo ci) {
		ChatHud.current = (ChatComponent) (Object) this;
		if (mode.foreground) ChatHud.drawPanel(g);
		else if (Boot.chatAlpha() <= 0f) ci.cancel();
	}

	@Inject(method = DRAW, at = @At("HEAD"))
	private void senkohud$move(ChatComponent.ChatGraphicsAccess graphics, int screenHeight, int ticks, ChatComponent.DisplayMode mode, CallbackInfo ci) {
		ChatHud.current = (ChatComponent) (Object) this;
		ChatHud.open = mode.foreground;
		float[] o = ChatHud.offset(screenHeight, mode.foreground);
		graphics.updatePose(p -> p.translate(o[0], o[1]));
	}

	/** Text opacity follows the boot fade-in while the chat is closed. */
	@ModifyVariable(method = DRAW, at = @At("STORE"), ordinal = 1)
	private float senkohud$textOpacity(float v) { return ChatHud.open ? v : v * Boot.chatAlpha(); }

	/** The per-line black background becomes the Senkō glass strip (closed chat) or nothing (open chat: the panel). */
	@WrapOperation(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
	private static void senkohud$lineBg(ChatComponent.ChatGraphicsAccess g, int x0, int y0, int x1, int y1, int color, Operation<Void> op,
										@Local(argsOnly = true, ordinal = 1) float alpha) {
		ChatHud.lineBackground(g, x0, y0, x1, y1, alpha);
	}

	/** Vanilla's scrollbar is replaced by the panel's own. */
	@WrapOperation(method = DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
	private void senkohud$fills(ChatComponent.ChatGraphicsAccess g, int x0, int y0, int x1, int y1, int color, Operation<Void> op) {
		int rgb = color & 0xFFFFFF;
		if (rgb == 0xCCCCCC || rgb == 3355562 || rgb == 13382451) return;
		op.call(g, x0, y0, x1, y1, color);
	}

	@Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"))
	private void senkohud$received(GuiMessage m, CallbackInfo ci) { ChatHud.received(m); }

	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component senkohud$restyle(Component c) { return ChatHud.restyle(c); }
}
