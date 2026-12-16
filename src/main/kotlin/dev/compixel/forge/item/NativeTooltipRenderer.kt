@file:Suppress("DEPRECATION")

package dev.compixel.forge.item

import com.mojang.blaze3d.systems.RenderSystem
import dev.compixel.bridge.NativeImageRefresh
import dev.compixel.forge.render.ScreenFrameRenderer
import dev.compixel.host.NativeImageSource
import dev.compixel.host.ScreenMetrics
import dev.compixel.render.GpuPhase
import dev.compixel.render.NativeImageOwner
import kotlin.math.ceil
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil
import net.minecraft.world.item.ItemStack

data class NativeTooltipStatistics(
    val visible: Boolean = false,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val components: Int = 0,
    val richComponents: Int = 0,
    val preparedImages: Long = 0,
    val retiredImages: Long = 0,
    val lastRequestGeneration: Long = 0,
)

/** 使用原版与 Fabric 提示组件回调渲染物品 Tooltip，每秒最多刷新 10 次。 */
internal class NativeTooltipRenderer(
    private val backend: ScreenFrameRenderer,
    private val mailbox: ItemTooltipMailbox,
) : NativeImageSource {
    private data class Layout(val width: Int, val height: Int, val components: Int, val richComponents: Int)

    private data class PreparedTooltip(
        val components: List<ClientTooltipComponent>,
        val font: Font,
        val width: Int,
        val height: Int,
        val scale: Float,
        val layout: Layout,
    )

    private val layoutTarget = NativeGuiRenderTarget(backend)
    private val target = NativeGuiRenderTarget(backend)
    private var request: ItemTooltipRequest? = null
    private var preparedRequest: ItemTooltipRequest? = null
    private var metrics: ScreenMetrics? = null
    private val images = NativeImageOwner { value -> backend.releaseNativeImage(value) }
    private val image
        get() = images.image

    private val refresh = NativeImageRefresh.every(100)
    private var layout: Layout? = null
    private var updated = Long.MIN_VALUE
    private var prepared = 0L
    private var retired = 0L
    private var generation = 0L
    val statistics
        get() =
            NativeTooltipStatistics(
                image != null,
                layout?.width ?: 0,
                layout?.height ?: 0,
                layout?.components ?: 0,
                layout?.richComponents ?: 0,
                prepared,
                retired,
                generation,
            )

    override fun laidOut(frame: Long) {
        request = mailbox.request
        generation = frame
    }

    override fun prepare(now: Long, current: ScreenMetrics): Boolean {
        RenderSystem.assertOnRenderThread()
        val active = request
        if (active == null) {
            if (preparedRequest == null && image == null) return false
            val changed = image != null
            reset()
            return changed
        }
        if (preparedRequest === active && metrics == current && !refresh.isDue(now, updated)) return false
        val minecraft = Minecraft.getInstance()
        val guiWidth = (current.guiWidth - 8).coerceIn(1, 320)
        val guiHeight = (current.guiHeight - 8).coerceAtLeast(1)
        val targetWidth = ceil(guiWidth * current.guiScale).toInt()
        val targetHeight = ceil(guiHeight * current.guiScale).toInt()
        val (_, preparedTooltip) =
            layoutTarget.draw(1, 1, guiWidth.toFloat(), guiHeight.toFloat(), GpuPhase.TOOLTIP) { _ ->
                val stack = active.icon.stack
                val font = minecraft.font
                val components = gatherTooltipComponents(minecraft, font, stack, guiWidth)
                if (components.isEmpty()) return@draw null
                val width = components.maxOf { it.getWidth(font) }
                val height = components.sumOf { it.height } - if (components.size == 1) 2 else 0
                val scale = minOf(1f, guiWidth.toFloat() / (width + 8), guiHeight.toFloat() / (height + 8))
                PreparedTooltip(
                    components,
                    font,
                    width,
                    height,
                    scale,
                    Layout(
                        ceil((width + 8) * scale * current.guiScale).toInt().coerceIn(1, targetWidth),
                        ceil((height + 8) * scale * current.guiScale).toInt().coerceIn(1, targetHeight),
                        components.size,
                        components.count { it !is ClientTextTooltip },
                    ),
                )
            }
        val measured = preparedTooltip?.layout
        val replacement = preparedTooltip?.let { plan ->
            val (source, _) =
                target.draw(
                    plan.layout.width,
                    plan.layout.height,
                    plan.layout.width / current.guiScale,
                    plan.layout.height / current.guiScale,
                    GpuPhase.TOOLTIP,
                ) { graphics ->
                    drawTooltip(graphics, plan)
                }
            backend.copyNativeImage(source, plan.layout.width, plan.layout.height)
        }
        val published = mailbox.publish(active, replacement)
        val changed = image != null || replacement != null
        retireImage()
        if (published) {
            images.replace(replacement)
            layout = measured
        } else if (replacement != null) {
            backend.releaseNativeImage(replacement)
            retired++
        }
        if (replacement != null) prepared++
        preparedRequest = active
        metrics = current
        updated = now
        return changed
    }

    private fun gatherTooltipComponents(
        minecraft: Minecraft,
        font: Font,
        stack: ItemStack,
        maxWidth: Int,
    ): List<ClientTooltipComponent> {
        val lines = Screen.getTooltipFromItem(minecraft, stack)
        val result = ArrayList<ClientTooltipComponent>(lines.size + 1)
        val wrapWidth = maxWidth.coerceAtLeast(16)
        for (line in lines) {
            if (font.width(line) > wrapWidth) {
                for (split in font.split(line, wrapWidth)) {
                    result += ClientTooltipComponent.create(split)
                }
            } else {
                result += ClientTooltipComponent.create(line.visualOrderText)
            }
        }
        stack.tooltipImage.ifPresent { data ->
            val custom = TooltipComponentCallback.EVENT.invoker().getComponent(data)
            val component = custom ?: ClientTooltipComponent.create(data)
            val insertAt = if (result.isEmpty()) 0 else 1
            result.add(insertAt, component)
        }
        return result
    }

    private fun drawTooltip(graphics: GuiGraphics, plan: PreparedTooltip) {
        val components = plan.components
        val font = plan.font
        val width = plan.width
        val height = plan.height
        graphics.pose().pushPose()
        try {
            graphics.pose().scale(plan.scale, plan.scale, 1f)
            graphics.drawManaged {
                TooltipRenderUtil.renderTooltipBackground(graphics, 4, 4, width, height, 400)
            }
            graphics.pose().translate(0f, 0f, 400f)
            var y = 4
            components.forEachIndexed { index, component ->
                component.renderText(font, 4, y, graphics.pose().last().pose(), graphics.bufferSource())
                y += component.height + if (index == 0) 2 else 0
            }
            y = 4
            components.forEachIndexed { index, component ->
                component.renderImage(font, 4, y, graphics)
                y += component.height + if (index == 0) 2 else 0
            }
        } finally {
            graphics.pose().popPose()
        }
    }

    private fun retireImage() {
        if (image != null) retired++
        images.close()
        layout = null
    }

    override fun reset() {
        RenderSystem.assertOnRenderThread()
        mailbox.clearImage()
        retireImage()
        preparedRequest = null
        metrics = null
    }

    override fun close() {
        reset()
        request = null
        layoutTarget.close()
        target.close()
    }
}
