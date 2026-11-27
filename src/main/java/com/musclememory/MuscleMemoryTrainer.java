package com.musclememory;

import com.musclememory.proxy.ClientProxy;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

@Mod(modid = MuscleMemoryTrainer.MODID, name = "Muscle Memory Trainer", version = "1.0.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]", acceptableRemoteVersions = "*")
public class MuscleMemoryTrainer {
    public static final String MODID = "musclememorytrainer";

    @Mod.Instance(MODID)
    public static MuscleMemoryTrainer instance;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        new ClientProxy().init();
    }
}
