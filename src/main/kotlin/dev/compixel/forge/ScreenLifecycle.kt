package dev.compixel.forge

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen

/** 管理被上层界面临时覆盖但菜单仍保持开启的 Compose 界面会话。 */
internal object CoveredScreens {
    private class Covered(val screen: Screen, val menuOpen: () -> Boolean, val close: () -> Unit)

    private val covered = ArrayList<Covered>()

    fun add(screen: Screen, menuOpen: () -> Boolean, close: () -> Unit) {
        remove(screen)
        covered += Covered(screen, menuOpen, close)
    }

    fun remove(screen: Screen) {
        covered.removeAll { it.screen === screen }
    }

    fun tick() {
        if (covered.isEmpty()) return
        val shown = Minecraft.getInstance().screen
        for (entry in covered.toList()) if (shown !== entry.screen && (shown == null || !entry.menuOpen())) {
            covered -= entry
            entry.close()
        }
    }

    fun closeAll() {
        val all = covered.toList()
        covered.clear()
        all.forEach { it.close() }
    }
}

/** 绘制已关闭界面在离场过渡期间的动画，位于 HUD 之上、打开的界面之下。 */
internal object ScreenExits : HudElement {
    private class Exit(val layer: ComposeLayer, val closed: () -> Unit) {
        var drawnAt = System.nanoTime()
        var finishing = false
    }

    private val exits = ArrayList<Exit>()

    val playing
        get() = exits.isNotEmpty()

    val size: Int
        get() = exits.size

    fun close(layer: ComposeLayer, closed: () -> Unit = {}) {
        if (exits.any { it.layer === layer }) return
        val minecraft = Minecraft.getInstance()
        val playing =
            try {
                if (minecraft.isRunning && minecraft.level != null) layer.exit()
                else {
                    layer.close()
                    false
                }
            } catch (error: Throwable) {
                closed()
                throw error
            }
        if (playing) exits += Exit(layer, closed) else closed()
    }

    fun reclaim(layer: ComposeLayer) {
        exits.firstOrNull { it.layer === layer }?.let(::finish)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
        if (Minecraft.getInstance().screen == null) ClientWarmup.frame(graphics)
        if (exits.isEmpty()) return
        val window = Minecraft.getInstance().window
        for (exit in exits.toList()) {
            if (exit.finishing) continue
            exit.layer.render(graphics, window.guiScaledWidth, window.guiScaledHeight)
            exit.drawnAt = System.nanoTime()
            if (exit.layer.exitFinished) {
                exit.finishing = true
                Minecraft.getInstance().schedule { finish(exit) }
            }
        }
    }

    fun tick() {
        if (exits.isEmpty()) return
        val now = System.nanoTime()
        exits.filter { now - it.drawnAt > UNDRAWN_NANOS }.forEach(::finish)
    }

    fun closeAll() = exits.toList().forEach(::finish)

    private fun finish(exit: Exit) {
        if (!exits.remove(exit)) return
        try {
            exit.layer.close()
        } finally {
            exit.closed()
        }
    }

    private const val UNDRAWN_NANOS = 250_000_000L
}
