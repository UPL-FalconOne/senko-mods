package dev.senko.ui.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerTabOverlay.class)
public interface TabListAccessor {
	@Accessor("header") Component senkoui$getHeader();
	@Accessor("footer") Component senkoui$getFooter();
}
