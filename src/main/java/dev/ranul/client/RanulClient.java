package dev.ranul.client;

import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.module.ModuleManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

@Mod(modid = RanulClient.MODID, name = "ranuL Client", version = RanulClient.VERSION,
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class RanulClient {
    public static final String MODID = "ranul";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LogManager.getLogger("ranuL");

    public static final String CATEGORY = "ranuL Client";
    public static final KeyBinding OPEN_MENU = new KeyBinding("Open Menu / HUD Editor", Keyboard.KEY_RSHIFT, CATEGORY);
    public static final KeyBinding EMOTES = new KeyBinding("Emote Wheel", Keyboard.KEY_B, CATEGORY);
    public static final KeyBinding ZOOM = new KeyBinding("Zoom", Keyboard.KEY_C, CATEGORY);
    public static final KeyBinding FREELOOK = new KeyBinding("Freelook (hold)", Keyboard.KEY_LMENU, CATEGORY);
    public static final KeyBinding SNAPLOOK = new KeyBinding("Snaplook (hold)", Keyboard.KEY_Z, CATEGORY);

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(OPEN_MENU);
        ClientRegistry.registerKeyBinding(EMOTES);
        ClientRegistry.registerKeyBinding(ZOOM);
        ClientRegistry.registerKeyBinding(FREELOOK);
        ClientRegistry.registerKeyBinding(SNAPLOOK);

        Config.load();
        ModuleManager.init();
        CosmeticManager.init();
        dev.ranul.client.emote.Emotes.loadAsync();
        dev.ranul.client.net.RemoteManager.start();
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        Display.setTitle("ranuL Client " + VERSION + " (1.8.9)");
        LOG.info("ranuL Client {} loaded", VERSION);
    }
}
