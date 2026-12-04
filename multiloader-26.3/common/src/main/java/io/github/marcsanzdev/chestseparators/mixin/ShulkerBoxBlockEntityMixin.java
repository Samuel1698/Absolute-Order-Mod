package io.github.marcsanzdev.chestseparators.mixin;

import dev.architectury.networking.NetworkManager;
import io.github.marcsanzdev.chestseparators.access.IShulkerUUIDProvider;
import io.github.marcsanzdev.chestseparators.network.ShulkerUUIDPayload;
import io.github.marcsanzdev.chestseparators.network.ShulkerEditorIdentityPayload;
import io.github.marcsanzdev.chestseparators.data.ShulkerIdentity;
import io.github.marcsanzdev.chestseparators.data.PortableShulkerLayout;
import io.github.marcsanzdev.chestseparators.data.PortableShulkerLayoutCodec;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps ordinary shulkers identity-free on disk and on dropped items. */
@Mixin(ShulkerBoxBlockEntity.class)
public abstract class ShulkerBoxBlockEntityMixin extends BlockEntity implements IShulkerUUIDProvider {

    @Unique
    private final ShulkerIdentity chestSeparatorsIdentity = new ShulkerIdentity();

    @Unique
    private PortableShulkerLayout chestSeparatorsLayout = PortableShulkerLayout.EMPTY;

    @Override
    public PortableShulkerLayout getShulkerLayout() {
        return this.chestSeparatorsLayout;
    }

    @Override
    public void setShulkerLayout(PortableShulkerLayout layout) {
        this.chestSeparatorsLayout = java.util.Objects.requireNonNull(layout);
        this.setChanged();
    }

    public ShulkerBoxBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public UUID getShulkerUUID() {
        return this.chestSeparatorsIdentity.persistent();
    }

    @Override
    public UUID getShulkerEditorKey() {
        return this.chestSeparatorsIdentity.editorKey();
    }

    @Override
    public void persistShulkerEditorKey(UUID expected) {
        if (this.chestSeparatorsIdentity.promote(expected)) this.setChanged();
    }

    @Override
    public void setShulkerUUID(UUID uuid) {
        this.chestSeparatorsIdentity.restore(uuid);
        this.setChanged();
    }

    /** Legacy clients cannot promote a temporary key, so retain their original on-open behavior. */
    @Inject(method = "startOpen", at = @At("HEAD"))
    private void chestseparators$onShulkerOpened(ContainerUser user, CallbackInfo ci) {
        if (this.getLevel() != null
                && !this.getLevel().isClientSide()
                && user instanceof ServerPlayer serverPlayer
                && !NetworkManager.canPlayerReceive(serverPlayer, ShulkerEditorIdentityPayload.TYPE)
                && NetworkManager.canPlayerReceive(serverPlayer, ShulkerUUIDPayload.TYPE)) {
            UUID key = this.getShulkerEditorKey();
            this.persistShulkerEditorKey(key);
            NetworkManager.sendToPlayer(serverPlayer, new ShulkerUUIDPayload(key));
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    protected void onLoadAdditional(ValueInput view, CallbackInfo ci) {
        this.chestSeparatorsIdentity.restore(null);
        this.chestSeparatorsLayout = view.read("ChestSeparatorsLayout", PortableShulkerLayoutCodec.CODEC)
                .orElse(PortableShulkerLayout.EMPTY);
        view.getString("ChestSeparatorsUUID").ifPresent(uuidString -> {
            if (!uuidString.isEmpty()) {
                try {
                    this.chestSeparatorsIdentity.restore(UUID.fromString(uuidString));
                } catch (IllegalArgumentException ignored) {
                }
            }
        });
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    protected void onSaveAdditional(ValueOutput view, CallbackInfo ci) {
        UUID uuid = this.getShulkerUUID();
        if (uuid != null) view.putString("ChestSeparatorsUUID", uuid.toString());
        if (!this.chestSeparatorsLayout.isEmpty()) {
            view.store("ChestSeparatorsLayout", PortableShulkerLayoutCodec.CODEC, this.chestSeparatorsLayout);
        }
    }
}
