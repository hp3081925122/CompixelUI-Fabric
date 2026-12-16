package dev.compixel.forge

import dev.compixel.forge.render.RendererResources
import dev.compixel.forge.resources.MinecraftResources
import dev.compixel.forge.sync.ClientMenuSync
import dev.compixel.forge.theme.ColorSchemes
import dev.compixel.forge.theme.SchemeReloadListener
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener
import net.fabricmc.fabric.api.resource.ResourceManagerHelper
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.util.profiling.ProfilerFiller

/** Fabric 客户端引导：加载配色配置、注册客户端 tick、退出世界清理、屏幕预热、退出动画层与资源重载监听。 */
internal object ClientBootstrap {
    fun register() {
        // 加载玩家保存在 config/compixel-colors.json 的配色覆盖
        ColorSchemes.store.reload()

        ClientTickEvents.END_CLIENT_TICK.register(ClientMenuSync::tick)
        ClientTickEvents.END_CLIENT_TICK.register { tick() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> leaveWorld() }

        // 屏幕绘制后步进预热流程
        ScreenEvents.AFTER_INIT.register { _, screen, _, _ ->
            ScreenEvents.afterRender(screen).register { _, guiGraphics, _, _, _ ->
                ClientWarmup.frame(guiGraphics)
            }
        }

        // 在 HUD 顶层绘制关闭中屏幕的离场动画与世界内预热
        HudRenderCallback.EVENT.register { graphics, deltaTracker ->
            ScreenExits.render(graphics, deltaTracker)
        }

        // 注册客户端资源重载监听器（配色方案 + 纹理/字体与渲染资源缓存）
        val helper = ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
        helper.registerReloadListener(
            object : IdentifiableResourceReloadListener {
                override fun getFabricId(): ResourceLocation =
                    ResourceLocation.fromNamespaceAndPath("compixel", "schemes")

                override fun reload(
                    barrier: PreparableReloadListener.PreparationBarrier,
                    manager: ResourceManager,
                    prepareProfiler: ProfilerFiller,
                    applyProfiler: ProfilerFiller,
                    prepareExecutor: Executor,
                    applyExecutor: Executor,
                ): CompletableFuture<Void> =
                    SchemeReloadListener.reload(
                        barrier,
                        manager,
                        prepareProfiler,
                        applyProfiler,
                        prepareExecutor,
                        applyExecutor,
                    )
            }
        )
        helper.registerReloadListener(
            object : SimpleSynchronousResourceReloadListener {
                override fun getFabricId(): ResourceLocation =
                    ResourceLocation.fromNamespaceAndPath("compixel", "resources")

                override fun onResourceManagerReload(resourceManager: ResourceManager) {
                    MinecraftResources.resources.reload()
                    RendererResources.reloaded()
                }
            }
        )
    }

    private fun tick() {
        tickHudLayers()
        CoveredScreens.tick()
        ScreenExits.tick()
        dev.compixel.forge.render.SkiaContexts.collect()
    }

    private fun leaveWorld() {
        closeHudLayers()
        CoveredScreens.closeAll()
        ScreenExits.closeAll()
    }
}
