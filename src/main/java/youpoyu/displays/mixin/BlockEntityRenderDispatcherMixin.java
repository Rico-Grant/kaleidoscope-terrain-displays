package youpoyu.displays.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import youpoyu.displays.client.DisplayRendering;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Inject(method = "getRenderer", at = @At("HEAD"), cancellable = true)
    private void youpoyu$museumRenderer(BlockEntity entity, CallbackInfoReturnable<BlockEntityRenderer<BlockEntity>> ci) {
        if (DisplayRendering.museum(entity)) ci.setReturnValue(DisplayRendering.MUSEUM_FALLBACK);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void youpoyu$staticContents(BlockEntity entity, float partialTick, PoseStack pose,
                                         MultiBufferSource buffers, CallbackInfo ci) {
        if (DisplayRendering.beforeRender(entity)) ci.cancel();
    }
}
