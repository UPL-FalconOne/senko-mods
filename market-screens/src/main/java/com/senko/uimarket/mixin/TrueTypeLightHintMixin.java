package com.senko.uimarket.mixin;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

/**
 * Light hinting for the Market's pixel-exact fonts only (Dec 17).
 *
 * Minecraft loads TTF glyphs with full hinting, which snaps stems sideways to the pixel grid. Browsers on Linux/the
 * mockup use light hinting (vertical snapping only), which keeps the face's own stroke shapes. A font opts in by
 * listing the private-use marker U+E5E0 in its "skip" field (font/px/*.json); every other font in the game is untouched.
 */
@Mixin(TrueTypeGlyphProvider.class)
public abstract class TrueTypeLightHintMixin {
    @Unique private static final String MARKER = "\uE5E0";
    @Unique private static final int FT_LOAD_TARGET_LIGHT = 0x10000;
    @Unique private boolean senko$light;

    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void senko$init(ByteBuffer fontMemory, FT_Face face, float size, float oversample, float shiftX, float shiftY, String skip, CallbackInfo ci) {
        senko$light = skip != null && skip.contains(MARKER);
    }

    @ModifyArg(method = "loadGlyph", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"), index = 2, require = 0)
    private int senko$flags(int flags) {
        return senko$light ? flags | FT_LOAD_TARGET_LIGHT : flags;
    }
}
