package dev.senko.ui.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.senko.ui.VanillaSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Toast backgrounds (advancement, recipe, system, tutorial, now playing) become Senkō glass. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class ToastSkinMixin {
	@Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", at = @At("HEAD"), cancellable = true)
	private void senkoui$toast(RenderPipeline pipeline, Identifier id, int x, int y, int w, int h, CallbackInfo ci) {
		if (VanillaSkin.toastBackground((GuiGraphicsExtractor) (Object) this, id, x, y, w, h)) ci.cancel();
	}
}
