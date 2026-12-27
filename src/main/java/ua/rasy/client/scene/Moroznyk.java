package ua.rasy.client.scene;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import ua.rasy.Rasy;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Морозника: замерзле багаття, крижане серце, хурделиця, вогняні джерела. */
final class Moroznyk extends Act {
    /** Сила хурделиці довкола гравця. */
    private static float storm;

    @Override int lasts(int k) { return switch (k) { case FREEZE -> 40; case SHATTER -> 44; default -> 0; }; }

    @Override
    void cue(Prop p) {
        if (p.now.kind() == FREEZE) { Kit.sound(p.now.at(), SoundEvents.GLASS_BREAK, 1.2, 1.5); Kit.sound(p.now.at(), SoundEvents.PLAYER_HURT_FREEZE, 1.4, .8); Edge.glow(0x9fdcff, 1); }
        if (p.now.kind() == SHATTER) { Kit.sound(p.now.at(), SoundEvents.TNT_PRIMED, 1.6, 1.2); Edge.glow(0xff5a1a, 1); Edge.shake(.35); }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case HEART -> {
                if (!p.mine()) break;
                Edge.glow(p.now.b() > 0 ? 0xffb060 : 0x9fdcff, p.now.b() > 0 ? .25 + .6 * (1 - p.a) : .3);
                int every = (int) (6 + 34 * p.a);                    // що ближче кінець, то частіше капає
                if (p.now.b() > 0 && p.life % every == 0) Kit.sound(p.at(1), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 1 + (1 - p.a) * .5);
                Vec3 at = p.at(1);
                if (p.now.b() > 0 && (p.last == null || p.last.distanceToSqr(at) > 2.4)) { p.last = at; p.steps.addLast(new double[]{at.x, at.y, at.z, p.life}); }
                while (!p.steps.isEmpty() && p.life - p.steps.peekFirst()[3] > 200) p.steps.removeFirst();
            }
            case SNOW -> { if (p.mine()) { storm += (p.now.a() - storm) * .06f; Edge.glow(0xf4fbff, storm); if (p.life % 38 == 0 && storm > .2) Kit.sound(p.at(1), SoundEvents.ELYTRA_FLYING, storm * .5, .7); } }
            case GLARE -> {
                Vec3 at = p.at(1);
                if (storm > .4 && (p.last == null || p.last.distanceToSqr(at) > 4)) { p.last = at; p.steps.addLast(new double[]{at.x, at.y, at.z, p.life}); Kit.sound(at, SoundEvents.RAVAGER_STEP, 2.2, .6); }
                while (!p.steps.isEmpty() && p.life - p.steps.peekFirst()[3] > 40) p.steps.removeFirst();
            }
            case GEYSER -> { if (p.a < .5 && p.life % 60 == p.now.n() * 11 % 60) Kit.sound(p.now.at(), SoundEvents.FIRE_AMBIENT, 1.6, 1.5 - .22 * p.now.n()); }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        switch (p.now.kind()) {
            case FROST -> frost(p, x, pt);
            case HEART -> puddles(p, x, pt);
            case SNOW -> { if (p.mine()) snow(p, x); }
            case GLARE -> glare(p, x, pt);
            case GEYSER -> geyser(p, x, pt);
            case FREEZE -> { double q = cl(s / 1.6); Kit.burst(x, "#e8f8ff", 40, 56, q, 14, 4); x.glow("#9fdcff", 0, 14, 0, 160 * q, 1 - q); }
            case SHATTER -> {
                double q = cl((s - .5) / 1.6);
                if (s < .5) { x.glow("#ffe07a", 0, 10, 0, 120, 1 - Math.abs(s * 4 - 1)); return; }
                for (int i = 0; i < 26; i++) {
                    double a = rnd(i, 1) * 6.283, r = q * (30 + rnd(i, 2) * 50), y = 10 + rnd(i, 3) * 50 + q * 40 - q * q * 90;
                    if (y > 0) { x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i + s * 6).rx(s * 5 + i); x.box(m("ice").fade(.9 - q * .6), 0, 0, 0, 4 + rnd(i, 4) * 5, 4 + rnd(i, 5) * 6, 3); x.out(); }
                }
                x.glow("#ff7a1a", 0, 24, 0, 150, 1 - q);
            }
            default -> { }
        }
    }

    // ── I. багаття ─────────────────────────────────────────────────────────

    /** Навколо живого багаття бліда межа, далі якої не можна; замерзле цвіте крижаною квіткою, й іній повзе до самої межі. */
    private static void frost(Prop p, Pix x, float pt) {
        double k = p.a(pt), here = p.shown(pt), reach = 126 * k;
        if (k < .98) for (int i = 0; i < 40; i++) {                   // межа 8 блоків
            double a = i / 40.0 * 6.283, gx = Math.cos(a) * 128, gz = Math.sin(a) * 128, y = Kit.ground(p.now.at(), gx, gz);
            if (Double.isNaN(y)) continue;
            x.in(gx, y + .1, gz).ry(-a); x.box(lit(i % 2 == 0 ? "#ff9a4a" : "#dff2ff").fade(.7 * here * (1 - k) * (.7 + x.sn(3, .3, i))), 0, 0, 0, 3, .4, 14); x.out();
        }
        if (k > .02) for (int i = -7; i <= 7; i++) for (int j = -7; j <= 7; j++) {
            double gx = i * 16, gz = j * 16, d = Math.hypot(gx, gz);
            if (d > reach) continue;
            double y = Kit.ground(p.now.at(), gx, gz);
            if (!Double.isNaN(y)) x.box(m("snow").fade(.86 * cl((reach - d) / 24)), gx, y + .15, gz, 16, .3, 16);
        }
        if (k < .05) return;
        x.in(0, 4, 0).size(Math.max(.01, ez(k)));
        for (int i = 0; i < 6; i++) { x.in(0, 0, 0).ry(i * 1.05).in(0, 0, 2).rx(.55); x.box(m("ice").fade(.85), 0, 0, 0, 5, 17, 3); x.box("snow", 0, 16, 0, 3, 4, 2); x.out(); x.out(); }
        x.box(m("blue").fade(.8), 0, 0, 0, 5, 22, 5);
        x.box(lit("#ff8a3a"), 0, 8, 0, 2, 4 + x.sn(5, 1), 2);          // усередині ще жевріє іскра
        x.out();
        x.glow("#ff8a3a", 0, 14, 0, 30, k * (.5 + x.sn(3, .25)));
        x.glow("#9fdcff", 0, 14, 0, 80, k * .5);
        for (int i = 0; i < 16; i++) { double q = x.loop(i, .2); x.spark("#ffffff", (rnd(i, 1) - .5) * 60, 50 - q * 50, (rnd(i, 2) - .5) * 60, 2 * k); }
    }

    // ── II. крижане серце ──────────────────────────────────────────────────

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() != HEART) return;
        double q = p.a(pt), k = p.shown(pt);
        Pix x = b.torso();
        x.in(0, 4, 8).size(Math.max(.01, k));
        double[][] shard = {{0, -4, 0, 8, 9, 8}, {3, -2, 1, 5, 8, 5}, {-3, -2, 1, 5, 7, 5}, {0, 2, -1, 5, 7, 5}, {2, -5, 2, 4, 5, 4}, {-2, -5, 2, 4, 5, 4}, {0, -7, 1, 3, 5, 3}};
        for (int i = 0; i < shard.length; i++) {
            double g = cl(q * 1.6 - i * .1);
            if (g <= .02) continue;
            double[] a = shard[i];
            x.in(a[0], a[1], a[2]).ry(i * .4).size(g); x.box(m("ice").fade(.72), 0, 0, 0, a[3], a[4], a[5]); x.out();
        }
        double pulse = Math.max(0, Math.sin(x.t * (3 + q * 3))) * .25 + 1;
        x.box(lit("#3ad0ff"), 0, -.5, .5, 4 * pulse, 4 * pulse, 4 * pulse);
        x.glow("#5ad8ff", 0, 2, 2, 40, .4 + q * .4);
        if (p.now.b() > 0) for (int i = 0; i < 4 + 14 * (1 - q); i++) { double u = x.loop(i, 1.4); x.spark("#8fd4ff", (rnd(i, 1) - .5) * 9, -4 - u * 18, (rnd(i, 2) - .5) * 5, 1.8); }
        x.out(); x.out();
    }

    @Override
    void pose(Prop p, PlayerModel<?> m, float pt) {
        if (p.now.kind() != HEART) return;
        float k = (float) p.shown(pt);
        m.leftArm.xRot += (-1.1f - m.leftArm.xRot) * k; m.rightArm.xRot += (-1.1f - m.rightArm.xRot) * k; m.leftArm.yRot += .4f * k; m.rightArm.yRot -= .4f * k;
    }

    private static void puddles(Prop p, Pix x, float pt) {
        Vec3 at = p.at(pt);
        for (double[] s : p.steps) {
            double old = (p.life + pt - s[3]) / 200;
            x.box(m("#6ab0ea").fade(.6 * (1 - old)), (s[0] - at.x) * 16, (s[1] - at.y) * 16 + .2, (s[2] - at.z) * 16, 9 * (1 - old * .5), .3, 8 * (1 - old * .5));
        }
    }

    // ── III. хурделиця ─────────────────────────────────────────────────────

    private static void snow(Prop p, Pix x) {
        double a = Math.toRadians(p.now.yaw()), dx = -Math.sin(a), dz = Math.cos(a), k = storm;
        double wall = (1 - cl(k * 1.4)) * 900;                      // стіну видно заздалегідь
        if (k > .02 && k < .8) for (int i = -6; i <= 6; i++) for (int j = 0; j < 3; j++) x.box(m("#e8f2fa").fade(.45), -dx * (200 + wall) - dz * i * 90, j * 90 - 20, -dz * (200 + wall) + dx * i * 90, 100, 100, 100);
        for (int i = 0; i < 220 * k; i++) {
            double q = x.loop(i, 1.1), along = (q - .5) * 300, across = (rnd(i, 1) - .5) * 260;
            x.spark("#ffffff", dx * along - dz * across, ((rnd(i, 2) - x.t * .3) % 1 + 1) % 1 * 110, dz * along + dx * across, 3);
        }
    }

    /** Очі боса й свіжі сліди видно крізь сніг. */
    private static void glare(Prop p, Pix x, float pt) {
        if (storm < .05 || !(p.entity() instanceof LivingEntity m)) return;
        Vec3 at = p.at(pt);
        for (double[] s : p.steps) { double old = (p.life + pt - s[3]) / 40; x.box(lit("#8fe4ff").fade(1 - old), (s[0] - at.x) * 16, (s[1] - at.y) * 16 + .3, (s[2] - at.z) * 16, 14, .6, 16); }
        x.ry(Kit.body(m, pt));
        double y = m.getEyeHeight() * 16, w = m.getBbWidth() * 16;
        for (int e = -1; e <= 1; e += 2) { x.box(lit("#5ad8ff"), e * w * .14, y, w * .5 + 3, w * .11, w * .07, 1); x.glow("#5ad8ff", e * w * .14, y + 1, w * .5 + 5, w * .8, storm); }
    }

    // ── IV. джерела ────────────────────────────────────────────────────────

    /** Висота стовпа — черговість. Жила в землі веде до наступного джерела. */
    private static void geyser(Prop p, Pix x, float pt) {
        double ice = p.a(pt), k = p.shown(pt), hot = 1 - ice;
        int n = p.now.n() + 1, parts = n * 3;
        for (int i = 0; i < 4; i++) { x.in(0, 0, 0).ry(i * 1.571); x.box("black", 0, 0, 10, 24, 5, 5); x.box("magma", 4 - i * 2, 4.6, 10, 5, .8, 4); x.out(); }
        x.box(lit(ice > .5 ? "#bfe8ff" : "#ff8a1a"), 0, 1, 0, 15, 1.5, 15);
        for (int i = 0; i < parts; i++) {
            double w = 10 - i * 5.0 / parts, breathe = 1 + Math.sin(x.t * 9 + i) * .13 * hot, sway = Math.sin(x.t * 5 + i) * 1.4 * hot;
            if (hot > .02 || ice > .5) x.box(lit(i % 2 == 0 ? "#ff7a1a" : "#ffc23a").fade(ice > .5 ? .75 : 1), sway, 2 + i * 8 * k, 0, w * breathe, 8 * k, w * breathe);
            if (ice * parts > i) x.box(m("ice").fade(.72), 0, 2 + i * 8, 0, w + 6, 8, w + 6);
        }
        x.glow(ice > .5 ? "#7fd0ff" : "#ff7a1a", 0, 6 + parts * 4, 0, 60 + parts * 8, ice > .5 ? .3 : .75 * k);
        for (int i = 0; i < 6 + parts * 2; i++) { double q = x.loop(i, .6); x.spark(ice > .5 ? "#e8f8ff" : "#ffb03a", (rnd(i, 1) - .5) * 18, q * (parts * 8 + 20), (rnd(i, 2) - .5) * 18, 2.4 * (1 - q)); }
        double far = p.now.b() * 16;
        if (far <= 0) return;
        double a = Math.toRadians(p.now.yaw()), dx = -Math.sin(a), dz = Math.cos(a);
        for (int i = 2; i * 9 < far - 14; i++) {
            double d = i * 9, gx = dx * d + (i % 2 * 4 - 2) * dz, gz = dz * d - (i % 2 * 4 - 2) * dx, y = Kit.ground(p.now.at(), gx, gz);
            if (Double.isNaN(y)) continue;
            boolean run = (x.t * 60 - d) % 160 > 0 && (x.t * 60 - d) % 160 < 18;
            x.box(run && ice < .5 ? lit("#ffe07a") : ice > .5 ? m("basalt") : lit("magma"), gx, y + .1, gz, 7, .7, 6);
        }
    }

    /** Густий туман без шейдерів: у хурделиці видно на кілька блоків. */
    @EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
    static final class Fog {
        private static boolean on() {
            var me = Minecraft.getInstance().player;
            if (me == null || Props.on(SNOW, me) == null) { storm *= .97f; }
            return storm > .03;
        }

        @SubscribeEvent
        static void thick(ViewportEvent.RenderFog e) {
            if (!on()) return;
            e.setNearPlaneDistance(net.minecraft.util.Mth.lerp(storm, Math.min(40, e.getNearPlaneDistance()), 1));
            e.setFarPlaneDistance(net.minecraft.util.Mth.lerp((float) Math.sqrt(storm), Math.min(110, e.getFarPlaneDistance()), 9));
            e.setFogShape(FogShape.SPHERE);
            e.setCanceled(true);
        }

        @SubscribeEvent
        static void pale(ViewportEvent.ComputeFogColor e) {
            if (storm < .03) return;
            e.setRed(e.getRed() + (.8f - e.getRed()) * storm); e.setGreen(e.getGreen() + (.87f - e.getGreen()) * storm); e.setBlue(e.getBlue() + (.92f - e.getBlue()) * storm);
        }
    }
}
