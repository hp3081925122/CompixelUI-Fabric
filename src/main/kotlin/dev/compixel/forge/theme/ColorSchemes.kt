package dev.compixel.forge.theme

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.mojang.logging.LogUtils
import dev.compixel.host.SchemeStore
import dev.compixel.ui.theme.Schemes
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import net.fabricmc.loader.api.FabricLoader

/** 玩家保存在 config/compixel-colors.json 的配色覆盖与当前生效方案。 */
internal object ColorSchemes {
    private val logger = LogUtils.getLogger()
    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

    val store = SchemeStore(::read, ::write) { logger.warn("{}", it) }

    val current: Schemes
        get() = store.schemes(SchemeReloadListener.catalog)

    private val file: Path
        get() = FabricLoader.getInstance().configDir.resolve("compixel-colors.json")

    @Suppress("UNCHECKED_CAST")
    private fun read(): Map<String, Any?>? =
        file.takeIf(Files::exists)?.let { path ->
            Files.newBufferedReader(path).use { neutral(JsonParser.parseReader(it)) as? Map<String, Any?> }
        }

    private fun write(document: Map<String, Any?>) = writeJson(file, document)

    fun writeJson(path: Path, document: Map<String, Any?>) {
        Files.createDirectories(path.parent)
        val temporary = path.resolveSibling("${path.fileName}.tmp")
        Files.writeString(temporary, gson.toJson(document))
        Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}
