package youpoyu.displays.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.latvian.mods.kubejs.block.entity.KubeBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.model.data.ModelData;
import youpoyu.displays.MuseumExhibits;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class DisplayRendering {
    public static final ResourceLocation SLICED_HAM = ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "cold_cut_ham_slices");
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final Set<String> TAVERN = Set.of("bar_cabinet", "glass_bar_cabinet", "cellar_cabinet", "tilted_rack", "circular_rack", "glassware_holder");
    private static final Set<String> KITCHEN = Set.of(
        "cold_cut_ham_slices", "kitchen_shelf", "fruit_basket", "bamboo_tray", "steamer", "chopping_board");
    private static final Set<String> GRILLING = Set.of("advanced_rack", "skewer_plate");
    private static final ThreadLocal<QuadBaker> CAPTURE = new ThreadLocal<>();
    private static final MultiBufferSource ONLY_BLOCK_MODELS = layer -> { throw unsupportedLayer(layer); };
    private static final System.Logger LOGGER = System.getLogger("youpoyu-terrain-displays");
    private static volatile int modelGeneration;
    private static final Set<ResourceLocation> REPORTED_FALLBACKS = new HashSet<>();
    // Packet handlers, rendering and the tick flush share the client thread.
    private static final Set<BlockEntity> PENDING = new LinkedHashSet<>();

    public static final BlockEntityRenderer<BlockEntity> MUSEUM_FALLBACK = DisplayRendering::renderMuseumFallback;

    private DisplayRendering() {}

    static ResourceLocation id(BlockEntity entity) {
        return BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock());
    }

    public static boolean supported(ResourceLocation id) {
        return MuseumExhibits.isMuseum(id) || switch (id.getNamespace()) {
            case "kaleidoscope_tavern" -> TAVERN.contains(id.getPath());
            case "kaleidoscope_cookery" -> KITCHEN.contains(id.getPath()) || id.getPath().startsWith("table_");
            case "kaleidoscope_grilling" -> GRILLING.contains(id.getPath());
            default -> false;
        };
    }

    static UnsupportedOperationException unsupportedLayer(RenderType layer) {
        String name = layer.toString();
        int details = name.indexOf(":CompositeState");
        if (details >= 0) name = name.substring(0, details) + "]";
        return new UnsupportedOperationException("Unsupported render layer " + name);
    }

    public static boolean museum(BlockEntity entity) {
        return entity instanceof KubeBlockEntity && MuseumExhibits.isMuseum(id(entity));
    }

    record Exhibit(ItemStack stack, float x, float y, float z, float yaw, float sx, float sy, float sz) {
        void transform(PoseStack pose) {
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.scale(sx, sy, sz);
        }
    }

    public record Prepared(ModelData modelData, BlockState state, int generation, String fallbackReason,
                           List<Exhibit> fallbacks) {
        public boolean replaceOriginalRenderer() {
            return fallbackReason == null && fallbacks.isEmpty();
        }
    }

    public static void modelsReloaded() {
        modelGeneration++;
    }

    public static boolean usesCurrentModels(Prepared display) {
        return display != null && display.generation() == modelGeneration;
    }

    public static boolean beforeRender(BlockEntity entity) {
        if (!supported(id(entity)) || entity.getLevel() == null || entity.isRemoved()) return false;
        Prepared built = ((ModelGeometry.Holder) entity).youpoyu$getDisplay();
        boolean currentModels = usesCurrentModels(built);
        if (!currentModels || built.state() != entity.getBlockState()) PENDING.add(entity);
        return currentModels && built.replaceOriginalRenderer();
    }

    static boolean awaitingBake(BlockEntity entity, Prepared display) {
        return PENDING.contains(entity) || !usesCurrentModels(display)
            || display.state() != entity.getBlockState();
    }

    public static void queueRefresh(BlockEntity entity) {
        if (entity != null && supported(id(entity))) PENDING.add(entity);
    }

    public static void queuePacketRefresh(BlockEntity entity, boolean emptyTag) {
        // NeoForge skips loading an empty update tag. KubeJS omits its data key when the cabinet is emptied.
        if (emptyTag && museum(entity)) ((KubeBlockEntity) entity).data.remove(MuseumExhibits.KEY);
        queueRefresh(entity);
    }

    public static void queueStateChange(BlockEntity entity) {
        if (entity == null || !supported(id(entity))) return;
        var previous = ((ModelGeometry.Holder) entity).youpoyu$getDisplay();
        if (previous == null || previous.state() != entity.getBlockState()) PENDING.add(entity);
    }

    public static void flush() {
        if (PENDING.isEmpty()) return;
        var client = Minecraft.getInstance();
        var level = client.level;
        if (level == null) {
            PENDING.clear();
            return;
        }
        var dispatcher = client.getBlockEntityRenderDispatcher();
        var dirtySections = new HashSet<Long>();
        for (var entity : PENDING) {
            if (entity.getLevel() != level || entity.isRemoved()) continue;
            if (refresh(entity, dispatcher.getRenderer(entity))) dirtySections.add(SectionPos.asLong(entity.getBlockPos()));
        }
        PENDING.clear();
        for (long section : dirtySections) {
            client.levelRenderer.setSectionDirty(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
        }
    }

    private static boolean refresh(BlockEntity entity, BlockEntityRenderer<BlockEntity> renderer) {
        var blockId = id(entity);
        var state = entity.getBlockState();
        QuadBaker baker = new QuadBaker();
        String fallbackReason = null;
        List<Exhibit> fallbacks = List.of();
        if (museum(entity)) {
            var fallback = new ArrayList<Exhibit>();
            var kube = (KubeBlockEntity) entity;
            CompoundTag all = kube.data.getCompound(MuseumExhibits.KEY);
            for (String key : all.getAllKeys()) {
                for (Tag tag : all.getList(key, Tag.TAG_COMPOUND)) {
                    var data = (CompoundTag) tag;
                    var stack = ItemStack.parseOptional(entity.getLevel().registryAccess(), data.getCompound("item"));
                    if (stack.isEmpty()) continue;
                    var exhibit = new Exhibit(stack, data.getFloat("x"), data.getFloat("y"), data.getFloat("z"),
                        data.getFloat("yaw"), data.getFloat("sx"), data.getFloat("sy"), data.getFloat("sz"));
                    if (!bakeItem(baker, exhibit, entity)) fallback.add(exhibit);
                }
            }
            fallbacks = List.copyOf(fallback);
        } else if (renderer == null) {
            fallbackReason = "No block entity renderer is registered";
        } else if (state.getRenderShape() != RenderShape.MODEL) {
            fallbackReason = "Block render shape is " + state.getRenderShape();
        } else {
            CAPTURE.set(baker);
            try {
                if (blockId.getNamespace().equals("kaleidoscope_tavern")) {
                    renderer.render(entity, 0, new PoseStack(), ONLY_BLOCK_MODELS, FULL_BRIGHT, 0);
                } else {
                    var buffers = new FoodGeometryBuffers(baker);
                    renderer.render(entity, 0, new PoseStack(), buffers, 0, OverlayTexture.NO_OVERLAY);
                    buffers.finish();
                }
            } catch (RuntimeException unsupported) {
                // A foreign renderer or a mod update can emit non-block geometry.
                baker = new QuadBaker();
                fallbackReason = unsupported instanceof UnsupportedOperationException && unsupported.getMessage() != null
                    ? unsupported.getMessage() : unsupported.toString();
                if (REPORTED_FALLBACKS.add(blockId)) {
                    LOGGER.log(System.Logger.Level.WARNING,
                        "Using the original renderer for " + blockId, unsupported);
                }
            } finally {
                CAPTURE.remove();
            }
        }

        var holder = (ModelGeometry.Holder) entity;
        var previous = holder.youpoyu$getDisplay();
        var geometry = baker.finish();
        var oldData = previous == null ? ModelData.EMPTY : previous.modelData();
        boolean unchanged = geometry.sameMesh(oldData.get(ModelGeometry.PROPERTY))
            && (oldData == ModelData.EMPTY || previous.generation() == modelGeneration);
        var data = unchanged ? oldData : geometry.modelData();
        holder.youpoyu$setDisplay(new Prepared(data, state, modelGeneration, fallbackReason, fallbacks));
        if (!unchanged) entity.requestModelDataUpdate();
        return !unchanged;
    }

    private static boolean bakeItem(QuadBaker baker, Exhibit exhibit, BlockEntity entity) {
        Minecraft client = Minecraft.getInstance();
        ItemStack stack = exhibit.stack();
        var model = client.getItemRenderer().getModel(stack, entity.getLevel(), null, entity.getBlockPos().hashCode());
        PoseStack pose = new PoseStack();
        exhibit.transform(pose);
        model = ClientHooks.handleCameraTransforms(pose, model, ItemDisplayContext.GUI, false);
        if (model.isCustomRenderer() || stack.hasFoil()) return false;
        pose.translate(-0.5f, -0.5f, -0.5f);
        for (var pass : model.getRenderPasses(stack, true)) {
            var layers = pass.getRenderTypes(stack, true);
            // Item geometry is baked once. Preserve blended item layers separately from cutouts.
            boolean translucent = layers.contains(Sheets.translucentItemSheet()) || layers.contains(Sheets.translucentCullBlockSheet());
            baker.add(pass, null, null, translucent ? RenderType.translucent() : RenderType.cutout(), pose.last(),
                index -> client.getItemColors().getColor(stack, index), true);
        }
        return true;
    }

    private static void renderMuseumFallback(BlockEntity entity, float partialTick, PoseStack pose,
                                             MultiBufferSource buffers, int light, int overlay) {
        var prepared = ((ModelGeometry.Holder) entity).youpoyu$getDisplay();
        if (prepared == null) return;
        for (var exhibit : prepared.fallbacks()) {
            pose.pushPose();
            exhibit.transform(pose);
            Minecraft.getInstance().getItemRenderer().renderStatic(exhibit.stack(), ItemDisplayContext.GUI,
                FULL_BRIGHT, overlay, pose, buffers, entity.getLevel(), entity.getBlockPos().hashCode());
            pose.popPose();
        }
    }

    public static boolean captureBlock(BlockState state, PoseStack pose) {
        var baker = CAPTURE.get();
        if (baker == null) return false;
        var client = Minecraft.getInstance();
        var model = client.getBlockRenderer().getBlockModel(state);
        for (var layer : model.getRenderTypes(state, RandomSource.create(42L), ModelData.EMPTY)) {
            baker.add(model, state, layer, layer, pose.last(),
                index -> client.getBlockColors().getColor(state, null, null, index), false);
        }
        return true;
    }
}
