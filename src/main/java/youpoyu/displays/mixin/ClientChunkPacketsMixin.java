package youpoyu.displays.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import youpoyu.displays.client.DisplayRendering;

@Mixin(ClientPacketListener.class)
public abstract class ClientChunkPacketsMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleLevelChunkWithLight", at = @At("RETURN"))
    private void youpoyu$bakeChunk(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        var chunk = level.getChunkSource().getChunkNow(packet.getX(), packet.getZ());
        if (chunk != null) chunk.getBlockEntities().values().forEach(DisplayRendering::queueRefresh);
    }

    @Inject(method = "handleBlockEntityData", at = @At("RETURN"))
    private void youpoyu$bakeUpdate(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        var entity = level.getBlockEntity(packet.getPos());
        if (entity != null && entity.getType() == packet.getType()) {
            DisplayRendering.queuePacketRefresh(entity, packet.getTag().isEmpty());
        }
    }
}
