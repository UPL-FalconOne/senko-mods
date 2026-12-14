package com.senko.uimarket.mixin;

import com.senko.uimarket.skin.HoldScreen;
import com.senko.uimarket.skin.SkinManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server closed a skinned menu right after a button click: show the empty Senko panel until the next menu opens. */
@Mixin(ClientPacketListener.class)
public abstract class ContainerCloseMixin {
    @Inject(method = "handleContainerClose", at = @At("TAIL"))
    private void senko$hold(ClientboundContainerClosePacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() == null && SkinManager.expectingNextMenu()) mc.gui.setScreen(new HoldScreen());
    }
}
