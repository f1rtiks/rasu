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
    /** Моделі, яким ми зсунули голову чи нахилили тулуб набік: гра цього сама не повертає. */
    private static final java.util.Set<PlayerModel<?>> BENT = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    static void bent(PlayerModel<?> m) { BENT.add(m); }

    private static float[] arms(PlayerModel<?> m) { return new float[]{m.leftArm.xRot, m.leftArm.yRot, m.leftArm.zRot, m.rightArm.xRot, m.rightArm.yRot, m.rightArm.zRot}; }

    /** Після звичайної анімації гри. */
    public static void apply(PlayerModel<?> m, LivingEntity e) {
        if (BENT.remove(m)) { m.head.z = 0; m.body.zRot = 0; m.hat.copyFrom(m.head); m.jacket.copyFrom(m.body); }
        if (Props.ALL.isEmpty() && Props.CUES.isEmpty()) return;
        float[] had = arms(m);
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        Prop gaze = Props.on(GAZE, e), carry = Props.on(CARRY, e);
        if (gaze != null) {
            float k = (float) (Math.min(1, gaze.a(pt) * 3) * gaze.shown(pt));
            m.leftArm.xRot += (-2.2f - m.leftArm.xRot) * k;
            m.leftArm.yRot += .5f * k;
            m.leftArm.zRot += -.35f * k;
        }
        if (carry != null) {
            float k = (float) carry.shown(pt);
            float step = (float) Math.sin(e.walkAnimation.position(pt) * 1.33f) * Math.min(1, e.walkAnimation.speed(pt)), lean = (.24f + .03f * step) * k;
            if (!m.crouching) {                            // легко нахилений уперед: спина рівна, таз відходить назад, ноги під вагою
                m.body.xRot = lean; m.body.y = .4f * k;
                m.head.y = .4f * k;
                m.leftLeg.z = m.rightLeg.z = 12 * (float) Math.sin(lean);
                m.leftLeg.xRot = m.leftLeg.xRot * (1 - .25f * k) - .04f * k; m.rightLeg.xRot = m.rightLeg.xRot * (1 - .25f * k) - .04f * k;
            }
            // обидві руки тримають лямки біля плечей
            m.leftArm.xRot += (-.86f - lean + .03f * step - m.leftArm.xRot) * k; m.leftArm.zRot += (.05f - m.leftArm.zRot) * k; m.leftArm.yRot += (.42f - m.leftArm.yRot) * k;
            m.rightArm.xRot += (-.86f - lean - .03f * step - m.rightArm.xRot) * k; m.rightArm.zRot += (-.05f - m.rightArm.zRot) * k; m.rightArm.yRot += (-.42f - m.rightArm.yRot) * k;
        }
        for (Prop p : Props.ALL.values()) if (p.now.entity() == e.getId()) for (Act a : Act.ALL) a.pose(p, m, pt);
        for (Prop p : Props.CUES) if (p.now.entity() == e.getId()) for (Act a : Act.ALL) a.pose(p, m, pt);
        for (Prop p : Props.CUES) if (p.now.kind() == BITE && p.now.n() == e.getId() && p.s(pt) < 1.6) {
            float k = (float) Math.sin(Math.min(1, p.s(pt) / 1.6) * Math.PI);
            m.head.xRot += .7f * k;
            m.leftArm.xRot += (-1.3f - m.leftArm.xRot) * k; m.rightArm.xRot += (-1.3f - m.rightArm.xRot) * k;
            m.leftArm.yRot += .3f * k; m.rightArm.yRot -= .3f * k;
        }
        if (!java.util.Arrays.equals(had, arms(m))) Clear.player(m);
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
        /** Порожні руки звіра — лапи з кігтями. */
        @SubscribeEvent
        static void paws(RenderHandEvent e) {
            AbstractClientPlayer me = Minecraft.getInstance().player;
            if (me == null || Props.ALL.isEmpty() || !e.getItemStack().isEmpty() || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
            double[] act = Vovkulaka.beast(me, e.getPartialTick());
            if (act == null) return;
            e.setCanceled(true);
            var ps = e.getPoseStack();
            ps.pushPose();
            ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            Vovkulaka.paws(me, act, new Pix(ps, e.getMultiBufferSource(), e.getPackedLight(), Props.time(e.getPartialTick())), e.getSwingProgress(), e.getEquipProgress(), e.getPartialTick());
            ps.popPose();
        }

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
