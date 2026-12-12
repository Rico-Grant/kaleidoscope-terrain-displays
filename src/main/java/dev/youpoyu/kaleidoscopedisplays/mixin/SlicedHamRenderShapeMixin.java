package dev.youpoyu.kaleidoscopedisplays.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.youpoyu.kaleidoscopedisplays.client.DisplayRendering;

@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopecookery.block.food.FoodBiteThreeByThreeBlock", remap = false)
public abstract class SlicedHamRenderShapeMixin {
    @Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true, require = 0)
    private void kaleidoscopeTerrain$useChunkModel(BlockState state, CallbackInfoReturnable<RenderShape> cir) {
        if (DisplayRendering.SLICED_HAM.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
            cir.setReturnValue(RenderShape.MODEL);
        }
    }
}
