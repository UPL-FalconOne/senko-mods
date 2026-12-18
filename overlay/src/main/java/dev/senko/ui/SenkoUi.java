package dev.senko.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Pair;
import dev.senko.ui.mixin.HudAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SenkoUi implements ClientModInitializer {
	public static final String MOD_ID = "senkoui";
	public static final Logger LOG = LoggerFactory.getLogger("Senko UI");
	/** Unified Senkō UI title bar: ZAIBATSU-OS // HUD.SYS-<mod version>+<MC version>, read from mod metadata. */
	public static final String SYS = sysTitle();

	private static String sysTitle() {
		net.fabricmc.loader.api.FabricLoader fl = net.fabricmc.loader.api.FabricLoader.getInstance();
		String v = fl.getModContainer("senkoui").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
		if (!v.contains("+")) v += fl.getModContainer("minecraft").map(m -> "+" + m.getMetadata().getVersion().getFriendlyString()).orElse("");
		return "ZAIBATSU-OS // HUD.SYS-" + v;
	}

	public static KeyMapping swapKey, editKey;
	private static boolean chatWas;
	/** Client ticks since start (20 per second): lets per-frame code refresh a cached value at most once per tick. */
	public static long ticks;

	public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID, path); }

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category cat = KeyMapping.Category.register(id("main"));
		// keybind ids stay key.senkohud.* so bindings saved in options.txt before the rename keep working
		swapKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.senkohud.swap", InputConstants.Type.KEYBOARD, 280 /* Caps Lock */, cat));
		editKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.senkohud.edit", InputConstants.Type.KEYBOARD, 296 /* F7 */, cat));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			ticks++;
			while (swapKey.consumeClick()) Swap.swap(mc);
			while (editKey.consumeClick()) if (mc.gui.screen() == null && mc.player != null) mc.gui.setScreen(new EditScreen());
			TargetTracker.tick(mc);
			Durability.tick(mc);
			HotbarAnim.tick(mc);
			Boot.tick(mc);
			boolean chat = mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen;   // chat open / close sounds
			if (chat != chatWas && mc.player != null && !HudRenderer.useVanilla()) { Fx.sound(chat ? "open" : "close"); if (chat) Fx.scan("chat"); }
			chatWas = chat;
		});

		// Hide the vanilla pieces we replace (spectators keep vanilla).
		for (Identifier hide : new Identifier[]{VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.ARMOR_BAR,
				VanillaHudElements.AIR_BAR, VanillaHudElements.MOUNT_HEALTH, VanillaHudElements.HOTBAR, VanillaHudElements.MOB_EFFECTS,
				VanillaHudElements.EXPERIENCE_LEVEL}) {
			HudElementRegistry.replaceElement(hide, old -> (g, d) -> { if (HudRenderer.useVanilla()) old.extractRenderState(g, d); });
		}
		// The contextual bar: hide the XP bar, keep the locator / jump bar but lift it above our strips.
		for (Identifier bar : new Identifier[]{VanillaHudElements.INFO_BAR, VanillaHudElements.INFO_BAR_FOREGROUND}) {
			HudElementRegistry.replaceElement(bar, old -> (g, d) -> {
				if (HudRenderer.useVanilla()) { old.extractRenderState(g, d); return; }
				String state = infoBarState();
				if (state.equals("EXPERIENCE") || state.equals("EMPTY") || state.equals("LOCATOR")) return; // locator: we draw our own
				if (state.equals("JUMPABLE_VEHICLE") && Config.get().styleJumpBar) {
					if (bar.equals(VanillaHudElements.INFO_BAR)) VanillaSkin.jumpBar(g);
					return;
				}
				float[] b = Layout.bounds(Layout.El.HOTBAR, g.guiWidth() * 3f, g.guiHeight() * 3f);
				float shift = Math.max(0, (g.guiHeight() - 29) - (b[1] / 3f - 3));
				g.pose().pushMatrix();
				g.pose().translate(0, -shift);
				old.extractRenderState(g, d);
				g.pose().popMatrix();
			});
		}
		// Boss bars: Senkō glass below INFO / LOOK-AT, or (style off) vanilla pushed down below it.
		HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, old -> (g, d) -> {
			if (Config.get().styleBossBars && VanillaSkin.on()) { VanillaSkin.bossBars(g, d); return; }
			float shift = HudRenderer.useVanilla() || Minecraft.getInstance().gui.hud.isHidden() ? 0 : InfoPanel.bossBarShift(g.guiWidth(), g.guiHeight());
			if (shift <= 0) { old.extractRenderState(g, d); return; }
			g.pose().pushMatrix();
			g.pose().translate(0, shift);
			old.extractRenderState(g, d);
			g.pose().popMatrix();
		});
		// The rest of the vanilla HUD in the Market look (each piece has a Config toggle; spectators keep vanilla).
		HudElementRegistry.replaceElement(VanillaHudElements.OVERLAY_MESSAGE, old -> (g, d) -> {
			if (Config.get().styleActionBar && VanillaSkin.on()) VanillaSkin.actionBar(g, d); else old.extractRenderState(g, d);
		});
		HudElementRegistry.replaceElement(VanillaHudElements.TITLE_AND_SUBTITLE, old -> (g, d) -> {
			if (Config.get().styleTitles && VanillaSkin.on()) VanillaSkin.title(g, d); else old.extractRenderState(g, d);
		});
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, old -> (g, d) -> {
			if (Config.get().styleSidebar && VanillaSkin.on()) VanillaSkin.sidebar(g, d); else old.extractRenderState(g, d);
		});
		HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, old -> (g, d) -> {
			if (!(Config.get().styleTabList && VanillaSkin.on() && VanillaSkin.tabList(g, d))) old.extractRenderState(g, d);
		});
		HudElementRegistry.replaceElement(VanillaHudElements.SUBTITLES, old -> (g, d) -> {
			if (Config.get().styleSubtitles && VanillaSkin.on()) VanillaSkin.subtitles(g, d); else old.extractRenderState(g, d);
		});
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, old -> (g, d) -> {
			if (Config.get().styleCrosshair && !VanillaSkin.dynamicCrosshair() && VanillaSkin.on()) VanillaSkin.crosshair(g, d);
			else old.extractRenderState(g, d);
		});
		// The held item name popup is redrawn by ItemName.
		HudElementRegistry.replaceElement(VanillaHudElements.HELD_ITEM_TOOLTIP, old -> (g, d) -> { if (HudRenderer.useVanilla()) old.extractRenderState(g, d); });
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, id("frames"), HudRenderer::render);

		// Clicking the A/B button while the inventory is open also swaps.
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen instanceof InventoryScreen) {
				ScreenMouseEvents.allowMouseClick(screen).register((sc, ev) -> {
					if (ev.button() == InputConstants.MOUSE_BUTTON_LEFT && !HudRenderer.useVanilla()
							&& HudRenderer.abButtonHit(w * 3f, h * 3f, (float) ev.x() * 3f, (float) ev.y() * 3f)) {
						Swap.swap(client);
						return false;
					}
					return true;
				});
			}
		});
	}

	static String infoBarState() {
		try {
			Pair<?, ?> pair = ((HudAccessor) Minecraft.getInstance().gui.hud).senkoui$getContextualInfoBar();
			return pair == null ? "EMPTY" : String.valueOf(pair.getFirst());
		} catch (Throwable t) {
			return "EXPERIENCE";
		}
	}
}
