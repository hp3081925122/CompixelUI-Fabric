package dev.compixel.forge

import androidx.compose.runtime.Composable
import dev.compixel.forge.drawing.NativeDrawingOptions
import dev.compixel.forge.item.NativeItemOptions
import dev.compixel.forge.item.NativeItemStatistics
import dev.compixel.forge.render.configuredRenderBackend
import dev.compixel.host.UiSession
import dev.compixel.host.UiStateBinding
import dev.compixel.host.gameState
import dev.compixel.render.*
import dev.compixel.ui.UiDesign
import dev.compixel.ui.ore.theme.OreDesign
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics

/** 使用 Compose 绘制的 HUD 叠加层，可通过 Fabric HudRenderCallback 注册。 */
abstract class ComposeHudLayer(
    val renderBackend: RenderBackend = configuredRenderBackend(),
    private val nativeItemOptions: NativeItemOptions = NativeItemOptions(),
    private val nativeDrawingOptions: NativeDrawingOptions = NativeDrawingOptions(),
    private val minimumUiDensity: Float = 1f,
    private val design: UiDesign = OreDesign(),
) : HudRenderCallback {
    private var layer: ComposeLayer? = null
    internal val session: UiSession?
        get() = layer?.session

    val nativeDrawingStatistics
        get() = layer?.nativeDrawingStatistics ?: NativeImageStatistics()

    val nativeItemStatistics: NativeItemStatistics
        get() = layer?.nativeItemStatistics ?: NativeItemStatistics()

    val rendererStatistics: RendererStatistics
        get() = layer?.rendererStatistics ?: RendererStatistics(renderBackend, 0, 0, 0)

    val frameProfiler: UiFrameProfiler?
        get() = layer?.frameProfiler

    internal val contentState = UiStateBinding()

    init {
        require(minimumUiDensity.isFinite() && minimumUiDensity >= 0f)
    }

    @Composable protected abstract fun Content()

    protected open fun guiUnitsPerDp(framebufferWidth: Int, framebufferHeight: Int, guiScale: Int): Float = 1f

    final override fun onHudRender(guiGraphics: GuiGraphics, tickDelta: Float) {
        if (Minecraft.getInstance().options.hideGui) return
        draw(guiGraphics)
    }

    private fun draw(guiGraphics: GuiGraphics) {
        val window = Minecraft.getInstance().window
        val active =
            layer
                ?: ComposeLayer(
                        renderBackend,
                        ::guiUnitsPerDp,
                        nativeItemOptions,
                        minimumUiDensity,
                        design = design,
                        nativeDrawingOptions = nativeDrawingOptions,
                        windowFocused = { false },
                        contentState = contentState,
                        content = { Content() },
                    )
                    .also { layer = it }
        if (active.session == null) {
            active.open(window.guiScaledWidth, window.guiScaledHeight)
            openHudLayers += this
        }
        active.render(guiGraphics, window.guiScaledWidth, window.guiScaledHeight)
    }

    fun close() {
        openHudLayers -= this
        layer?.close()
    }

    internal fun tick() {
        contentState.tick()
    }
}

private val openHudLayers = LinkedHashSet<ComposeHudLayer>()

internal fun tickHudLayers() = openHudLayers.toList().forEach { it.tick() }

internal fun closeHudLayers() = openHudLayers.toList().forEach { it.close() }
