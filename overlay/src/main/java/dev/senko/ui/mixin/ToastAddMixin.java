package dev.senko.ui.mixin;

import dev.senko.ui.Fx;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A new toast plays the Harbor Terminal confirm chirp. */
@Mixin(ToastManager.class)
public abstract class ToastAddMixin {
	@Inject(method = "addToast", at = @At("HEAD"))
	private void senkoui$add(Toast toast, CallbackInfo ci) {
		if (dev.senko.ui.Config.get().styleToasts) Fx.sound("confirm");
	}
}
