package dev.senko.ui.mixin;

import com.mojang.datafixers.util.Pair;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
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

	@Accessor("overlayMessageString") Component senkoui$getOverlayMessage();
	@Accessor("overlayMessageTime") int senkoui$getOverlayMessageTime();
	@Accessor("title") Component senkoui$getTitle();
	@Accessor("subtitle") Component senkoui$getSubtitle();
	@Accessor("titleTime") int senkoui$getTitleTime();
	@Accessor("titleFadeInTime") int senkoui$getTitleFadeIn();
	@Accessor("titleStayTime") int senkoui$getTitleStay();
	@Accessor("titleFadeOutTime") int senkoui$getTitleFadeOut();
	@Accessor("tabList") PlayerTabOverlay senkoui$getTabList();
	@Accessor("bossOverlay") BossHealthOverlay senkoui$getBossOverlay();
}
