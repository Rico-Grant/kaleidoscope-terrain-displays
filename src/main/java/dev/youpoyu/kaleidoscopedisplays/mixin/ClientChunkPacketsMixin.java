package dev.youpoyu.kaleidoscopedisplays.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.youpoyu.kaleidoscopedisplays.client.DisplayRendering;

@Mixin(ClientPacketListener.class)
public abstract class ClientChunkPacketsMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleLevelChunkWithLight", at = @At("RETURN"))
    private void kaleidoscopeTerrain$bakeChunk(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        var chunk = level.getChunkSource().getChunkNow(packet.getX(), packet.getZ());
        if (chunk != null) chunk.getBlockEntities().values().forEach(DisplayRendering::queueRefresh);
    }

    @Inject(method = "handleBlockEntityData", at = @At("RETURN"))
    private void kaleidoscopeTerrain$bakeUpdate(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        DisplayRendering.queueRefresh(level.getBlockEntity(packet.getPos()));
    }
}
