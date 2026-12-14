package com.senko.uimarket.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the search skin read what is typed in the anvil's text field. */
@Mixin(AnvilScreen.class)
public interface AnvilScreenAccessor {
    @Accessor("name") EditBox senko$name();
}
