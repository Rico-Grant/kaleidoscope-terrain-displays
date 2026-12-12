package dev.youpoyu.kaleidoscopedisplays.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import dev.youpoyu.kaleidoscopedisplays.client.DisplayRendering;
import dev.youpoyu.kaleidoscopedisplays.client.ModelGeometry;

@Mixin(BlockEntity.class)
public abstract class BlockEntityModelDataMixin implements ModelGeometry.Holder {
    @Unique
    private volatile DisplayRendering.Prepared kaleidoscopeTerrain$display;

    @Override
    public DisplayRendering.Prepared kaleidoscopeTerrain$getDisplay() {
        return kaleidoscopeTerrain$display;
    }

    @Override
    public void kaleidoscopeTerrain$setDisplay(DisplayRendering.Prepared display) {
        kaleidoscopeTerrain$display = display;
    }

    // BlockEntity inherits NeoForge's default empty model data.
    public ModelData getModelData() {
        var display = kaleidoscopeTerrain$display;
        return DisplayRendering.usesCurrentModels(display) ? display.modelData() : ModelData.EMPTY;
    }
}
