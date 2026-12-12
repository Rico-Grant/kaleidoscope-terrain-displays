package dev.youpoyu.kaleidoscopedisplays.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

import java.util.IdentityHashMap;
import java.util.Map;

final class FoodGeometryBuffers implements MultiBufferSource {
    private static final ResourceLocation ATLAS = InventoryMenu.BLOCK_ATLAS;
    private static final ResourceLocation HAM_TEXTURE = DisplayRendering.SLICED_HAM.withPath("textures/block/cold_cut_ham_slices.png");
    private static final ResourceLocation HAM_SPRITE = DisplayRendering.SLICED_HAM.withPath("block/cold_cut_ham_slices");

    private final QuadBaker baker;
    private final Map<RenderType, QuadConsumer> consumers = new IdentityHashMap<>();

    FoodGeometryBuffers(QuadBaker baker) {
        this.baker = baker;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return consumers.computeIfAbsent(type, this::createConsumer);
    }

    void finish() {
        consumers.values().forEach(QuadConsumer::flush);
    }

    private QuadConsumer createConsumer(RenderType type) {
        if (type == RenderType.entityCutoutNoCull(HAM_TEXTURE)) {
            var sprite = Minecraft.getInstance().getTextureAtlas(ATLAS).apply(HAM_SPRITE);
            if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                throw new UnsupportedOperationException("Sliced ham sprite is missing from the block atlas");
            }
            return new QuadConsumer(RenderType.cutout(), sprite);
        }
        if (type == Sheets.solidBlockSheet() || type == RenderType.entitySolid(ATLAS)) {
            return new QuadConsumer(RenderType.solid(), null);
        }
        if (type == Sheets.cutoutBlockSheet() || type == RenderType.entityCutout(ATLAS)
                || type == RenderType.entityCutoutNoCull(ATLAS) || type == RenderType.entityCutoutNoCullZOffset(ATLAS)) {
            return new QuadConsumer(RenderType.cutout(), null);
        }
        if (type == Sheets.translucentCullBlockSheet() || type == Sheets.translucentItemSheet()
                || type == RenderType.entityTranslucent(ATLAS) || type == RenderType.entityTranslucentCull(ATLAS)
                || type == RenderType.itemEntityTranslucentCull(ATLAS)) {
            return new QuadConsumer(RenderType.translucent(), null);
        }
        throw new UnsupportedOperationException("Unsupported display render layer " + type);
    }

    private final class QuadConsumer implements VertexConsumer {
        private final RenderType layer;
        private final TextureAtlasSprite rawSprite;
        private TextureAtlasSprite modelSprite;
        private int[] vertices;
        private int count;
        private Direction direction;

        private QuadConsumer(RenderType layer, TextureAtlasSprite rawSprite) {
            this.layer = layer;
            this.rawSprite = rawSprite;
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] shade, float red, float green,
                                float blue, float alpha, int[] light, int overlay, boolean useQuadColor) {
            flush();
            modelSprite = quad.getSprite();
            VertexConsumer.super.putBulkData(pose, quad, shade, red, green, blue, alpha, light, overlay, useQuadColor);
            flush();
            modelSprite = null;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (count == 4) flush();
            if (count == 0) {
                vertices = new int[32];
                direction = Direction.UP;
            }
            count++;
            int offset = offset();
            vertices[offset] = Float.floatToRawIntBits(x);
            vertices[offset + 1] = Float.floatToRawIntBits(y);
            vertices[offset + 2] = Float.floatToRawIntBits(z);
            vertices[offset + 3] = -1;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            vertices[offset() + 3] = (r & 255) | (g & 255) << 8 | (b & 255) << 16 | (a & 255) << 24;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (rawSprite != null) {
                u = rawSprite.getU(u);
                v = rawSprite.getV(v);
            }
            vertices[offset() + 4] = Float.floatToRawIntBits(u);
            vertices[offset() + 5] = Float.floatToRawIntBits(v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            vertices[offset() + 6] = (u & 65535) | (v & 65535) << 16;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (count == 1) direction = Direction.getNearest(x, y, z);
            vertices[offset() + 7] = QuadBaker.normalByte(x) | QuadBaker.normalByte(y) << 8 | QuadBaker.normalByte(z) << 16;
            return this;
        }

        private int offset() {
            return (count - 1) * 8;
        }

        private void flush() {
            if (count == 0) return;
            TextureAtlasSprite sprite = rawSprite == null ? modelSprite : rawSprite;
            if (count != 4 || sprite == null) {
                throw new UnsupportedOperationException("Display renderer emitted geometry without a block-atlas quad");
            }
            baker.add(layer, new BakedQuad(vertices, -1, direction, sprite, true, false));
            count = 0;
        }
    }
}
