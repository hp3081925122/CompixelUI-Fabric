package dev.compixel.forge.render

import com.mojang.blaze3d.systems.RenderSystem

/** 延迟释放当前帧仍在 GPU 队列中被引用的纹理与缓冲资源。 */
internal object FrameRetirement {
    private val pending = ArrayDeque<() -> Unit>()
    private var stopping = false

    fun afterFrame(release: () -> Unit) {
        RenderSystem.assertOnRenderThread()
        if (stopping) {
            release()
            return
        }
        pending.addLast(release)
    }

    /** 由 GameRendererFrameMixin 在每帧渲染末尾调用。 */
    fun finish() {
        RenderSystem.assertOnRenderThread()
        if (pending.isEmpty()) return
        val batch = pending.toList()
        pending.clear()
        RenderSystem.queueFencedTask(Runnable { batch.forEach { it() } })
    }

    /** 客户端退出时同步等待 GPU 栅栏并彻底回收所有资源。 */
    fun shutdown() {
        RenderSystem.assertOnRenderThread()
        dev.compixel.forge.ClientWarmup.abandon()
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        encoder.createFence().use { fence ->
            org.lwjgl.opengl.GL11.glFlush()
            check(fence.awaitCompletion(5_000_000_000L)) { "GPU did not finish before UI shutdown" }
        }
        RenderSystem.executePendingTasks()
        while (pending.isNotEmpty()) pending.removeFirst().invoke()
        stopping = true
        SkiaContexts.closeUnused()
    }

    fun rendererClosed() {
        if (stopping) SkiaContexts.closeUnused()
    }
}
