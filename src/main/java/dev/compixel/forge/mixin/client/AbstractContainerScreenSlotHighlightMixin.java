package dev.compixel.forge.mixin.client;

import dev.compixel.forge.ComposeInventoryScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** ComposeInventoryScreen 自行绘制槽位悬停高亮，跳过原版默认白色高亮方块。 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenSlotHighlightMixin {
    @Redirect(
            method = "render",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;III)V"))
    private void compixel$skipVanillaSlotHighlight(GuiGraphics graphics, int x, int y, int blitOffset) {
        if ((Object) this instanceof ComposeInventoryScreen<?>) {
            return;
        }
        AbstractContainerScreen.renderSlotHighlight(graphics, x, y, blitOffset);
    }
}
