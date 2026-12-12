package youpoyu.displays.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import youpoyu.displays.client.DisplayRendering;
import youpoyu.displays.client.ModelGeometry;

@Mixin(BlockEntity.class)
public abstract class BlockEntityModelDataMixin implements ModelGeometry.Holder {
    @Unique
    private volatile DisplayRendering.Prepared youpoyu$display;

    @Override
    public DisplayRendering.Prepared youpoyu$getDisplay() {
        return youpoyu$display;
    }

    @Override
    public void youpoyu$setDisplay(DisplayRendering.Prepared display) {
        youpoyu$display = display;
    }

    // BlockEntity inherits NeoForge's default empty model data.
    public ModelData getModelData() {
        var display = youpoyu$display;
        return DisplayRendering.usesCurrentModels(display) ? display.modelData() : ModelData.EMPTY;
    }
}
