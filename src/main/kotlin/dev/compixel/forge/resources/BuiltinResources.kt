package dev.compixel.forge.resources

import dev.compixel.ui.ore.internal.CompixelFont
import java.nio.file.Files
import java.nio.file.Path
import java.util.LinkedHashSet
import java.util.Optional
import net.minecraft.SharedConstants
import net.minecraft.network.chat.Component
import net.minecraft.server.packs.PackLocationInfo
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.PackSelectionConfig
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.PathPackResources
import net.minecraft.server.packs.repository.Pack
import net.minecraft.server.packs.repository.PackRepository
import net.minecraft.server.packs.repository.PackSource
import net.minecraft.server.packs.repository.RepositorySource

/** 通过客户端内置隐藏资源包提供解包后的 Compixel 默认字体。 */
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
        fun open(location: PackLocationInfo): PackResources = PathPackResources(location, directory)
        val supplier =
            object : Pack.ResourcesSupplier {
                override fun openPrimary(location: PackLocationInfo): PackResources = open(location)

                override fun openFull(location: PackLocationInfo, metadata: Pack.Metadata): PackResources =
                    open(location)
            }
        val location =
            PackLocationInfo(
                "compixel:defaults",
                Component.literal("CompixelUI defaults"),
                PackSource.BUILT_IN,
                Optional.empty(),
            )
        val pack =
            checkNotNull(
                Pack.readMetaAndCreate(
                    location,
                    supplier,
                    PackType.CLIENT_RESOURCES,
                    PackSelectionConfig(true, Pack.Position.BOTTOM, true),
                )
            )
        val updated = LinkedHashSet<RepositorySource>(repository.sources)
        updated.add(RepositorySource { output -> output.accept(pack) })
        repository.sources = updated
    }
}
