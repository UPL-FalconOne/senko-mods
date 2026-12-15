package com.senko.uimarket.mixin;

import com.senko.uimarket.skin.SkinManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Economy Craft's typing box is an anvil: skip the anvil texture when the Senko search skin is showing. */
@Mixin(AnvilScreen.class)
public abstract class AnvilBackgroundMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void senko$background(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        AnvilScreen self = (AnvilScreen) (Object) this;
        if (SkinManager.active(self) == null) return;
        // frosted glass needs the blurred world behind it, like Senko UI: Dispatch (Talon, Dec 14)
        if (net.minecraft.client.Minecraft.getInstance().level != null) ((ScreenBlurInvoker) self).senko$blur(g);
        g.fill(0, 0, self.width, self.height, 0x50020308);
        ci.cancel();
    }
}
