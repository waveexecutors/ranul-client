package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import java.text.SimpleDateFormat;
import java.util.Date;

public class ClockModule extends Module {
    private final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm:ss");
    public ClockModule() { super("Clock", "Your local time", true, false, 0.01f, 0.38f); }
    @Override public void render(float pt) { textBox(fmt.format(new Date())); }
}