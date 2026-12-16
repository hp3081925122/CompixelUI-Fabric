package dev.compixel.forge.mixin.client;

import dev.compixel.forge.render.FrameRetirement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 在每帧 GameRenderer.render 结束后通过 GPU 栅栏安全释放已退役的离屏资源。 */
@Mixin(GameRenderer.class)
public abstract class GameRendererFrameMixin {
    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("RETURN"))
    private void compixel$afterFrameRender(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        FrameRetirement.INSTANCE.finish();
    }
}
