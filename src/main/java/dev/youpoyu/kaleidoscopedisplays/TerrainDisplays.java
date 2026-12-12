package dev.youpoyu.kaleidoscopedisplays;

import dev.youpoyu.kaleidoscopedisplays.client.ClientModels;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod(value = TerrainDisplays.ID, dist = Dist.CLIENT)
public final class TerrainDisplays {
    public static final String ID = "kaleidoscope_terrain_displays";
    public static final String S3_ADDON_ID = "youpoyu_terrain_displays";

    public TerrainDisplays(IEventBus bus) {
        if (ModList.get().isLoaded(S3_ADDON_ID)) return;
        bus.addListener(ClientModels::modifyModels);
        bus.addListener(ClientModels::modelsBaked);
    }
}
