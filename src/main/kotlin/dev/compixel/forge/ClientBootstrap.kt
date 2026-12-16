package dev.compixel.forge

import dev.compixel.forge.constants.CompixelGuiLayers
import dev.compixel.forge.drawing.NativeDrawingClock
import dev.compixel.forge.render.FrameRetirement
import dev.compixel.forge.render.RendererResources
import dev.compixel.forge.resources.MinecraftResources
import dev.compixel.forge.slots.ComposeInventoryInputEvents
import dev.compixel.forge.sync.ClientMenuSync
import dev.compixel.forge.theme.ColorSchemes
import dev.compixel.forge.theme.SchemeReloadListener
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.resource.v1.ResourceLoader
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.ResourceManagerReloadListener

/** Fabric 26.1.2 客户端事件、重载器与 HUD 图层注册入口。 */
internal object ClientBootstrap {
    fun register() {
        ColorSchemes.store.reload()
        NativeDrawingClock.register()
        ComposeInventoryInputEvents.register()

        ClientTickEvents.END_CLIENT_TICK.register(ClientMenuSync::tick)
        ClientTickEvents.END_CLIENT_TICK.register { tick() }
        ClientLifecycleEvents.CLIENT_STOPPING.register { FrameRetirement.shutdown() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> leaveWorld() }

        // 在任意 Screen 渲染后推进一次渐进式预热
        ScreenEvents.AFTER_INIT.register { _, screen, _, _ ->
            ScreenEvents.afterExtract(screen).register { _, graphics, _, _, _ ->
                ClientWarmup.frame(graphics)
            }
        }

        // 注册配色方案与渲染器资源重载监听器
        val loader = ResourceLoader.get(PackType.CLIENT_RESOURCES)
        loader.registerReloadListener(
            Identifier.fromNamespaceAndPath("compixel", "schemes"),
            SchemeReloadListener,
        )
        loader.registerReloadListener(
            Identifier.fromNamespaceAndPath("compixel", "renderer_resources"),
            ResourceManagerReloadListener {
                MinecraftResources.resources.reload()
                RendererResources.reloaded()
            },
        )

        // 在全部原版 HUD 图层之上注册界面的离场过渡层
        HudElementRegistry.addLast(CompixelGuiLayers.SCREEN_EXITS, ScreenExits)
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
