package dev.ranul.client.emote;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.entity.Entity;

/** Player model that applies bone-based emote poses after the vanilla animation. */
public class EmoteModel extends ModelPlayer {
    /** >= 0 forces a pose (Locker preview); -1 follows the active emote, -2 does nothing. */
    public int forced = -1;
    public float forcedTime;

    public EmoteModel(boolean slim) { super(0f, slim); }

    @Override
    public void setRotationAngles(float a, float b, float c, float d, float e, float f, Entity entity) {
        super.setRotationAngles(a, b, c, d, e, f, entity);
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
