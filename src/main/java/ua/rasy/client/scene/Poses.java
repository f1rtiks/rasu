package ua.rasy.client.scene;

import net.minecraft.client.*;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import ua.rasy.Rasy;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;

/** Пози гравця у квестах: рука затуляє очі від сонця, спина гнеться під домовиною, Упир нахиляється до шиї. */
public final class Poses {
    /** Після звичайної анімації гри. */
    public static void apply(PlayerModel<?> m, LivingEntity e) {
        if (Props.ALL.isEmpty() && Props.CUES.isEmpty()) return;
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        Prop gaze = Props.on(GAZE, e), carry = Props.on(CARRY, e);
        if (gaze != null) {
            float k = (float) (Math.min(1, gaze.a(pt) * 3) * gaze.shown(pt));
            m.leftArm.xRot += (-2.2f - m.leftArm.xRot) * k;
            m.leftArm.yRot += .5f * k;
            m.leftArm.zRot += -.35f * k;
        }
        if (carry != null) {
            float k = (float) carry.shown(pt) * .8f;
            if (!m.crouching) {                            // згорблений: наче присів наполовину
                m.body.xRot = .5f * k; m.body.y = 3.2f * k;
                m.head.y = 4.2f * k;
                m.leftArm.y = 2 + 3.2f * k; m.rightArm.y = 2 + 3.2f * k;
                m.leftLeg.z = 4 * k; m.rightLeg.z = 4 * k; m.leftLeg.y = 12 + .2f * k; m.rightLeg.y = 12 + .2f * k;
            }
            m.leftArm.xRot += (-1 - m.leftArm.xRot) * k; m.leftArm.zRot += .35f * k;
            m.rightArm.xRot += (-1 - m.rightArm.xRot) * k; m.rightArm.zRot -= .35f * k;
        }
        for (Prop p : Props.ALL.values()) if (p.now.entity() == e.getId()) for (Act a : Act.ALL) a.pose(p, m, pt);
        for (Prop p : Props.CUES) if (p.now.entity() == e.getId()) for (Act a : Act.ALL) a.pose(p, m, pt);
        for (Prop p : Props.CUES) if (p.now.kind() == BITE && p.now.n() == e.getId() && p.s(pt) < 1.6) {
            float k = (float) Math.sin(Math.min(1, p.s(pt) / 1.6) * Math.PI);
            m.head.xRot += .7f * k;
            m.leftArm.xRot += (-1.3f - m.leftArm.xRot) * k; m.rightArm.xRot += (-1.3f - m.rightArm.xRot) * k;
            m.leftArm.yRot += .3f * k; m.rightArm.yRot -= .3f * k;
        }
        m.leftPants.copyFrom(m.leftLeg); m.rightPants.copyFrom(m.rightLeg);
        m.leftSleeve.copyFrom(m.leftArm); m.rightSleeve.copyFrom(m.rightArm);
        m.jacket.copyFrom(m.body); m.hat.copyFrom(m.head);
    }

    @EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent
        static void layers(EntityRenderersEvent.AddLayers e) {
            for (PlayerSkin.Model s : e.getSkins()) if (e.getSkin(s) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer r) { r.addLayer(new Upyr.Worn(r)); r.addLayer(new Act.Gear(r)); }
        }
    }

    @EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
    static final class Hand {
        /** Від першої особи рука теж тягнеться затулити сонце. */
        @SubscribeEvent
        static void raise(RenderHandEvent e) {
            AbstractClientPlayer me = Minecraft.getInstance().player;
            Prop p = me == null ? null : Props.on(GAZE, me);
            if (p == null || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
            double k = p.a(e.getPartialTick()) * p.shown(e.getPartialTick());
            e.getPoseStack().translate(-.25 * k, .35 * k, 0);
            e.getPoseStack().mulPose(new org.joml.Quaternionf().rotationZ((float) (.5 * k)).rotateX((float) (.25 * k)));
        }
    }

    private Poses() {}
}
