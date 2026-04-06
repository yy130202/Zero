package net.quepierts.endfieldpanorama.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(EndfieldPanorama.MODID)
public class EndfieldPanorama {
    public static final String MODID = "endfield_panorama";

    public EndfieldPanorama() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        
        // Client-side initialization
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            modEventBus.addListener(this::clientSetup);
        });
    }
    
    private void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            EndfieldPanoramaRenderer.setup();
        });
    }
}
