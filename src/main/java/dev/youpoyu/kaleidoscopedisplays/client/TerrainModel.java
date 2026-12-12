package dev.youpoyu.kaleidoscopedisplays.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

final class TerrainModel extends BakedModelWrapper<BakedModel> {
    TerrainModel(BakedModel base) {
        super(base);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction face, RandomSource random, ModelData data, RenderType layer) {
        List<BakedQuad> original = super.getQuads(state, face, random, data, layer);
        ModelGeometry exhibit = data.get(ModelGeometry.PROPERTY);
        if (exhibit == null || face != null) return original;
        if (layer != null) {
            List<BakedQuad> additional = exhibit.layers().get(layer);
            if (additional == null) return original;
            if (original.isEmpty()) return additional;
            var joined = new ArrayList<BakedQuad>(original.size() + additional.size());
            joined.addAll(original);
            joined.addAll(additional);
            return joined;
        }
        var joined = new ArrayList<>(original);
        exhibit.layers().values().forEach(joined::addAll);
        return joined;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        var base = super.getRenderTypes(state, random, data);
        ModelGeometry geometry = data.get(ModelGeometry.PROPERTY);
        return geometry == null ? base : ChunkRenderTypeSet.union(base, geometry.renderTypes());
    }
}
