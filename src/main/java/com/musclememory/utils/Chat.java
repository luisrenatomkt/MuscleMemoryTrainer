package com.musclememory.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;

public final class Chat {
    private Chat() {}

    public static void send(String msg) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            mc.thePlayer.addChatMessage(new ChatComponentText("\u00a76[MMT]\u00a7r " + msg));
        }
    }
}
