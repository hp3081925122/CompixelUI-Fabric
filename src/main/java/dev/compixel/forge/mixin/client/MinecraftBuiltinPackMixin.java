package dev.compixel.forge.mixin.client;

import dev.compixel.forge.resources.BuiltinResources;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 在客户端首次重载资源包仓库前注入 CompixelUI 隐藏内置字体资源包。 */
@Mixin(Minecraft.class)
public abstract class MinecraftBuiltinPackMixin {
    @Shadow
    @Final
    public File gameDirectory;

    @Shadow
    @Final
    private PackRepository resourcePackRepository;

    @Inject(
            method = "<init>",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/PackRepository;reload()V"))
    private void compixel$registerBuiltinPack(CallbackInfo ci) {
        BuiltinResources.registerInto(this.gameDirectory.toPath(), this.resourcePackRepository);
    }
}
