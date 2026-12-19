package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import net.minecraft.client.network.NetworkPlayerInfo;

public class PingModule extends Module {
    public PingModule() { super("Ping", "Latency to the server", true, false, 0.01f, 0.26f); }
    @Override public void render(float pt) {
        int ping = 0;
        if (mc.thePlayer != null && mc.getNetHandler() != null) {
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            if (info != null) ping = info.getResponseTime();
        }
        textBox("Ping: " + ping + " ms");
    }
}