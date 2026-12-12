package dev.youpoyu.kaleidoscopedisplays.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.youpoyu.kaleidoscopedisplays.client.DisplayRendering;

@Mixin(ClientLevel.class)
public abstract class ClientDisplayStateMixin {
    @Inject(method = "setServerVerifiedBlockState", at = @At("RETURN"))
    private void kaleidoscopeTerrain$refreshDisplayState(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        if (DisplayRendering.supported(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
            DisplayRendering.refreshChangedState(((ClientLevel) (Object) this).getBlockEntity(pos));
        }
    }
}
