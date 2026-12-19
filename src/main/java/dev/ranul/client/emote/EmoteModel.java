package dev.ranul.client.emote;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.entity.Entity;

/** Player model that applies bone-based emote poses after the vanilla animation. */
/** Zeroes the main limb angles. */
final class ModelRendererReset {
    static void reset(ModelPlayer m) {
        net.minecraft.client.model.ModelRenderer[] parts = {m.bipedHead, m.bipedHeadwear, m.bipedBody, m.bipedRightArm, m.bipedLeftArm, m.bipedRightLeg, m.bipedLeftLeg};
        for (net.minecraft.client.model.ModelRenderer r : parts) { r.rotateAngleX = 0; r.rotateAngleY = 0; r.rotateAngleZ = 0; }
    }
}

public class EmoteModel extends ModelPlayer {
    /** >= 0 forces a pose (Locker preview); -1 follows the active emote, -2 does nothing. */
    public int forced = -1;
    public float forcedTime;

    public EmoteModel(boolean slim) { super(0f, slim); }

    @Override
    public void setRotationAngles(float a, float b, float c, float d, float e, float f, Entity entity) {
        if (entity != null) {
            super.setRotationAngles(a, b, c, d, e, f, entity);
        } else { // Locker dummy has no entity: idle pose by hand
            ModelRendererReset.reset(this);
            bipedRightArm.rotateAngleZ = (float) Math.cos(e * 0.09f) * 0.05f + 0.05f;
            bipedLeftArm.rotateAngleZ = -((float) Math.cos(e * 0.09f) * 0.05f + 0.05f);
            bipedRightArm.rotateAngleX = (float) Math.sin(e * 0.067f) * 0.05f;
            bipedLeftArm.rotateAngleX = -(float) Math.sin(e * 0.067f) * 0.05f;
        }
        if (forced >= 0) {
            EmoteManager.pose(this, forced, forcedTime);
        } else if (forced == -1 && EmoteManager.active()) {
            EmoteManager.pose(this, EmoteManager.current(), EmoteManager.elapsed());
        }
        ModelBase.copyModelAngles(bipedLeftLeg, bipedLeftLegwear);
        ModelBase.copyModelAngles(bipedRightLeg, bipedRightLegwear);
        ModelBase.copyModelAngles(bipedLeftArm, bipedLeftArmwear);
        ModelBase.copyModelAngles(bipedRightArm, bipedRightArmwear);
        ModelBase.copyModelAngles(bipedBody, bipedBodyWear);
    }
}
