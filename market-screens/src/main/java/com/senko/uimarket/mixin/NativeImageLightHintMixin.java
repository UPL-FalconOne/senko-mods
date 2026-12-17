package com.senko.uimarket.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.senko.uimarket.LightFaces;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The pixel half of TrueTypeLightHintMixin: renders the glyph with the same light hinting its size was measured with. */
@Mixin(NativeImage.class)
public abstract class NativeImageLightHintMixin {
    @ModifyArg(method = "copyFromFont", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"), index = 2)
    private int senko$flags(FT_Face face, int index, int flags) {
        return LightFaces.has(face.address()) ? flags | LightFaces.FT_LOAD_TARGET_LIGHT : flags;
    }
}
