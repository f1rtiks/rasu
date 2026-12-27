package ua.rasy.client.scene;

import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import ua.rasy.client.scene.Props.Prop;
import ua.rasy.mavka.*;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Мавки: живий паросток, дух у дерев'яній масці, олень-дух, священне дерево з обличчям і Дерево світу. */
final class Mavka {
    private static final String[] SEASON = {"#ff9ad0", "#8ee04a", "#ffc53a", "#dff4ff"};
    private static final double[][] SIDES = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    static void cue(Prop p) {
        if (p.now.kind() == BLOOM && near(p, 40)) Edge.shake(.12);
    }

    private static boolean near(Prop p, double d) { return Minecraft.getInstance().player.distanceToSqr(p.now.at()) < d * d; }

    static void tick(Prop p) {
        Minecraft mc = Minecraft.getInstance();
        switch (p.now.kind()) {
            case SPROUT -> {                                   // паросток дивиться на найближчого ворога
                Vec3 at = p.now.at();
                Mob foe = mc.level.getNearestEntity(mc.level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(14), e -> e instanceof Enemy), net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight(), null, at.x, at.y, at.z);
                double to = foe == null ? Math.sin(p.life * .04) * .5 : Math.atan2(foe.getX() - at.x, foe.getZ() - at.z);
                p.look += Mth.wrapDegrees((float) Math.toDegrees(to - p.look)) * Math.PI / 180 * .2;
            }
            case GROW -> { if (p.gone < 0 && near(p, 48)) { Edge.shake(p.now.n() == 0 ? .2 : .3); if (p.life % 8 == 0) mc.level.playLocalSound(p.now.at().x, p.now.at().y + 2, p.now.at().z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.4f, .5f + p.age / 200f, false); } }
            case DEER -> {
                Entity e = p.entity();
                if (e == null) return;
                p.look = Mth.clamp(p.look + (p.now.n() < 0 ? .04 : -.06), 0, 1);
                while (!p.steps.isEmpty() && p.life - p.steps.peekFirst()[3] > 100) p.steps.pollFirst();
                if (p.last != null && p.last.distanceToSqr(e.position()) < .3 || !e.onGround()) return;
                p.last = e.position();
                p.steps.add(new double[]{e.getX(), e.getY(), e.getZ(), p.life});
                if (p.steps.size() > 80) p.steps.pollFirst();
                mc.level.playLocalSound(e.getX(), e.getY(), e.getZ(), SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.NEUTRAL, .5f, 1.5f + e.level().random.nextFloat() * .3f, false);
            }
            default -> { }
        }
    }

    static void draw(Prop p, Pix x, float pt) {
        switch (p.now.kind()) {
            case SPROUT -> sprout(p, x, pt);
            case EYES -> { if (p.entity() instanceof LivingEntity e && e.isAlive()) eyes(x, e, pt, "#9dff5a", p.shown(pt)); }
            case SONG -> song(p, x, pt);
            case DEER -> grass(p, x, pt);
            case FACE -> face(p, x, pt);
            case GROW -> grow(p.now.n(), p.now.at(), x, p.s(pt) / Math.max(.1, p.now.b()), false);
            case SINK -> grow(p.now.n(), p.now.at(), x, 1 - p.s(pt) / 2.4, true);
            case VEINS -> veins(p, x, pt);
            case PETAL -> {
                double s = p.s(pt);
                x.in(6 + s * 9, Math.max(.5, 20 - s * 12), 5 + Math.sin(s * 5) * 4).ry(s * 4).rx(Math.sin(s * 6) * .6); x.box("#e79ac0", 0, 0, 0, 4, 1, 6); x.out();
            }
            case BLOOM -> { double s = p.s(pt) / 1.5; for (int i = 0; i < 40; i++) { double a = rnd(i, 1) * 6.283, d = 26 * Math.sqrt(s) * (.4 + rnd(i, 2)); x.spark(i % 3 == 0 ? "#ffe08a" : i % 3 == 1 ? "#8fd45a" : "#ffb0dc", Math.cos(a) * d, 6 + 40 * s * rnd(i, 3) - 20 * s * s, Math.sin(a) * d, 3 * (1 - s)); } }
            case STEAM -> { double s = p.s(pt) / 1.2; for (int i = 0; i < 22; i++) x.spark("#e8f4f8", (rnd(i, 1) - .5) * 20, 4 + rnd(i, 2) * 8 + s * 28 * (.5 + rnd(i, 3)), (rnd(i, 4) - .5) * 20, 4 * (1 - s)); }
            case FALL -> {
                double s = p.s(pt), y = -s * s * 78;
                Vec3 at = p.now.at();
                BlockPos g = Minecraft.getInstance().level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at));
                if (at.y * 16 + y < g.getY() * 16) { for (int i = 0; i < 14; i++) x.spark("#3a2f28", (rnd(i, 1) - .5) * 30, (g.getY() - at.y) * 16 + rnd(i, 2) * 8, (rnd(i, 3) - .5) * 30, 3); return; }
                x.in(0, 8 + y, 0).rz(s * 2.4).rx(s * 1.7); x.box("#2a2422", 0, -6, 0, 12, 12, 12); x.box("#1a1412", 0, -2, 0, 22, 3, 3); x.out();
                for (int i = 0; i < 10; i++) x.spark(i % 2 == 0 ? "#ff7a1a" : "#5a4a40", (rnd(i, 1) - .5) * 12, 8 + y + rnd(i, 2) * 30 * s, (rnd(i, 3) - .5) * 12, 2);
            }
            case GIFT -> {
                double s = p.s(pt), in = ez(s / 1.6), go = ez((s - 2) / 1.4);
                x.in(0, 14 + go * 60, 0).ry(x.t * 1.5 * go);
                spirit(x, 1, 1 - go);
                double a = s * 6;                              // дар кружляє довкола й вплітається в маску
                x.item(gift(p.now.n()), Math.cos(a) * 20 * (1 - in), 2 + 7 * in, Math.sin(a) * 20 * (1 - in) + 9 * in, 11 - 5 * in, null);
                x.out();
                if (s > 1.6) for (int i = 0; i < 40; i++) { double q = cl((s - 1.6) / 1.2), b = rnd(i, 1) * 6.283, h = rnd(i, 2) * 2 - 1; x.spark("#b8fff0", Math.cos(b) * 46 * q, 14 + h * 40 * q, Math.sin(b) * 46 * q, 3 * (1 - q)); }
            }
            default -> { }
        }
    }

    // ── паросток ───────────────────────────────────────────────────────────

    private static void sprout(Prop p, Pix x, float pt) {
        double g0 = p.a(pt), g = .4 + 1.1 * g0, hp = p.b(pt), k = p.shown(pt), hit = Math.abs(p.now.b() - p.b) > .01 ? Math.sin(x.t * 30) * .25 : 0;
        boolean scared = false;
        for (Mob e : Minecraft.getInstance().level.getEntitiesOfClass(Mob.class, new AABB(p.now.at(), p.now.at()).inflate(3.5), e -> e instanceof Enemy)) scared |= e.isAlive();
        int lives = hp > .67 ? 3 : hp > .34 ? 2 : 1;
        // коло з коренів: скільки ще рости
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0 * 6.283;
            boolean on = i / 16.0 < g0;
            x.in(Math.cos(a) * 20, 0, Math.sin(a) * 20).ry(-a); x.box(on ? lit("#b8ff5a") : m("moss"), 0, 0, 0, 4, (on ? 3.4 : 2.2) * k, 6); x.out();
        }
        x.in(0, 0, 0).rz(x.sn(1.6, .05) + hit).size(Math.max(.01, k));
        x.box("#6aa84a", 0, 0, 0, 2.4, 20 * g, 2.4);
        for (int i = 0; i < 2; i++) { double q = cl(g0 * 3 - i); x.in(0, 6 + i * 7 * g, 0).ry(i * 3.14 + .6).rz(-.4 - .3 * q); x.box("#7cc84a", 0, 0, 4 * q, 3.4 * q, 1, 8 * q); x.out(); }
        x.in(0, 20 * g, 0).ry(Mth.lerp(pt, p.plook, p.look)).rx(scared ? .25 : x.sn(1.1, .06)).size(.6 + g * .6);
        x.box("#8fd45a", 0, 0, 0, 6, 6, 6);
        double blink = x.t % 4 < .15 ? .2 : 1;
        for (int e = -1; e <= 1; e += 2) x.box(m("#1d2a12"), 1.3 * e, 2.4 + (scared ? .3 : 0), 3, 1, 1.6 * blink * (scared ? 1.4 : 1), .5);
        x.box(m("#1d2a12"), 0, 1.1, 3, scared ? 1 : 1.8, scared ? 1 : .5, .5);
        for (int i = 0; i < 5; i++) {                          // три пелюстки — три життя, решта листя
            boolean petal = i < 3;
            if (petal && i >= lives) continue;
            double open = scared ? -1.15 : -1.1 + 1.2 * Math.min(1, g0 * 1.6 + .25);
            x.in(0, 4.5, 0).ry((petal ? i * 2.094 : 1.05 + (i - 3) * 3.14) + 3.14).rx(open).in(0, 0, 2);
            x.box(petal ? "#e79ac0" : "#7cc84a", 0, 0, 4, 4, 1, 8); if (petal) x.box("#ffd0e4", 0, .4, 5, 2, 1, 5);
            x.out(); x.out();
        }
        x.out(); x.out();
        x.glow("#9dff6a", 0, 20 * g, 0, 60, (.2 + .5 * g0) * k);
        for (int i = 0; i < 10; i++) { double q = x.loop(i, .25), a = rnd(i, 1) * 6.283 + q * 2; x.spark("#d8ff9a", Math.cos(a) * 14, q * 34, Math.sin(a) * 14, 1.3 * (1 - q)); }
    }

    /** Вогники в очах: видно, кому потрібен не гравець. */
    static void eyes(Pix x, LivingEntity e, float pt, String c, double k) {
        boolean spider = e instanceof net.minecraft.world.entity.monster.Spider, nose = e instanceof net.minecraft.world.entity.npc.AbstractVillager;
        double y = e.getEyeHeight() * 16 + (spider ? -1 : 0), z = spider ? 11.5 : 4.2, w = spider ? 2.4 : 2;
        x.in(0, y, 0).ry(Math.toRadians(-Mth.rotLerp(pt, e.yHeadRotO, e.getYHeadRot())));
        if (!spider) x.in(0, -3, 0).rx(Math.toRadians(Mth.lerp(pt, e.xRotO, e.getXRot()))).in(0, 3, 0);
        for (int i = -1; i <= 1; i += 2) { x.box(lit(c), w * i, nose ? -.4 : -.9, z, 1.9, 1.3, .3 * k); x.glow(c, w * i, 0, z + .5, 7, .8 * k); }
        if (!spider) { x.out(); x.out(); }
        x.out();
    }

    // ── пісня й дух ────────────────────────────────────────────────────────

    /** Ноти вилітають від гравця в бік духа й гаснуть. */
    private static void song(Prop p, Pix x, float pt) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 me = mc.player.getPosition(pt), d = p.now.at().subtract(me).multiply(1, 0, 1), o = me.subtract(p.now.at());
        double len = d.length(), k = p.shown(pt);
        if (len < 6) return;
        d = d.scale(1 / len);
        String[] c = {"#ffd1ec", "#b8fff0", "#ffe08a"};
        for (int i = 0; i < 9; i++) {
            double q = (x.t * .28 + i / 9.0) % 1, r = 16 + q * Math.min(150, len * 16 - 20), side = Math.sin(q * 9 + i) * 9;
            x.in(o.x * 16 + d.x * r - d.z * side, o.y * 16 + 20 + q * 26 + Math.cos(q * 7 + i) * 5, o.z * 16 + d.z * r + d.x * side).ry(Math.atan2(-d.x, -d.z)).rz(Math.sin(q * 12) * .3).size(1.5 * Math.sin(q * 3.14) * k + .01);
            Mat m = lit(c[i % 3]);
            x.box(m, -1.2, 0, 0, 2.6, 2, 1); x.box(m, 0, 1, 0, .8, 6, .8); x.box(m, 1.2, 6, 0, 2.6, 1.2, .8);
            x.out();
        }
    }

    static ItemStack gift(int n) { return new ItemStack(MavkaQuests.GIFTS.get(Mth.clamp(n, 0, MavkaQuests.GIFTS.size() - 1))); }

    /** Клубок світла з маскою. mood: -1 сумна, 0 цікава, 1 весела. */
    private static void spirit(Pix x, double mood, double k) {
        if (k <= 0) return;
        x.in(0, 0, 0).size(k);
        x.box(lit("#a8fff0").fade(.55), 0, -6, 0, 12, 12, 12); x.box(lit("#e6fffa").fade(.8), 0, -3, 0, 6, 6, 6);
        x.box("plank", 0, -6, 7, 10, 12, 1.6); x.box("log", 0, 5, 7, 12, 2, 2);
        for (int e = -1; e <= 1; e += 2) {
            x.box("#1b1208", 2.2 * e, .4, 7.6, 2, 2.4 - Math.abs(mood) * .7, .8); x.in(2.2 * e, 3.4, 7.8).rz(e * -mood * .3 - e * .1); x.box("log", 0, 0, 0, 3, .9, .8); x.out();
            x.box("#1b1208", 3 * e, -3.6 + mood * .9, 7.6, 1.6, 1.2, .8);
            x.in(5.5 * e, 6, 7).rz(-e * .5); x.box("log", 0, 0, 0, 1.4, 7, 1.4); x.box("moss", 0, 6, 0, 3, 3, 3); x.out();
            x.box(lit("#8fdcc8").fade(.6), 8 * e, -2, 0, 2, 5 + x.sn(3, 1.5, e), 5);
        }
        x.box("#1b1208", 0, -3.6 - mood * .4, 7.6, 4.6, 1.2, .8);
        x.glow("#8affe4", 0, 0, 0, 64, .8);
        x.out();
        for (int i = 0; i < 12; i++) { double a = x.t * 1.4 + i * .52, d = 13 + x.sn(1.7, 3, i); x.spark("#c8fff4", Math.cos(a) * d * k, Math.sin(a * 1.7 + i) * 9 * k, Math.sin(a) * d * k, 1.3 * k); }
    }

    static void wisp(Prop p, Pix x, float pt) {
        double k = p.shown(pt);
        Minecraft mc = Minecraft.getInstance();
        Vec3 d = mc.gameRenderer.getMainCamera().getPosition().subtract(p.at(pt));
        x.in(0, 22 + x.sn(2, 2.5), 0).ry(Math.atan2(d.x, d.z) + x.sn(.7, .15)).size(1.25);
        spirit(x, p.a(pt), k);
        if (p.now.n() >= 0) {                                  // бульбашка із силуетом того, що дух хоче
            x.in(0, 14, 2).size(k);
            x.box("#e8f4e0", 0, 0, 0, 20, 20, 1); x.box("#cfe3c2", 0, -1.4, 0, 16, 23, .9); x.box("#e8f4e0", 0, -4, 0, 3, 3, 1);
            x.in(0, 10, 2.4).ry(x.sn(1.2, .7)); x.item(gift(p.now.n()), 0, 0, 0, 15, "#1d4a34"); x.out();
            x.out();
        }
        x.out();
    }

    // ── олень ──────────────────────────────────────────────────────────────

    static void deer(Prop p, LivingEntity m, Pix x, float pt) {
        double k = p.shown(pt), fear = p.b(pt), hurt = 1 - p.a(pt), lie = ez(Mth.lerp(pt, p.plook, p.look));
        int stage = Math.abs(p.now.n());
        boolean sleep = p.now.n() < 0;
        double alpha = k * (fear > .3 ? .2 + .3 * Math.abs(Math.sin(x.t * 14)) : .6) * (m.hurtTime > 0 ? .7 : 1);
        Mat body = lit("#bff5ff").fade(alpha * .85), dark = lit("#8fdcf0").fade(alpha), horn = lit("#e8d9b0").fade(Math.min(1, alpha * 1.6));
        float walk = m.walkAnimation.position(pt), speed = Math.min(1, m.walkAnimation.speed(pt));
        double h = 16 - lie * 12;
        x.in(0, 0, 0).ry(Math.toRadians(-body(m, pt))).size(1.3);
        for (int i = 0; i < 4; i++) {
            double a = i % 2 == 0 ? -1 : 1, b = i < 2 ? 1 : -1, sw = Math.cos(walk * .7 + (i == 0 || i == 3 ? 0 : 3.14)) * 1.1 * speed * (1 - lie);
            x.in(a * 3, h, b * 8).rx(sw - b * lie * 1.35); x.box(dark, 0, -h * (1 - lie * .2) - lie * 6, 0, 2.4, h * (1 - lie * .2) + lie * 6, 2.4); x.out();
        }
        x.in(0, h, 0).rx(fear > .3 ? x.sn(30, .02) : 0);
        x.box(body, 0, 0, 0, 8, 9, 20);
        // рана на боці: світиться й блідне, поки здоровий
        x.box(lit("#ff6a7a").fade(.25 + .75 * hurt), 4.1, 3, 2, .4, 2 + 2 * hurt, 5); x.glow("#ff5a6a", 5, 5, 2, 16, .25 + .7 * hurt);
        x.in(0, 7, -10).rx(.9); x.box(dark, 0, -4, 0, 2.4, 4, 2.4); x.out();
        double nod = fear > .3 ? -.35 : sleep ? .45 * lie + x.sn(.8, .04) : x.sn(1.5, .06), turn = Math.toRadians(-Mth.wrapDegrees(Mth.rotLerp(pt, m.yHeadRotO, m.getYHeadRot()) - body(m, pt))) * (1 - lie);
        x.in(0, 8, 9).ry(Mth.clamp(turn, -.9, .9)).rx(nod);
        x.box(body, 0, -3, 0, 3.5, 9, 3.5); x.box(body, 0, 5, 3, 6, 6, 5); x.box(dark, 0, 5, 7, 3, 3, 4);
        for (int e = -1; e <= 1; e += 2) {
            x.box(lit("#ffffff"), 1.8 * e, 8.4, 5.4, 1.2, sleep ? .4 : 1.2, .6);
            x.in(3 * e, 10, 1.5).rz(e * (fear > .3 ? -1.9 : -.9)); x.box(dark, 0, 0, 0, 1.4, 4, 1); x.out();
            x.in(2 * e, 11, 1).rz(-e * .45); x.box(horn, 0, 0, 0, 1.4, 14, 1.4); x.box(horn, 2.5 * e, 5, 0, 5, 1.3, 1.3); x.box(horn, 4.6 * e, 5, 0, 1.3, 5, 1.3); x.box(horn, -1.5 * e, 9, 2, 1.3, 5, 1.3); x.box(horn, 2 * e, 11, -1, 4, 1.3, 1.3);
            for (int i = 0; i < 6; i++) {                      // з кожною стоянкою на рогах більше цвіту
                double b = cl(1 + stage * 1.2 - i);
                if (b > 0) { double[][] q = {{0, 14, 0}, {4.6, 10, 0}, {-1.5, 14, 2}, {2.5, 6, 0}, {4, 12, -1}, {0, 8, .6}}; x.box(lit(i % 2 == 0 ? "#ffb0dc" : "#ffffff"), q[i][0] * e, q[i][1] - .5, q[i][2], 2.8 * b, 2.8 * b, 2.8 * b); }
            }
            x.out();
        }
        x.out();
        x.out();
        x.glow("#9df0ff", 0, 20, 0, 100, (fear > .3 ? .15 : .45) * k);
        x.out();
    }

    private static double body(LivingEntity e, float pt) { return Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot); }

    /** Там, куди ступив олень, на п'ять секунд виростає трава. */
    private static void grass(Prop p, Pix x, float pt) {
        Vec3 o = p.at(pt);
        int i = 0;
        for (double[] s : p.steps) {
            double age = p.life + pt - s[3], k = Math.min(1, age / 8) * cl((100 - age) / 25);
            x.in((s[0] - o.x) * 16, (s[1] - o.y) * 16, (s[2] - o.z) * 16);
            for (int j = 0; j < 5; j++) { int r = (int) s[3] * 7 + j; x.in((rnd(r, 1) - .5) * 18, 0, (rnd(r, 2) - .5) * 18).rz((rnd(r, 3) - .5) * .5); x.box(lit(j % 2 == 0 ? "#86d468" : "#5fae58"), 0, 0, 0, 1.3, (4 + 5 * rnd(r, 4)) * k, 1.3); if (j == 0 && i % 3 == 0) x.box(lit("#bff5ff"), 0, 8 * k, 0, 2.4 * k, 2.4 * k, 2.4 * k); x.out(); }
            x.out();
            i++;
        }
    }

    // ── дерева ─────────────────────────────────────────────────────────────

    /** Обличчя в корі: дивиться туди, де горить. */
    private static void face(Prop p, Pix x, float pt) {
        double hot = p.a(pt), k = p.shown(pt), awake = hot > .02 ? 1 : .4 + .1 * Math.sin(x.t);
        if (x.t % 5 < .2) awake *= .15;
        x.in(0, 0, 0).ry(Math.toRadians(-p.yaw(pt))).in(0, 0, -6 * (1 - k));
        x.box("log", 0, 22, 9, 17, 30, 5); x.box("log", 0, 50, 10, 20, 4, 6); x.box("log", 0, 20, 9.5, 13, 3, 5);
        for (int e = -1; e <= 1; e += 2) {
            x.in(4.4 * e, 45.5, 12.2).rz(e * (hot > .02 ? -.25 : .1)); x.box("dark", 0, 0, 0, 6, 1.8, 2); x.out();
            x.box("#20140a", 4.4 * e, 39, 11.4, 5.4, 5.6, .6); x.box(lit("#9dff5a"), 4.4 * e, 41.6 - 2.4 * awake, 11.8, 4, 4.6 * awake, .6); x.glow("#8fff4a", 4.4 * e, 41.6, 13, 18, .8 * awake);
        }
        x.box("dark", 0, 33, 12.4, 3.4, 7, 3);
        double open = hot > .02 ? 2.5 + 3 * Math.abs(x.sn(3, 1)) : 1.4;
        x.box("#20140a", 0, 30 - open, 11.4, 9, open, .7); x.box("moss", 0, 21, 11.6, 9, 4, 2);
        x.out(); x.out();
    }

    private static final Map<Integer, List<Map.Entry<BlockPos, BlockState>>> PARTS = new HashMap<>();

    /** Частина дерева росте: блоки вилазять із землі по спіралі й стають на місце. Справжні сервер ставить, коли все готове. */
    private static void grow(int part, Vec3 at, Pix x, double q, boolean sink) {
        if (q >= 1 && !sink || q <= 0) return;
        List<Map.Entry<BlockPos, BlockState>> all = PARTS.computeIfAbsent(part, n -> List.copyOf(Grove.part(n).entrySet()));
        BlockPos base = BlockPos.containing(at.x, at.y + .1, at.z);
        var l = Minecraft.getInstance().level;
        for (var e : all) {
            BlockPos o = e.getKey();
            if (!sink && l.getBlockState(base.offset(o)) == e.getValue()) continue;
            boolean wood = e.getValue().is(Blocks.OAK_WOOD) || e.getValue().is(Blocks.VERDANT_FROGLIGHT);
            double from = wood ? o.getY() / 18.0 * .5 : .42 + Math.sqrt(o.getX() * o.getX() + o.getZ() * o.getZ()) / 9 * .25 + rnd(o.hashCode(), 1) * .06, k = ez((q - from) / .22);
            if (k <= 0) continue;
            double a = (1 - k) * 2.2, c = Math.cos(a), s = Math.sin(a), X = o.getX() * 16 * k, Z = o.getZ() * 16 * k;
            double y = wood ? (o.getY() - (1 - k) * 1.4) * 16 : (o.getY() - (1 - k) * 5) * 16;
            x.block(e.getValue(), X * c - Z * s, y, X * s + Z * c, wood ? .6 + .4 * k : Math.max(.05, k), a);
        }
        for (int i = 0; i < 50; i++) { double r = x.loop(i, .5), b = rnd(i, 1) * 6.283 + r * 5; x.spark(i % 4 == 0 ? "#79553a" : part == 0 ? "#b8ff9a" : SEASON[Math.max(0, part - 1)], Math.cos(b) * (10 + 30 * r), r * 90, Math.sin(b) * (10 + 30 * r), 2.6 * (1 - r)); }
    }

    /** Насінини довкола стовбура й кольорові жили: по одній на пору. */
    private static void veins(Prop p, Pix x, float pt) {
        double k = p.shown(pt);
        int n = p.now.n();
        for (int i = 0; i < 4; i++) {
            double sx = SIDES[i][0], sz = SIDES[i][1];
            boolean on = i < n;
            x.glow(SEASON[i], sx * 36, 5, sz * 36, on ? 24 : 34 + x.sn(3, 5, i), (on ? .5 : .9) * k);
            x.box(lit(SEASON[i]), sx * 36, 0, sz * 36, 4, 3 * k, 4);
            if (!on) continue;
            double up = i == n - 1 ? ez((p.life + pt) / 100) : 1;
            for (int j = 0; j < 16 * up; j++) x.box(lit(SEASON[i]), sx * 9.6, j * 16 + (j % 2) * 2, sz * 9.6, 2.6, 13, 2.6);
            for (int j = 0; j < 8; j++) { double q = x.loop(i * 9 + j, .3); x.spark(SEASON[i], sx * (11 + rnd(j, 1) * 4), q * 250 * up, sz * (11 + rnd(j, 2) * 4), 3); }
        }
        if (n == 4) x.glow("#fff6c8", 0, 250, 0, 420, .5 * k);
    }

    private Mavka() {}
}
