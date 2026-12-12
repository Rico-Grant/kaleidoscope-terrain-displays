package youpoyu.displays.client;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

public final class DisplayDiagnostics {
    private static final String MESSAGE = "youpoyu_terrain_displays.inspect.";

    private DisplayDiagnostics() {}

    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("kaleidoscope_displays")
            .then(Commands.literal("inspect").executes(context -> inspect(context.getSource()))));
    }

    private static int inspect(CommandSourceStack source) {
        var client = Minecraft.getInstance();
        var level = client.level;
        if (level == null || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure(Component.translatable(MESSAGE + "no_target"));
            return 0;
        }

        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!DisplayRendering.supported(id)) {
            source.sendSystemMessage(Component.translatable(MESSAGE + "not_supported", id.toString()));
            return 1;
        }
        if (DisplayRendering.SLICED_HAM.equals(id)) pos = hamCenter(pos, state);
        var entity = level.getBlockEntity(pos);
        if (entity == null || !DisplayRendering.id(entity).equals(id)) {
            source.sendFailure(Component.translatable(MESSAGE + "no_entity", id.toString()));
            return 0;
        }

        var display = ((ModelGeometry.Holder) entity).youpoyu$getDisplay();
        if (DisplayRendering.awaitingBake(entity, display)) {
            source.sendSystemMessage(Component.translatable(MESSAGE + "pending", id.toString()));
        } else if (!display.replaceOriginalRenderer()) {
            if (display.fallbackReason() != null) {
                source.sendSystemMessage(Component.translatable(MESSAGE + "fallback", id.toString(), display.fallbackReason()));
            } else {
                var geometry = display.modelData().get(ModelGeometry.PROPERTY);
                int quads = geometry == null ? 0 : geometry.quadCount();
                source.sendSystemMessage(Component.translatable(MESSAGE + "museum_partial", id.toString(), quads, display.fallbacks().size()));
            }
        } else {
            var geometry = display.modelData().get(ModelGeometry.PROPERTY);
            int quads = geometry == null ? 0 : geometry.quadCount();
            source.sendSystemMessage(Component.translatable(MESSAGE + "baked", id.toString(), quads, pos.toShortString()));
        }
        return 1;
    }

    // Cookery stores the renderer on the center of the 3-by-3 plate.
    private static BlockPos hamCenter(BlockPos pos, BlockState state) {
        var part = state.getBlock().getStateDefinition().getProperty("part");
        if (part == null) return pos;
        String name = state.getValue(part).toString();
        int dx = name.startsWith("left_") ? 1 : name.startsWith("right_") ? -1 : 0;
        int dz = name.endsWith("up") ? 1 : name.endsWith("down") ? -1 : 0;
        return pos.offset(dx, 0, dz);
    }
}
