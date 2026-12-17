package com.senko.uimarket;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** FreeType faces (by native address) that get light hinting: the Market's pixel-exact fonts. See TrueTypeLightHintMixin. */
public final class LightFaces {
    private LightFaces() {}
    public static final int FT_LOAD_TARGET_LIGHT = 0x10000;
    private static final Set<Long> FACES = ConcurrentHashMap.newKeySet();
    public static void add(long face) { FACES.add(face); }
    public static void remove(long face) { FACES.remove(face); }
    public static boolean has(long face) { return FACES.contains(face); }
}
