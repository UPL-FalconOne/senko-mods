package dev.senko.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;

/** Swaps the hotbar with the chosen inventory row using normal "number key swap" clicks (works on vanilla servers). */
public final class Swap {
	public static void swap(Minecraft mc) {
		Player p = mc.player;
		if (p == null || mc.gameMode == null || p.isSpectator()) return;
		if (p.containerMenu != p.inventoryMenu) return; // another container (chest etc.) is open
		HotbarAnim.onSwap();
		int base = 9 * Config.get().swapRow;      // inventory menu slots 9..35 = main inventory rows
		int id = p.inventoryMenu.containerId;
		for (int i = 0; i < 9; i++) mc.gameMode.handleContainerInput(id, base + i, i, ContainerInput.SWAP, p);
		Config.get().setBLive = !Config.get().setBLive;
		Config.save();
		Fx.sound("confirm");                      // A/B swap: confirm chirp, scan + ring on the button
		Fx.scan("hotbar");
		Fx.ring("hotbar", HudRenderer.BTN_X + HudRenderer.BTN_W / 2f, Config.get().setBLive ? Draw.MG : Draw.CY);
	}

	private Swap() {}
}
