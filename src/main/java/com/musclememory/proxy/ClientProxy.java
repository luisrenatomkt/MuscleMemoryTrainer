package com.musclememory.proxy;

import com.musclememory.events.FmlEvents;
import com.musclememory.events.ForgeEvents;
import com.musclememory.events.Keys;
import com.musclememory.events.MmtCommand;
import com.musclememory.storage.DataStore;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;

public class ClientProxy {
    public void init() {
        DataStore.get().load(Minecraft.getMinecraft().mcDataDir);
        Keys.register();
        FMLCommonHandler.instance().bus().register(new FmlEvents());
        MinecraftForge.EVENT_BUS.register(new ForgeEvents());
        ClientCommandHandler.instance.registerCommand(new MmtCommand());
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            public void run() { DataStore.get().flushAndShutdown(); }
        }, "MMT-Shutdown"));
    }
}
