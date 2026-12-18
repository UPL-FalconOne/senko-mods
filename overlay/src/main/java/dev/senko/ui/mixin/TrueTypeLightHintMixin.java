package dev.senko.ui.mixin;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import dev.senko.ui.LightFaces;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

/**
 * Light hinting for the HUD's pixel-exact fonts only (copied from Market, Dec 18; both mods may load it, the flag is just OR-ed twice).
 *
 * Minecraft loads TTF glyphs with full hinting, which snaps stems sideways to the pixel grid. Browsers (and the
 * mockup) use light hinting, which keeps the face's own stroke shapes. A font opts in by listing the private-use
 * marker U+E5E0 in its "skip" field (font/px/*.json). The glyph is loaded twice (metrics here, pixels in
 * NativeImage.copyFromFont): both loads must use the same flags, see NativeImageLightHintMixin.
 */
@Mixin(TrueTypeGlyphProvider.class)
public abstract class TrueTypeLightHintMixin {
    @org.spongepowered.asm.mixin.Shadow private FT_Face face;

    /** Faces are freed on resource reload and their addresses can be reused by other fonts. */
    @Inject(method = "close", at = @At("HEAD"))
    private void senkoui$close(CallbackInfo ci) {
        if (face != null) LightFaces.remove(face.address());
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void senkoui$init(ByteBuffer fontMemory, FT_Face face, float size, float oversample, float shiftX, float shiftY, String skip, CallbackInfo ci) {
        if (skip != null && skip.contains("\uE5E0")) LightFaces.add(face.address());
    }

    @ModifyArg(method = "loadGlyph", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"), index = 2)
    private int senkoui$flags(FT_Face face, int index, int flags) {
        return LightFaces.has(face.address()) ? flags | LightFaces.FT_LOAD_TARGET_LIGHT : flags;
    }
}
