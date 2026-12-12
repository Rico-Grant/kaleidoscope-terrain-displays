package youpoyu.displays.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import youpoyu.displays.TerrainDisplays;

@EventBusSubscriber(modid = TerrainDisplays.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientModels {
    @SubscribeEvent
    public static void modifyModels(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((location, model) -> DisplayRendering.supported(location.id())
            && !location.variant().equals("inventory") ? new TerrainModel(model) : model);
    }

    @SubscribeEvent
    public static void modelsBaked(ModelEvent.BakingCompleted event) {
        DisplayRendering.modelsReloaded();
    }
}
