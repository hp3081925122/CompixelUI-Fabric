package dev.compixel.forge.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.compixel.forge.item.NativeGuiTargetScope;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 将离屏 GuiRenderer 的主渲染目标重定向至 Compixel 离屏帧缓冲。 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @ModifyExpressionValue(
            method = "draw",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/Minecraft;getMainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    private RenderTarget compixel$offscreenTarget(RenderTarget original) {
        return NativeGuiTargetScope.targetFor((GuiRenderer) (Object) this, original);
    }
}
