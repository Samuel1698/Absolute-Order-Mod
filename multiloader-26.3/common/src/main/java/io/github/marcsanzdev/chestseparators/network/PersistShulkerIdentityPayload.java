package io.github.marcsanzdev.chestseparators.network;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Menu-scoped editor identity; the server alone chooses the UUID. */
public record PersistShulkerIdentityPayload(int menuId, UUID editorKey) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PersistShulkerIdentityPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath("chestseparators", "persist_shulker_identity"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PersistShulkerIdentityPayload> CODEC =
            StreamCodec.ofMember(PersistShulkerIdentityPayload::write, PersistShulkerIdentityPayload::new);

    private PersistShulkerIdentityPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readInt(), buf.readUUID());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeInt(menuId);
        buf.writeUUID(editorKey);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
