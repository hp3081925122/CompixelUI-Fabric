package dev.compixel.forge.resources

import dev.compixel.ui.ore.internal.CompixelFont
import java.nio.file.Files
import java.nio.file.Path
import net.minecraft.SharedConstants
import net.minecraft.network.chat.Component
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.PathPackResources
import net.minecraft.server.packs.repository.Pack
import net.minecraft.server.packs.repository.PackRepository
import net.minecraft.server.packs.repository.PackSource
import net.minecraft.server.packs.repository.RepositorySource

/** 通过原版资源包仓库提供解压后的内置 Compixel 字体资源。 */
internal object BuiltinResources {
    @JvmStatic
    fun registerInto(gameDirectory: Path, repository: PackRepository) {
        val directory = gameDirectory.resolve(".cache/compixel/resources")
        CompixelFont.unpackTo(directory)
        val format = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES)
        Files.writeString(
            directory.resolve("pack.mcmeta"),
            """{"pack":{"description":"CompixelUI default resources","pack_format":$format}}""",
        )
        val supplier = Pack.ResourcesSupplier { id -> PathPackResources(id, directory, true) }
        val info = checkNotNull(Pack.readPackInfo("compixel:defaults", supplier))
        val pack =
            Pack.create(
                "compixel:defaults",
                Component.literal("CompixelUI defaults"),
                true,
                supplier,
                info,
                PackType.CLIENT_RESOURCES,
                Pack.Position.BOTTOM,
                true,
                PackSource.BUILT_IN,
            )
        val updated = LinkedHashSet<RepositorySource>(repository.sources)
        updated.add(RepositorySource { output -> output.accept(pack) })
        repository.sources = updated
    }
}
