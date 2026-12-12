package dev.youpoyu.kaleidoscopedisplays.client;

import net.neoforged.neoforge.client.event.ModelEvent;

public final class ClientModels {
    public static void modifyModels(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((location, model) -> DisplayRendering.supported(location.id())
            && !location.variant().equals("inventory") ? new TerrainModel(model) : model);
    }

    public static void modelsBaked(ModelEvent.BakingCompleted event) {
        DisplayRendering.modelsReloaded();
    }
}
