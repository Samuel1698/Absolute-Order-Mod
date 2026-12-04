package io.github.marcsanzdev.chestseparators.network;

import io.github.marcsanzdev.chestseparators.data.PortableShulkerLayout;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record LegacyShulkerMigrationPayload(int menuId, UUID editorKey, PortableShulkerLayout layout) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LegacyShulkerMigrationPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath("chestseparators", "legacy_shulker_migration"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LegacyShulkerMigrationPayload> CODEC =
            StreamCodec.ofMember(LegacyShulkerMigrationPayload::write, LegacyShulkerMigrationPayload::new);

    private LegacyShulkerMigrationPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readInt(), buf.readUUID(), ShulkerLayoutWire.read(buf));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeInt(menuId);
        buf.writeUUID(editorKey);

        ShulkerLayoutWire.write(buf, layout);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
