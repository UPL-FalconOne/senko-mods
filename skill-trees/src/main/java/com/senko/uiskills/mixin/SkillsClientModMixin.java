package com.senko.uiskills.mixin;

import com.senko.uiskills.SenkoSkillsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.puffish.skillsmod.client.SkillsClientMod;
import net.puffish.skillsmod.client.data.ClientSkillScreenData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/** Opens the Senkō screen instead of Pufferfish's own, when every tree uses the Senkō layout. */
@Mixin(value = SkillsClientMod.class, remap = false)
public abstract class SkillsClientModMixin {
    @Shadow @Final private ClientSkillScreenData screenData;

    @Inject(method = "openScreen", at = @At("HEAD"), cancellable = true)
    private void senkoui$open(Optional<Identifier> categoryId, CallbackInfo ci) {
        if (SenkoSkillsScreen.supports(screenData)) {
            Minecraft.getInstance().gui.setScreen(new SenkoSkillsScreen(screenData, categoryId));
            ci.cancel();
        }
    }
}
