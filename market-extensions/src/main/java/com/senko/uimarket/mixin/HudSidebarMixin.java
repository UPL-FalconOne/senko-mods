package com.senko.uimarket.mixin;

import com.senko.uimarket.skin.Sidebar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Economy Craft's balance sidebar (objective "eco_balance") drawn as a Senko glass panel. Other sidebars stay vanilla. */
@Mixin(Hud.class)
public abstract class HudSidebarMixin {
    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void senko$sidebar(GuiGraphicsExtractor g, Objective objective, CallbackInfo ci) {
        if (!Sidebar.handles(objective)) return;
        ci.cancel();
        Sidebar.draw(g, objective);
    }
}
