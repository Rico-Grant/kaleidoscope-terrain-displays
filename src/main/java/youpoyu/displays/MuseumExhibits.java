package youpoyu.displays;

import dev.latvian.mods.kubejs.block.entity.KubeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

public final class MuseumExhibits {
    public static final String KEY = "yppfs_terrain_exhibits";
    private static final Set<String> BLOCKS = Set.of("museum_panel", "museum_table", "museum_pedestal", "museum_plaque");

    private MuseumExhibits() {}

    public static boolean isMuseum(ResourceLocation id) {
        return id.getNamespace().equals("youpoyu") && BLOCKS.contains(id.getPath());
    }

    public static boolean accepts(ServerLevel level, BlockPos pos) {
        return isMuseum(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()))
            && level.getBlockEntity(pos) instanceof KubeBlockEntity;
    }

    public static final class Entries {
        private final ListTag entries = new ListTag();

        public void add(ServerLevel level, ItemStack stack, double x, double y, double z,
                                          double yaw, double sx, double sy, double sz) {
            CompoundTag entry = new CompoundTag();
            if (stack.isEmpty()) return;
            entry.put("item", stack.save(level.registryAccess()));
            entry.putDouble("x", x);
            entry.putDouble("y", y);
            entry.putDouble("z", z);
            entry.putFloat("yaw", (float) yaw);
            entry.putFloat("sx", (float) sx);
            entry.putFloat("sy", (float) sy);
            entry.putFloat("sz", (float) sz);
            entries.add(entry);
        }
    }

    public static void set(ServerLevel level, BlockPos pos, String owner, Entries batch) {
        ListTag entries = batch.entries;
        if (!(level.getBlockEntity(pos) instanceof KubeBlockEntity entity)
            || !isMuseum(BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()))) return;
        CompoundTag all = entity.data.getCompound(KEY);
        if (entries.isEmpty()) {
            if (!all.contains(owner)) return;
            all.remove(owner);
        } else {
            if (all.contains(owner, Tag.TAG_LIST) && entries.equals(all.getList(owner, Tag.TAG_COMPOUND))) return;
            all.put(owner, entries);
        }
        if (all.isEmpty()) entity.data.remove(KEY);
        else entity.data.put(KEY, all);
        entity.setChanged();
        BlockState state = entity.getBlockState();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }
}
