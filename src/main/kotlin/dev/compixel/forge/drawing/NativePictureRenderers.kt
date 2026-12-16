package dev.compixel.forge.drawing

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.render.pip.GuiBannerResultRenderer
import net.minecraft.client.gui.render.pip.GuiBookModelRenderer
import net.minecraft.client.gui.render.pip.GuiEntityRenderer
import net.minecraft.client.gui.render.pip.GuiProfilerChartRenderer
import net.minecraft.client.gui.render.pip.GuiSignRenderer
import net.minecraft.client.gui.render.pip.GuiSkinRenderer
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer

/**
 * 为独立的离屏 GuiRenderer 构建全新的原版 PiP 渲染器实例，避免与主界面共享可变状态；
 * 第三方模组通过 Fabric PictureInPictureRendererRegistry 注册的 PiP 渲染器会由 Fabric API
 * 在 GuiRenderer 构造期间自动追加。
 */
internal object NativePictureRenderers {
    fun factories(): List<PictureInPictureRenderer<*>> {
        val minecraft = Minecraft.getInstance()
        val bufferSource = minecraft.renderBuffers().bufferSource()
        val sprites = minecraft.atlasManager
        return listOf(
            GuiEntityRenderer(bufferSource, minecraft.entityRenderDispatcher),
            GuiSkinRenderer(bufferSource),
            GuiBookModelRenderer(bufferSource),
            GuiBannerResultRenderer(bufferSource, sprites),
            GuiSignRenderer(bufferSource, sprites),
            GuiProfilerChartRenderer(bufferSource),
        )
    }
}
