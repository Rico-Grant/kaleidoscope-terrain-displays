package dev.youpoyu.kaleidoscopedisplays.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.List;
import java.util.Map;

public record ModelGeometry(Map<RenderType, List<BakedQuad>> layers, ChunkRenderTypeSet renderTypes) {
    public static final ModelProperty<ModelGeometry> PROPERTY = new ModelProperty<>();

    public ModelData modelData() {
        return layers.isEmpty() ? ModelData.EMPTY : ModelData.of(PROPERTY, this);
    }

    public interface Holder {
        DisplayRendering.Prepared kaleidoscopeTerrain$getDisplay();
        void kaleidoscopeTerrain$setDisplay(DisplayRendering.Prepared display);
    }
}
