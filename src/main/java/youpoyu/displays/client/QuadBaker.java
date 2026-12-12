package youpoyu.displays.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

public final class QuadBaker {
    private static final Direction[] FACES = Direction.values();
    private final Map<RenderType, List<BakedQuad>> layers = new IdentityHashMap<>();
    private final RandomSource random = RandomSource.create(42L);

    void add(BakedModel model, BlockState state, RenderType modelLayer, RenderType targetLayer,
             PoseStack.Pose pose, IntUnaryOperator tint, boolean emissive) {
        for (Direction face : FACES) {
            random.setSeed(42L);
            for (BakedQuad quad : model.getQuads(state, face, random, ModelData.EMPTY, modelLayer)) {
                add(quad, targetLayer, pose, tint, emissive);
            }
        }
        random.setSeed(42L);
        for (BakedQuad quad : model.getQuads(state, null, random, ModelData.EMPTY, modelLayer)) {
            add(quad, targetLayer, pose, tint, emissive);
        }
    }

    private void add(BakedQuad source, RenderType layer, PoseStack.Pose pose, IntUnaryOperator tint, boolean emissive) {
        int[] vertices = source.getVertices().clone();
        int stride = vertices.length / 4;
        int rgb = source.isTinted() ? tint.applyAsInt(source.getTintIndex()) : -1;
        Vector3f position = new Vector3f();
        Vector3f normal = new Vector3f();
        for (int v = 0; v < 4; v++) {
            int p = v * stride;
            position.set(Float.intBitsToFloat(vertices[p]), Float.intBitsToFloat(vertices[p + 1]),
                Float.intBitsToFloat(vertices[p + 2]));
            pose.pose().transformPosition(position);
            vertices[p] = Float.floatToRawIntBits(position.x);
            vertices[p + 1] = Float.floatToRawIntBits(position.y);
            vertices[p + 2] = Float.floatToRawIntBits(position.z);
            if (rgb != -1) vertices[p + 3] = multiplyColor(vertices[p + 3], rgb);
            if (emissive) vertices[p + 6] = 0x00F000F0;
            int packed = vertices[p + 7];
            normal.set((byte) packed / 127f, (byte) (packed >>> 8) / 127f, (byte) (packed >>> 16) / 127f);
            if (normal.lengthSquared() > 0) {
                pose.normal().transform(normal).normalize();
                vertices[p + 7] = normalByte(normal.x) | (normalByte(normal.y) << 8) | (normalByte(normal.z) << 16);
            }
        }
        normal.set(source.getDirection().getStepX(), source.getDirection().getStepY(), source.getDirection().getStepZ());
        pose.normal().transform(normal);
        Direction direction = Direction.getNearest(normal.x, normal.y, normal.z);
        add(layer, new BakedQuad(vertices, -1, direction, source.getSprite(), source.isShade() && !emissive,
            source.hasAmbientOcclusion() && !emissive));
    }

    void add(RenderType layer, BakedQuad quad) {
        layers.computeIfAbsent(layer, ignored -> new ArrayList<>()).add(quad);
    }

    static int normalByte(float normal) {
        return Math.round(normal * 127f) & 255;
    }

    private static int multiplyColor(int abgr, int rgb) {
        int r = (abgr & 255) * (rgb >>> 16 & 255) / 255;
        int g = (abgr >>> 8 & 255) * (rgb >>> 8 & 255) / 255;
        int b = (abgr >>> 16 & 255) * (rgb & 255) / 255;
        return (abgr & 0xFF000000) | (b << 16) | (g << 8) | r;
    }

    ModelGeometry finish() {
        layers.replaceAll((layer, quads) -> List.copyOf(quads));
        return new ModelGeometry(Map.copyOf(layers), ChunkRenderTypeSet.of(layers.keySet()));
    }
}
