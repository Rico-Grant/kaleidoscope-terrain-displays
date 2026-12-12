package dev.youpoyu.kaleidoscopedisplays.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.HashSet;
import java.util.Set;

public final class DisplayRendering {
    public static final ResourceLocation SLICED_HAM = ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "cold_cut_ham_slices");
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final Set<String> TAVERN = Set.of("bar_cabinet", "glass_bar_cabinet", "cellar_cabinet", "tilted_rack", "circular_rack", "glassware_holder");
    private static final Set<String> KITCHEN = Set.of(
        "cold_cut_ham_slices", "kitchen_shelf", "fruit_basket", "bamboo_tray", "steamer", "chopping_board");
    private static final Set<String> GRILLING = Set.of("advanced_rack", "skewer_plate");
    private static final ThreadLocal<QuadBaker> CAPTURE = new ThreadLocal<>();
    private static final MultiBufferSource ONLY_BLOCK_MODELS = layer -> { throw new UnsupportedOperationException(); };
    private static final System.Logger LOGGER = System.getLogger("kaleidoscope-terrain-displays");
    private static volatile int modelGeneration;
    private static final Set<ResourceLocation> REPORTED_FALLBACKS = new HashSet<>();

    private DisplayRendering() {}

    private static ResourceLocation id(BlockEntity entity) {
        return BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock());
    }

    public static boolean supported(ResourceLocation id) {
        return switch (id.getNamespace()) {
            case "kaleidoscope_tavern" -> TAVERN.contains(id.getPath());
            case "kaleidoscope_cookery" -> KITCHEN.contains(id.getPath()) || id.getPath().startsWith("table_");
            case "kaleidoscope_grilling" -> GRILLING.contains(id.getPath());
            default -> false;
        };
    }

    public record Prepared(ModelData modelData, BlockState state, int generation, boolean replaceOriginalRenderer) {}

    public static void modelsReloaded() {
        modelGeneration++;
    }

    public static boolean beforeRender(BlockEntity entity, BlockEntityRenderer<BlockEntity> renderer) {
        if (!supported(id(entity)) || entity.getLevel() == null || entity.isRemoved()) return false;
        Prepared built = ((ModelGeometry.Holder) entity).kaleidoscopeTerrain$getDisplay();
        if (built == null || built.generation() != modelGeneration || built.state() != entity.getBlockState()) {
            refresh(entity, renderer);
            built = ((ModelGeometry.Holder) entity).kaleidoscopeTerrain$getDisplay();
        }
        return built != null && built.replaceOriginalRenderer();
    }

    public static void refresh(BlockEntity entity) {
        if (entity == null || !supported(id(entity))) return;
        var dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
        refresh(entity, dispatcher.getRenderer(entity));
    }

    public static void refreshChangedState(BlockEntity entity) {
        if (entity == null || !supported(id(entity))) return;
        var previous = ((ModelGeometry.Holder) entity).kaleidoscopeTerrain$getDisplay();
        if (previous == null || previous.state() != entity.getBlockState()) refresh(entity);
    }

    private static void refresh(BlockEntity entity, BlockEntityRenderer<BlockEntity> renderer) {
        var level = entity.getLevel();
        if (level == null || !level.isClientSide || entity.isRemoved()) return;

        var blockId = id(entity);
        QuadBaker baker = new QuadBaker();
        boolean replace = false;
        if (renderer != null && entity.getBlockState().getRenderShape() == RenderShape.MODEL) {
            CAPTURE.set(baker);
            try {
                if (blockId.getNamespace().equals("kaleidoscope_tavern")) {
                    renderer.render(entity, 0, new PoseStack(), ONLY_BLOCK_MODELS, FULL_BRIGHT, 0);
                } else {
                    var buffers = new FoodGeometryBuffers(baker);
                    renderer.render(entity, 0, new PoseStack(), buffers, 0, OverlayTexture.NO_OVERLAY);
                    buffers.finish();
                }
                replace = true;
            } catch (RuntimeException unsupported) {
                // A foreign renderer or a mod update can emit non-block geometry.
                baker = new QuadBaker();
                if (REPORTED_FALLBACKS.add(blockId)) {
                    LOGGER.log(System.Logger.Level.WARNING,
                        "Using the original renderer for " + blockId, unsupported);
                }
            } finally {
                CAPTURE.remove();
            }
        }

        var holder = (ModelGeometry.Holder) entity;
        var previous = holder.kaleidoscopeTerrain$getDisplay();
        var data = baker.finish().modelData();
        holder.kaleidoscopeTerrain$setDisplay(new Prepared(data, entity.getBlockState(), modelGeneration, replace));
        if (data == ModelData.EMPTY && (previous == null || previous.modelData() == ModelData.EMPTY)) return;
        entity.requestModelDataUpdate();
        var pos = entity.getBlockPos();
        Minecraft.getInstance().levelRenderer.setSectionDirtyWithNeighbors(SectionPos.blockToSectionCoord(pos.getX()),
            SectionPos.blockToSectionCoord(pos.getY()), SectionPos.blockToSectionCoord(pos.getZ()));
    }

    public static boolean captureBlock(BlockState state, PoseStack pose) {
        var baker = CAPTURE.get();
        if (baker == null) return false;
        var client = Minecraft.getInstance();
        var model = client.getBlockRenderer().getBlockModel(state);
        for (var layer : model.getRenderTypes(state, RandomSource.create(42L), ModelData.EMPTY)) {
            baker.add(model, state, layer, layer, pose.last(),
                index -> client.getBlockColors().getColor(state, null, null, index));
        }
        return true;
    }
}
