package dev.compixel.forge.sync;

import dev.compixel.sync.state.SyncCodec;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.util.Objects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** 将带注册表上下文的原版 StreamCodec 桥接为可移植的同步编码器。 */
public final class MinecraftSyncCodecs {
    public static <T> SyncCodec<T> registry(String id, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        Objects.requireNonNull(codec);
        return SyncCodec.of(
                "registry:" + id,
                (out, value) -> {
                    var registries = SyncRegistries.current();
                    var bytes = Unpooled.buffer(256);
                    try {
                        var buffer = new RegistryFriendlyByteBuf(bytes, registries);
                        codec.encode(buffer, value);
                        out.writeInt(bytes.readableBytes());
                        byte[] scratch = new byte[Math.min(4096, Math.max(1, bytes.readableBytes()))];
                        while (bytes.isReadable()) {
                            int count = Math.min(scratch.length, bytes.readableBytes());
                            bytes.readBytes(scratch, 0, count);
                            out.write(scratch, 0, count);
                        }
                    } catch (IndexOutOfBoundsException | io.netty.handler.codec.EncoderException invalid) {
                        throw new IOException("Native value cannot be encoded", invalid);
                    } finally {
                        bytes.release();
                    }
                },
                in -> {
                    var registries = SyncRegistries.current();
                    int size = in.readInt();
                    if (size < 0) {
                        throw new IOException("Invalid native value size");
                    }
                    var bytes = Unpooled.buffer(Math.min(4096, size), Math.max(1, size));
                    try {
                        byte[] scratch = new byte[Math.min(4096, size)];
                        for (int remaining = size; remaining > 0; ) {
                            int count = Math.min(scratch.length, remaining);
                            in.readFully(scratch, 0, count);
                            bytes.writeBytes(scratch, 0, count);
                            remaining -= count;
                        }
                        T decoded = codec.decode(new RegistryFriendlyByteBuf(bytes, registries));
                        if (bytes.isReadable()) {
                            throw new IOException("Trailing native value data");
                        }
                        return decoded;
                    } catch (IndexOutOfBoundsException invalid) {
                        throw new IOException("Truncated native value", invalid);
                    } finally {
                        bytes.release();
                    }
                });
    }

    private MinecraftSyncCodecs() {}
}
