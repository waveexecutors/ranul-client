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
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import dev.ranul.client.module.modules.FpsBoostModule;
import dev.ranul.client.module.modules.DamageTintModule;
import dev.ranul.client.module.modules.FovChangerModule;
import dev.ranul.client.module.modules.FreelookModule;
import dev.ranul.client.module.modules.HitBoxesModule;
import dev.ranul.client.module.modules.MotionBlurModule;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class ClientEvents {
    private final Minecraft mc = Minecraft.getMinecraft();
    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent e) {
        if (e.gui instanceof GuiMainMenu) e.gui = new MainMenuGui();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ModuleManager.tick();
        EmoteManager.tick();
        dev.ranul.client.gui.Perf.tick();
        dev.ranul.client.net.RemoteManager.tick();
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
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        FreelookModule f = ModuleManager.get(FreelookModule.class);
        if (f == null) return;
        if (e.phase == TickEvent.Phase.START) f.renderStart(); else f.renderEnd();
    }

    /** Motion blur: the world is drawn, the HUD is not yet. */
    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        MotionBlurModule m = ModuleManager.get(MotionBlurModule.class);
        if (m != null) m.apply();
    }

    @SubscribeEvent
    public void onWorldLast(RenderWorldLastEvent e) {
        HitBoxesModule h = ModuleManager.get(HitBoxesModule.class);
        if (h != null) h.render(e.partialTicks);
    }

    @SubscribeEvent
    public void onBlockOverlay(RenderBlockOverlayEvent e) {
        if (e.overlayType != RenderBlockOverlayEvent.OverlayType.FIRE) return;
        FovChangerModule m = ModuleManager.get(FovChangerModule.class);
        if (m == null || !m.enabled || m.f("Fire height") > 0.999f) return;
        e.setCanceled(true);
        m.renderFire();
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        DamageTintModule dt = ModuleManager.get(DamageTintModule.class);
        if (dt != null) dt.renderTint(e.partialTicks);
        if (mc.currentScreen instanceof HudEditorGui || mc.gameSettings.showDebugInfo) return;
        ModuleManager.renderHud(e.partialTicks);
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        ZoomModule z = ModuleManager.get(ZoomModule.class);
        FovChangerModule fc = ModuleManager.get(FovChangerModule.class);
        if (fc != null) e.setFOV(fc.modify(e.getFOV(), e.block != null && e.block.getMaterial().isLiquid()));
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

    /** Another ranuL user's emote id and its time, or null when they are not emoting. */
    private float[] remoteEmote(dev.ranul.client.net.RemoteManager.Remote r) {
        if (r.emote < 0 || !dev.ranul.client.emote.Emotes.ready) return null;
        dev.ranul.client.emote.Emotes.Emote em = dev.ranul.client.emote.Emotes.get(r.emote);
        if (em == null) return null;
        float t = (System.currentTimeMillis() - r.emoteStart) / 50f;
        if (!em.looping && t > em.duration + 8) return null;
        return new float[]{r.emote, t};
    }

    private void remoteRender(RenderPlayerEvent.Pre e, dev.ranul.client.net.RemoteManager.Remote r) {
        EntityPlayer p = e.entityPlayer;
        double[] f = feet(p, e.partialRenderTick);
        CosmeticManager.useLoadout(r.cosmetics, r.cape, r.bandana);
        try {
            float[] em = remoteEmote(r);
            if (em != null) {
                dev.ranul.client.emote.EmoteManager.renderOther(p, f[0], f[1], f[2], e.partialRenderTick, (int) em[0], em[1]);
                dev.ranul.client.cosmetic.Nametag.renderFull(p, f[0], f[1], f[2], r.color, r.nametag);
                e.setCanceled(true);
            }
        } finally {
            CosmeticManager.useOwnLoadout();
        }
    }

    @SubscribeEvent
    public void onPlayerPre(RenderPlayerEvent.Pre e) {
        if (e.entityPlayer != mc.thePlayer) {
            dev.ranul.client.net.RemoteManager.Remote r = dev.ranul.client.net.RemoteManager.get(e.entityPlayer);
            if (r != null) remoteRender(e, r);
            return;
        }
        DamageTintModule dt = ModuleManager.get(DamageTintModule.class);
        if (dt != null) dt.install(e.renderer);
        if (!isWorldRender(e.entityPlayer) || !EmoteManager.active()) return;
        double[] f = feet(e.entityPlayer, e.partialRenderTick);
        EmoteManager.renderOwn(e.entityPlayer, f[0], f[1], f[2], e.partialRenderTick);
        e.setCanceled(true); // the emote skeleton replaces the vanilla model (cosmetics + nametag drawn with it)
    }

    @SubscribeEvent
    public void onPlayerPost(RenderPlayerEvent.Post e) {
        EntityPlayer p = e.entityPlayer;
        if (p != mc.thePlayer) {
            dev.ranul.client.net.RemoteManager.Remote r = dev.ranul.client.net.RemoteManager.get(p);
            if (r == null) return;
            double[] f = feet(p, e.partialRenderTick);
            if (remoteEmote(r) == null) { // emoting players already got their cosmetics with the skeleton
                CosmeticManager.useLoadout(r.cosmetics, r.cape, r.bandana);
                try { CosmeticManager.render(p, f[0], f[1], f[2], e.partialRenderTick); } finally { CosmeticManager.useOwnLoadout(); }
            }
            if (r.nametag && remoteEmote(r) == null) dev.ranul.client.cosmetic.Nametag.renderBadge(p, f[0], f[1], f[2], r.color);
            return;
        }
        if (!isWorldRender(p)) return;
        double[] f = feet(p, e.partialRenderTick);
        CosmeticManager.render(p, f[0], f[1], f[2], e.partialRenderTick);
        Nametag.renderSelf(p, f[0], f[1], f[2]);
    }

    /** FPS Boost: skip distant mobs and items entirely. */
    @SubscribeEvent
    public void onNametag(RenderLivingEvent.Specials.Pre e) {
        if (dev.ranul.client.Config.data.perfFlags.contains("tags") && mc.thePlayer != null
                && e.entity.getDistanceSqToEntity(mc.thePlayer) > 24 * 24) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onLivingPre(RenderLivingEvent.Pre e) {
        FpsBoostModule m = ModuleManager.get(FpsBoostModule.class);
        boolean cull = dev.ranul.client.Config.data.perfCull || (m != null && m.enabled);
        if (!cull || e.entity instanceof EntityPlayer || mc.thePlayer == null) return;
        if (e.entity.getDistanceSqToEntity(mc.thePlayer) > 48 * 48) e.setCanceled(true);
    }
}
