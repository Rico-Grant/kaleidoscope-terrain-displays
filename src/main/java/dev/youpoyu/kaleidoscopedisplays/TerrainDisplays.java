package dev.youpoyu.kaleidoscopedisplays;

import dev.youpoyu.kaleidoscopedisplays.client.ClientModels;
import dev.youpoyu.kaleidoscopedisplays.client.DisplayDiagnostics;
import dev.youpoyu.kaleidoscopedisplays.client.DisplayRendering;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = TerrainDisplays.ID, dist = Dist.CLIENT)
public final class TerrainDisplays {
    public static final String ID = "kaleidoscope_terrain_displays";
    public static final String S3_ADDON_ID = "youpoyu_terrain_displays";

    public TerrainDisplays(IEventBus bus) {
        if (ModList.get().isLoaded(S3_ADDON_ID)) return;
        bus.addListener(ClientModels::modifyModels);
        bus.addListener(ClientModels::modelsBaked);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DisplayRendering.flush());
        NeoForge.EVENT_BUS.addListener(DisplayDiagnostics::register);
    }
}
