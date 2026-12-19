package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

public class ServerModule extends Module {
    public ServerModule() { super("Server", "Current server address", true, false, 0.01f, 0.44f); }
    @Override public void render(float pt) {
        textBox(mc.getCurrentServerData() != null ? mc.getCurrentServerData().serverIP : "Singleplayer");
    }
}