package com.senko.uimarket.skin;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Where Senko UI's Xaero minimap frame is, in GUI units, read from Senko UI (dev.senko.ui.MinimapFrame.box(), design
 * px = GUI units x 3). Null when Senko UI or Xaero's Minimap isn't installed, or the map isn't on screen.
 */
final class MinimapDock {
    private MinimapDock() {}

    private static Method box;
    private static boolean tried;

    static float[] frame() {
        if (!tried) {
            tried = true;
            try {
                if (FabricLoader.getInstance().isModLoaded("senkoui") && FabricLoader.getInstance().isModLoaded("xaerominimap")) {
                    box = Class.forName("dev.senko.ui.MinimapFrame").getDeclaredMethod("box");
                    box.setAccessible(true);
                }
            } catch (Throwable t) {
                box = null;
            }
        }
        if (box == null) return null;
        try {
            float[] b = (float[]) box.invoke(null);
            if (b == null || b[0] < 0 || b[2] <= b[0]) return null;   // -500 = frame not seen this second
            return new float[] {b[0] / 3f, b[1] / 3f, b[2] / 3f, b[3] / 3f};
        } catch (Throwable t) {
            return null;
        }
    }
}
