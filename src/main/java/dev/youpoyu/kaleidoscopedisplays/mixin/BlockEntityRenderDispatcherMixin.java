package dev.youpoyu.kaleidoscopedisplays.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.youpoyu.kaleidoscopedisplays.client.DisplayRendering;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void kaleidoscopeTerrain$staticContents(BlockEntity entity, float partialTick, PoseStack pose,
                                         MultiBufferSource buffers, CallbackInfo ci) {
        if (DisplayRendering.beforeRender(entity)) ci.cancel();
    }
}
