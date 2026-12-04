package io.github.marcsanzdev.chestseparators.network;

import io.github.marcsanzdev.chestseparators.data.PortableShulkerLayout;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ShulkerLayoutStatePayload(int menuId, UUID editorKey, boolean legacy, PortableShulkerLayout layout) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ShulkerLayoutStatePayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath("chestseparators", "shulker_layout_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShulkerLayoutStatePayload> CODEC =
            StreamCodec.ofMember(ShulkerLayoutStatePayload::write, ShulkerLayoutStatePayload::new);

    private ShulkerLayoutStatePayload(RegistryFriendlyByteBuf buf) {
        this(buf.readInt(), buf.readUUID(), buf.readBoolean(), ShulkerLayoutWire.read(buf));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeInt(menuId);
        buf.writeUUID(editorKey);
        buf.writeBoolean(legacy);
        ShulkerLayoutWire.write(buf, layout);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
