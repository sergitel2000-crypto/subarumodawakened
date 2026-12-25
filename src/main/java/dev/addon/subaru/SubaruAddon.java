package dev.addon.subaru;

import com.awakenedmod.awakened.core.power.PowerRegistry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod("awakened_subaru")
public final class SubaruAddon {
    public SubaruAddon(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) ->
                event.enqueueWork(() -> PowerRegistry.register(new SubaruPower())));
    }
}
