package youpoyu.displays.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import youpoyu.displays.TerrainDisplays;

@EventBusSubscriber(modid = TerrainDisplays.ID, value = Dist.CLIENT)
public final class ClientDisplayEvents {
    private ClientDisplayEvents() {}

    @SubscribeEvent
    public static void flushDisplays(ClientTickEvent.Post event) {
        DisplayRendering.flush();
    }

    @SubscribeEvent
    public static void registerDiagnostics(RegisterClientCommandsEvent event) {
        DisplayDiagnostics.register(event);
    }
}
