package dev.senko.ui.mixin;

import dev.senko.ui.QuadBatch;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps Senkō UI's batched rectangles (QuadBatch) in exact draw order: before anything else is added to the GUI this
 * frame (an element, text, an item, a picture-in-picture or a new stratum), the pending batch is submitted first, so
 * it lands where its first rectangle would have as a separate fill.
 */
@Mixin(GuiRenderState.class)
public abstract class GuiRenderStateMixin {
	private static void senkoui$flush() { if (QuadBatch.pending()) QuadBatch.flush(); }

	@Inject(method = "addGuiElement", at = @At("HEAD"))
	private void senkoui$beforeElement(CallbackInfo ci) { senkoui$flush(); }

	@Inject(method = "addText", at = @At("HEAD"))
	private void senkoui$beforeText(CallbackInfo ci) { senkoui$flush(); }

	@Inject(method = "addItem", at = @At("HEAD"))
	private void senkoui$beforeItem(CallbackInfo ci) { senkoui$flush(); }

	@Inject(method = "addPicturesInPictureState", at = @At("HEAD"))
	private void senkoui$beforePip(CallbackInfo ci) { senkoui$flush(); }

	@Inject(method = "nextStratum", at = @At("HEAD"))
	private void senkoui$beforeStratum(CallbackInfo ci) { senkoui$flush(); }
}
