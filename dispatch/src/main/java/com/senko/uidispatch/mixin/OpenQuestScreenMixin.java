package com.senko.uidispatch.mixin;

import com.senko.uidispatch.DispatchScreen;
import me.johardt.theseus.client.SenkoDispatchBridge;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Whenever Theseus opens its quest screen, open Dispatch instead. "Classic view" (Theseus's own screen, needed for
 * editing quests) is let through until that screen closes.
 */
@Mixin(Gui.class)
public abstract class OpenQuestScreenMixin {
    @Shadow public abstract void setScreen(Screen screen);
    @Shadow public abstract Screen screen();

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void senkodispatch$swap(Screen next, CallbackInfo ci) {
        if (!SenkoDispatchBridge.isTheseusScreen(next)) {
            // Leaving Theseus's own screen ends classic view.
            if (SenkoDispatchBridge.isTheseusScreen(screen())) DispatchScreen.classic = false;
            return;
        }
        if (DispatchScreen.classic) return;
        ci.cancel();
        if (screen() instanceof DispatchScreen d) { d.refresh(); return; }
        setScreen(new DispatchScreen());
    }
}
