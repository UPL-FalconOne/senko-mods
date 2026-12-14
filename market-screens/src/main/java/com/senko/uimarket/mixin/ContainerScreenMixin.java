package com.senko.uimarket.mixin;

import com.senko.uimarket.skin.Skin;
import com.senko.uimarket.skin.SkinManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The only place that touches vanilla screen code. Every method here returns at once
 * unless the open menu is one of Economy Craft's that has a skin.
 *
 * VERSION NOTE (unverified against 26.3): written for the 1.21.9+ input API
 * (MouseButtonEvent / KeyEvent). If 26.3 renamed any of these, this file is where to fix it.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin<T extends AbstractContainerMenu> extends Screen {
    protected ContainerScreenMixin(Component title) { super(title); }

    @Shadow @Final protected T menu;
    @Shadow protected Slot hoveredSlot;
    @Shadow protected abstract void slotClicked(Slot slot, int slotId, int button, ContainerInput input);

    private AbstractContainerScreen<?> senko$self() { return (AbstractContainerScreen<?>) (Object) this; }

    /** Draw the skin instead of the chest. Vanilla slots, items and tooltips are never drawn. */
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void senko$render(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Skin skin = SkinManager.active(senko$self());
        if (skin == null) return;
        this.hoveredSlot = null;          // vanilla hotkeys (1-9, F, Q) then do nothing on hidden slots
        skin.layout(this.width, this.height);
        skin.render(g, mouseX, mouseY);
        ci.cancel();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void senko$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        Skin skin = SkinManager.active(senko$self());
        if (skin == null) return;
        // 26.3 numbers mouse buttons from 1 (left=1, middle=2, right=3). The server still expects
        // the container protocol's 0 = left, 1 = right, the same mapping vanilla uses.
        int b = switch (event.button()) { case 1 -> 0; case 3 -> 1; default -> -1; };
        senko$send(skin.click(event.x(), event.y(), b, event.hasShiftDown()));
        cir.setReturnValue(true);
    }

    /** Swallow release and drag so vanilla's drag-split and double-click pickup can't fire on hidden slots. */
    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true, require = 0)
    private void senko$release(CallbackInfoReturnable<Boolean> cir) {
        if (SkinManager.active(senko$self()) != null) cir.setReturnValue(true);
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true, require = 0)
    private void senko$drag(CallbackInfoReturnable<Boolean> cir) {
        if (SkinManager.active(senko$self()) != null) cir.setReturnValue(true);
    }

    /** Drop key (Q, Ctrl+Q) over a row sends the same THROW click vanilla would, which Economy Craft uses for "Preview contents". */
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void senko$key(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        Skin skin = SkinManager.active(senko$self());
        if (skin == null || this.minecraft == null) return;
        if (this.minecraft.options.keyDrop.matches(event)) {
            int slot = skin.hoveredSlot();
            if (slot >= 0) senko$send(new Skin.Click(slot, event.hasControlDown() ? 1 : 0, Skin.Input.THROW));
            cir.setReturnValue(true);
        }
        // Everything else (Esc, inventory key) goes to vanilla, which closes the menu as normal.
    }

    private void senko$send(Skin.Click c) {
        if (c == null || c.slot() < 0 || c.slot() >= this.menu.slots.size()) return;
        ContainerInput input = switch (c.input()) {
            case PICKUP -> ContainerInput.PICKUP;
            case QUICK_MOVE -> ContainerInput.QUICK_MOVE;
            case THROW -> ContainerInput.THROW;
        };
        com.senko.uimarket.skin.SkinManager.noteClick(this.menu.getSlot(c.slot()).getItem());
        // Same call vanilla makes when you click a slot: the server (Economy Craft) does the rest.
        this.slotClicked(this.menu.getSlot(c.slot()), c.slot(), c.button(), input);
    }
}
