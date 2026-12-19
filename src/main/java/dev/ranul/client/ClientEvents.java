package dev.ranul.client;

import dev.ranul.client.cosmetic.CosmeticManager;
import dev.ranul.client.cosmetic.Nametag;
import dev.ranul.client.emote.EmoteManager;
import dev.ranul.client.gui.EmoteWheelGui;
import dev.ranul.client.gui.HudEditorGui;
import dev.ranul.client.gui.MainMenuGui;
import dev.ranul.client.module.ModuleManager;
import dev.ranul.client.module.modules.CpsModule;
import dev.ranul.client.module.modules.ZoomModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import dev.ranul.client.emote.EmoteModel;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import dev.ranul.client.module.modules.ComboModule;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class ClientEvents {
    private final Minecraft mc = Minecraft.getMinecraft();
    private boolean emotePushed;
    private ModelPlayer swappedOut;
    private EmoteModel emoteDefault, emoteSlim;

    private void setModel(RenderPlayer r, Object model) {
        ReflectionHelper.setPrivateValue(RendererLivingEntity.class, r, model, "mainModel", "field_77045_g");
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent e) {
        if (e.gui instanceof GuiMainMenu) e.gui = new MainMenuGui();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ModuleManager.tick();
        EmoteManager.tick();
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (mc.currentScreen != null || mc.thePlayer == null) return;
        if (RanulClient.OPEN_MENU.isPressed()) mc.displayGuiScreen(new HudEditorGui());
        if (RanulClient.EMOTES.isPressed()) mc.displayGuiScreen(new EmoteWheelGui(null));
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        ComboModule c = ModuleManager.get(ComboModule.class);
        if (c != null && e.entityPlayer == mc.thePlayer) c.hit();
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (e.buttonstate && e.button >= 0) {
            CpsModule cps = ModuleManager.get(CpsModule.class);
            if (cps != null) cps.click(e.button);
        }
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (mc.currentScreen instanceof HudEditorGui || mc.gameSettings.showDebugInfo) return;
        ModuleManager.renderHud(e.partialTicks);
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        ZoomModule z = ModuleManager.get(ZoomModule.class);
        if (z != null && z.isZooming()) e.setFOV(e.getFOV() / 4f);
    }

    // ----- own-player rendering: emotes, cosmetics, nametag -----

    private double[] feet(EntityPlayer p, float pt) {
        RenderManager rm = mc.getRenderManager();
        return new double[]{
                p.lastTickPosX + (p.posX - p.lastTickPosX) * pt - rm.viewerPosX,
                p.lastTickPosY + (p.posY - p.lastTickPosY) * pt - rm.viewerPosY,
                p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt - rm.viewerPosZ
        };
    }

    private boolean isWorldRender(EntityPlayer p) {
        return p == mc.thePlayer && mc.currentScreen == null; // skips the inventory preview
    }

    @SubscribeEvent
    public void onPlayerPre(RenderPlayerEvent.Pre e) {
        if (!isWorldRender(e.entityPlayer) || !EmoteManager.active()) return;
        double[] f = feet(e.entityPlayer, e.partialRenderTick);
        GlStateManager.pushMatrix();
        emotePushed = true;
        EmoteManager.apply(e.entityPlayer, f[0], f[1], f[2], e.partialRenderTick);
        if (EmoteManager.isPose(EmoteManager.current()) && e.entityPlayer instanceof AbstractClientPlayer) {
            boolean slim = "slim".equals(((AbstractClientPlayer) e.entityPlayer).getSkinType());
            if (emoteDefault == null) { emoteDefault = new EmoteModel(false); emoteSlim = new EmoteModel(true); }
            swappedOut = e.renderer.getMainModel();
            setModel(e.renderer, slim ? emoteSlim : emoteDefault);
        }
    }

    @SubscribeEvent
    public void onPlayerPost(RenderPlayerEvent.Post e) {
        EntityPlayer p = e.entityPlayer;
        if (swappedOut != null) { setModel(e.renderer, swappedOut); swappedOut = null; }
        if (!isWorldRender(p) && !emotePushed) return;
        double[] f = feet(p, e.partialRenderTick);
        if (isWorldRender(p)) CosmeticManager.render(p, f[0], f[1], f[2], e.partialRenderTick);
        if (emotePushed) {
            GlStateManager.popMatrix();
            emotePushed = false;
        }
        if (isWorldRender(p)) Nametag.renderSelf(p, f[0], f[1], f[2]);
    }
}
