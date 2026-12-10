package dev.senko.hud.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.senko.hud.MinimapFrame;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.HudMod;
import xaero.hud.minimap.common.config.option.MinimapProfiledConfigOptions;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.render.module.ModuleRenderContext;

/**
 * Senkō frame around Xaero's minimap. Only applied when Xaero's Minimap is installed (senkohud.xaero.mixins.json is
 * optional); every hook is require = 0, so a changed Xaero version just loses the frame instead of crashing.
 */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.module.MinimapRenderer", remap = false)
public abstract class XaeroMinimapMixin {
	private static final String RENDER = "render(Lxaero/hud/minimap/module/MinimapSession;Lxaero/hud/render/module/ModuleRenderContext;Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V";

	/** Where the map goes this frame; during the boot the map waits for its frame to power on. */
	@Inject(method = RENDER, at = @At("HEAD"), cancellable = true, require = 0)
	private void senkohud$head(MinimapSession session, ModuleRenderContext ctx, GuiGraphicsExtractor g, float pt, CallbackInfo ci) {
		try {
			if (session.getProcessor().isEnlargedMap()) return;
			Object shape = HudMod.INSTANCE.getHudConfigs().getClientConfigManager().getEffective(MinimapProfiledConfigOptions.SHAPE);
			boolean circle = shape instanceof Number n && n.intValue() == 1;
			MinimapFrame.update(ctx.x, ctx.y, ctx.w, ctx.h, ctx.screenWidth, session.getConfiguredWidth(), circle);
			if (MinimapFrame.hideMap()) ci.cancel();
		} catch (Throwable ignored) {
		}
	}

	/** Keep the map showing under the F7 editor, so the frame can be lined up with it. */
	@WrapOperation(method = RENDER, at = @At(value = "INVOKE", target = "Lxaero/hud/minimap/module/MinimapSession;getHideMinimapUnderScreen()Z"), require = 0)
	private boolean senkohud$showInEditor(MinimapSession session, Operation<Boolean> op) {
		return !MinimapFrame.editing() && op.call(session);
	}

	/** The frame goes on after Xaero has drawn everything, so it covers Xaero's own frame (never the map). */
	@Inject(method = RENDER, at = @At("TAIL"), require = 0)
	private void senkohud$frame(MinimapSession session, ModuleRenderContext ctx, GuiGraphicsExtractor g, float pt, CallbackInfo ci) {
		try {
			if (session.getProcessor().isEnlargedMap()) return;
			Object locked = HudMod.INSTANCE.getHudConfigs().getClientConfigManager().getEffective(MinimapProfiledConfigOptions.NORTH_LOCKED);
			MinimapFrame.draw(g, !(locked instanceof Boolean b) || b);
		} catch (Throwable ignored) {
		}
	}
}
