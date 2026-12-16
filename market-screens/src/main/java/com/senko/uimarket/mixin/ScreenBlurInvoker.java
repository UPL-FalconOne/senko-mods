package com.senko.uimarket.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the background mixins draw vanilla's blurred world behind the frosted glass panel. */
@Mixin(Screen.class)
public interface ScreenBlurInvoker {
    @Invoker("extractBlurredBackground")
    void senko$blur(GuiGraphicsExtractor g);
}
