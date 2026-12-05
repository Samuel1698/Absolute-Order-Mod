package io.github.marcsanzdev.chestseparators.network;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Menu-scoped editor identity; the server alone chooses the UUID. */
public record ShulkerEditorIdentityPayload(int menuId, UUID editorKey) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ShulkerEditorIdentityPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath("chestseparators", "shulker_editor_identity"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShulkerEditorIdentityPayload> CODEC =
            StreamCodec.ofMember(ShulkerEditorIdentityPayload::write, ShulkerEditorIdentityPayload::new);

    private ShulkerEditorIdentityPayload(RegistryFriendlyByteBuf buf) {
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
