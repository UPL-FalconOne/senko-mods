package com.senko.uimarket.mixin;

import com.senko.uimarket.skin.SkinManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skip the chest texture; keep vanilla's background blur behind the frosted glass panel.
 * In 26.3 the chest texture is drawn by ContainerScreen.extractBackground, so the hook lives here.
 */
@Mixin(ContainerScreen.class)
public abstract class ChestBackgroundMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void senko$background(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ContainerScreen self = (ContainerScreen) (Object) this;
        if (SkinManager.active(self) == null) return;
        // frosted glass needs the blurred world behind it, like Senko UI: Dispatch (Talon, Dec 14)
        if (net.minecraft.client.Minecraft.getInstance().level != null) ((ScreenBlurInvoker) self).senko$blur(g);
        g.fill(0, 0, self.width, self.height, 0x50020308);
        ci.cancel();
    }
}
