package dev.senko.hud.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.senko.hud.ChatHud;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** HH:MM timestamps in the gutter left of each message's first line while the chat is open. */
@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$1")
public abstract class ChatLineMixin {
	@WrapOperation(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;handleMessage(IFLnet/minecraft/util/FormattedCharSequence;)Z"))
	private boolean senkohud$stamp(ChatComponent.ChatGraphicsAccess g, int textTop, float opacity, FormattedCharSequence msg, Operation<Boolean> op,
								   @Local(argsOnly = true) GuiMessage.Line line, @Local(argsOnly = true, ordinal = 0) int lineIndex) {
		if (ChatHud.open && ChatHud.firstLine(line, lineIndex)) {
			FormattedCharSequence ts = FormattedCharSequence.forward(ChatHud.stamp(line.parent()), Style.EMPTY.withColor(0x6E7D96));
			g.updatePose(p -> p.translate(-ChatHud.TS_W, 0));
			op.call(g, textTop, opacity, ts);
			g.updatePose(p -> p.translate(ChatHud.TS_W, 0));
		}
		return op.call(g, textTop, opacity, msg);
	}
}
