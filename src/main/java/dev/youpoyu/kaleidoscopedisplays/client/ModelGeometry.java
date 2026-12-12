package dev.youpoyu.kaleidoscopedisplays.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public record ModelGeometry(Map<RenderType, List<BakedQuad>> layers, ChunkRenderTypeSet renderTypes) {
    public static final ModelProperty<ModelGeometry> PROPERTY = new ModelProperty<>();

    public ModelData modelData() {
        return layers.isEmpty() ? ModelData.EMPTY : ModelData.of(PROPERTY, this);
    }

    boolean sameMesh(ModelGeometry other) {
        if (other == null) return layers.isEmpty();
        if (layers.size() != other.layers.size()) return false;
        for (var entry : layers.entrySet()) {
            var quads = entry.getValue();
            var oldQuads = other.layers.get(entry.getKey());
            if (oldQuads == null || quads.size() != oldQuads.size()) return false;
            for (int i = 0; i < quads.size(); i++) {
                var quad = quads.get(i);
                var old = oldQuads.get(i);
                if (quad.getSprite() != old.getSprite() || quad.getDirection() != old.getDirection()
                    || quad.getTintIndex() != old.getTintIndex() || quad.isShade() != old.isShade()
                    || quad.hasAmbientOcclusion() != old.hasAmbientOcclusion()
                    || !Arrays.equals(quad.getVertices(), old.getVertices())) return false;
            }
        }
        return true;
    }

    int quadCount() {
        return layers.values().stream().mapToInt(List::size).sum();
    }

    public interface Holder {
        DisplayRendering.Prepared kaleidoscopeTerrain$getDisplay();
        void kaleidoscopeTerrain$setDisplay(DisplayRendering.Prepared display);
    }
}
