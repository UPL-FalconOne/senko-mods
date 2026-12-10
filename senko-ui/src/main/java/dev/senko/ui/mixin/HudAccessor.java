package dev.senko.ui.mixin;

import com.mojang.datafixers.util.Pair;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Hud.class)
public interface HudAccessor {
	@Accessor("contextualInfoBar")
	Pair<?, ?> senkoui$getContextualInfoBar();

	@Accessor("toolHighlightTimer")
	int senkoui$getToolHighlightTimer();

	@Accessor("lastToolHighlight")
	ItemStack senkoui$getLastToolHighlight();
}
