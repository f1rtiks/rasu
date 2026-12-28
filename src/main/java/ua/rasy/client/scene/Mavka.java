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

/** Сцени Мавки: живий паросток, Фея з Лісовичком і Повітрулею, олень-дух, живе Серце пущі, його напасники й Дерево світу. */
final class Mavka {
    private static final String[] SEASON = {"#ff9ad0", "#8ee04a", "#ffc53a", "#dff4ff"};
    private static final double[][] SIDES = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    static void cue(Prop p) {
        if (p.now.kind() == BLOOM && near(p, 40)) Edge.shake(.12);
        if (p.now.kind() == SCATTER) Props.cut(SPROUT, p.now.at(), 1);
        if (p.now.kind() == GIFT) { Props.cut(WISP, p.now.at(), 2); Props.cut(GUISE, p.now.at(), 2); }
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
            case OAK -> { if (p.gone < 0 && p.age < 100 && near(p, 48)) { Edge.shake(.2); if (p.life % 8 == 0) mc.level.playLocalSound(p.now.at().x, p.now.at().y + 2, p.now.at().z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.4f, .5f + p.age / 200f, false); } }
            case GROW -> { if (p.gone < 0 && near(p, 48)) { Edge.shake(.3); if (p.life % 8 == 0) mc.level.playLocalSound(p.now.at().x, p.now.at().y + 2, p.now.at().z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.4f, .5f + p.age / 200f, false); } }
            case DEER -> {
                Entity e = p.entity();
                if (e == null) return;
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
            case EYES -> { if (p.entity() instanceof LivingEntity e && e.isAlive() && !Props.ownBody(e)) eyes(x, e, pt, "#9dff5a", p.shown(pt)); }
            case SONG -> song(p, x, pt);
            case GLADE -> glade(p, x, pt);
            case DEER -> grass(p, x, pt);
            case OAK -> oak(p, x, pt);
            case LURE -> lure(p, x, pt);
            case SCATTER -> scatter(p, x, pt);
            case SMASH -> smash(p, x, pt);
            case POTTED -> { double q = cl(p.s(pt) / (p.now.n() / 20.0)); x.in(p.now.a() * 16 * q, p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 44, p.now.b() * 16 * q).rx(q * 11).rz(q * 5).size(1.5); Rig.of("pot").still(x, new Moves.Pose()); x.out(); double Y = p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 44; flame(x, p.now.a() * 16 * q, Y + 3, p.now.b() * 16 * q, .7, 0); for (int i = 1; i < 9; i++) { double b = q - i * .025; if (b > 0) x.spark(i < 4 ? "#ffb03a" : "#6a5a50", p.now.a() * 16 * b, p.now.yaw() * 16 * b + Math.sin(b * 3.14) * 44, p.now.b() * 16 * b, 3.4 - i * .3); } }
            case JET -> jet(p, x, pt);
            case GROW -> grow(p.now.n(), p.now.at(), x, p.s(pt) / Math.max(.1, p.now.b()));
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
            case GIFT -> home(p, x, pt);
            default -> { }
        }
    }

    // ── паросток ───────────────────────────────────────────────────────────

    /** Рух речей, що не істоти: паростка, дерева. */
    private static final Map<Prop, Moves.State> STATES = new WeakHashMap<>();
    private static int born;
    private static Moves.State state(Prop p, Pix x) { Moves.State o = STATES.computeIfAbsent(p, k -> new Moves.State(++born % 9)); if (x.melt == null) o.clock(x.t); return o; }

    private static void sprout(Prop p, Pix x, float pt) {
        double g = p.a(pt), k = p.shown(pt);
        boolean scared = false;
        for (Mob e : Minecraft.getInstance().level.getEntitiesOfClass(Mob.class, new AABB(p.now.at(), p.now.at()).inflate(3.5), e -> e instanceof Enemy)) scared |= e.isAlive();
        // коло з коренів: скільки ще рости
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0 * 6.283;
            boolean on = i / 16.0 < g;
            x.in(Math.cos(a) * 20, 0, Math.sin(a) * 20).ry(-a).rz(-.5 + .3 * k); x.box(on ? lit("#b8ff5a") : m("moss"), 0, -1, 0, 2.4, (on ? 5 : 3) * k, 3); x.out();
        }
        Moves.State o = state(p, x);
        if (Math.abs(p.now.b() - p.b) > .01 && x.melt == null) o.jolt.v = Math.sin(x.t * 34) * 7;
        o.jolt.step(0, o.dt);
        o.feed(5, g, scared ? 1 : 0, 0);
        o.n = p.now.b() > .67 ? 5 : p.now.b() > .34 ? 3 : 1;
        o.yaw = Mth.lerp(pt, p.plook, p.look);
        x.in(0, 0, 0).size(Math.max(.01, 1.15 * k));
        Rig.of("sprout").still(x, Moves.of("sprout", o));
        x.out();
        x.glow("#9dff6a", 0, 22 * (.4 + .6 * g), 0, 60, (.2 + .5 * g) * k);
        for (int i = 0; i < 10; i++) { double q = x.loop(i, .25), a = rnd(i, 1) * 6.283 + q * 2; x.spark("#d8ff9a", Math.cos(a) * 14, q * 34, Math.sin(a) * 14, 1.3 * (1 - q)); }
    }

    private static final Moves.State BYE = new Moves.State(4);
    /** Паросток вистояв: радіє, махає листками й розлітається пелюстками. */
    private static void scatter(Prop p, Pix x, float pt) {
        boolean tree = p.now.n() == 1;
        double s = p.s(pt), gone = tree ? cl((s - .8) / .3) : cl((s - 1.7) / .35);
        if (gone < 1) {
            BYE.t = x.t; BYE.n = 5; BYE.yaw = s > .9 ? (s - .9) * (s - .9) * 9 : 0; BYE.in[0] = 1; BYE.in[1] = 0; BYE.in[2] = cl(s * 3);
            x.in(0, Math.abs(Math.sin(s * 9)) * 5 * cl(s * 4), 0).size(1.15 * (1 - gone), 1.15 * (1 + gone * (tree ? -1 : .7)), 1.15 * (1 - gone));
            Rig.of("sprout").still(x, Moves.of("sprout", BYE));
            x.out();
        }
        if (tree) return;
        x.glow("#ffd0e8", 0, 24, 0, 60 + 120 * Math.sin(cl((s - 1.4) / 1.4) * 3.14), .9 * cl((4.4 - s) / 2));
        if (s < 1.55) return;
        double u = s - 1.55;
        for (int i = 0; i < 64; i++) {                         // пелюстки здіймаються вихором і розлітаються
            double r = rnd(i, 1), a = r * 6.283 + u * (2.6 - 1.2 * rnd(i, 2)), far = (8 + 52 * rnd(i, 3)) * Math.sqrt(cl(u / 2.4)), y = 22 + (30 + 60 * rnd(i, 4)) * Math.sqrt(u / 2.9) - 12 * u * u * rnd(i, 5), k = cl((2.9 - u) * 1.4) * cl(u * 6);
            x.in(Math.cos(a) * far, y, Math.sin(a) * far).ry(a * 2 + i).rx(Math.sin(u * 5 + i) * 1.1).rz(Math.cos(u * 4 + i));
            x.box(i % 4 == 0 ? lit("#fff0f6") : i % 4 == 1 ? m("#8fd45a") : m(i % 2 == 0 ? "#f39ac6" : "#ffc4de"), 0, 0, 0, 2.6 * k, .5, 3.8 * k); x.out();
            if (i % 3 == 0) x.spark("#fff0a0", Math.cos(a + 1) * far, y + 4, Math.sin(a + 1) * far, 1.8 * k);
        }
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

    private static final String[] WHO = {"fairy", "forester", "windmaid"}, AURA = {"#ffb0dc", "#b8ff7a", "#a8e8ff"};
    private static final double[] TALL = {1.05, 1, .92};

    /** Кого зустріла Мавка: стоїть обличчям до неї, літає чи тупцює, говорить і хитає головою. */
    static void wisp(Prop p, LivingEntity e, Pix x, float pt) {
        double k = p.shown(pt);
        int who = p.now.n() % 3;
        Prop a = Props.act(e);
        Vec3 d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(p.at(pt));
        Moves.State o = Rig.state(e);
        o.feed(3, p.a(pt));
        double want = Math.atan2(d.x, d.z);
        o.in[1] += Mth.wrapDegrees((float) Math.toDegrees(want - o.in[1])) * Math.PI / 180 * Math.min(1, o.dt * 4);
        x.in(0, 0, 0).ry(o.in[1]).size(TALL[who] * Math.max(.01, k));
        Rig.of(WHO[who]).draw(e, x, pt, a == null ? 0 : a.now.n(), a == null ? 0 : a.s(pt));
        x.out();
        aura(x, who, k, 0);
    }

    /** Чарівне трохи світиться саме: у темряві його видно. */
    private static int glowing(int light, int least) { return net.minecraft.client.renderer.LightTexture.pack(Math.max(least, net.minecraft.client.renderer.LightTexture.block(light)), net.minecraft.client.renderer.LightTexture.sky(light)); }

    /** Те, що сиплеться довкола: пилок, світлячки, вітер. */
    private static void aura(Pix x, int who, double k, double y) {
        x.glow(AURA[who], 0, 20 + y, 0, 70, .45 * k);
        for (int i = 0; i < 16; i++) {
            double q = x.loop(i, who == 2 ? .7 : .35), a = rnd(i, 1) * 6.283 + (who == 2 ? q * 6 : q * 1.4), far = who == 2 ? 13 + 6 * Math.sin(q * 3.14) : 8 + 9 * rnd(i, 2);
            double Y = who == 0 ? 26 * (1 - q) : who == 1 ? 4 + 26 * rnd(i, 3) + x.sn(1.3, 3, i) : 2 + q * 40;
            x.spark(who == 0 ? i % 2 == 0 ? "#ffe08a" : "#ffb0dc" : AURA[who], Math.cos(a) * far, Y + y, Math.sin(a) * far, (who == 1 ? 1.1 + x.sn(3, .7, i) : 1.7 * Math.sin(q * 3.14)) * k);
        }
    }

    /** Дар прийнято: бере його в руки, притискає до себе й вертається додому. */
    private static void home(Prop p, Pix x, float pt) {
        x.light = glowing(x.light, 15);
        int who = (p.now.n() >> 8) % 3;
        double s = p.s(pt), go = cl((s - 3.2) / 1.1), k = 1 - go, up = who == 1 ? 0 : 1;
        Moves.State o = STATES.computeIfAbsent(p, q -> new Moves.State(2));
        o.t = x.t; o.move = 3; o.s = s; o.in[0] = 1;
        x.in(0, 0, 0).ry(Math.toRadians(-p.now.yaw())).size(TALL[who]);
        // Лісовичок не літає: провалюється в мох, що виріс під ним
        x.in(0, who == 1 ? -46 * go * go : 0, 0).ry(who == 1 ? go * 9 : 0);
        if (k > .02) { x.size(who == 1 ? 1 : Math.max(.02, k)); Rig.of(WHO[who]).still(x, Moves.of(WHO[who], o)); }
        x.out();
        if (s < 3) { double in = ez(s / .9), hug = ez((s - 1.4) / .5); x.item(gift(p.now.n() & 255), 0, (who == 1 ? 9 : who == 0 ? 15 : 22) + 14 * (1 - in), 26 - 14 * in - 5 * hug, 10 * (1 - .4 * ez((s - 2.4) / .6)), null); }
        x.out();
        if (who == 1 && s > 2.8) for (int i = 0; i < 20; i++) { double a = i * .314, r = 11 + 4 * rnd(i, 1), h = 7 * Math.sin(cl((s - 2.8) / 1.6) * 3.14); x.in(Math.cos(a) * r, 0, Math.sin(a) * r).ry(-a); x.box(i % 3 == 0 ? "red_mushroom_block" : "moss", 0, 0, 0, 3.4, h * (.6 + rnd(i, 2) * .6), 3.4); x.out(); }
        aura(x, who, 1 + 2 * cl(s - 2.4) - 3 * cl(s - 3.5), 46 * go * go * up);
        if (s > 2.4) for (int i = 0; i < 40; i++) { double q = cl((s - 2.4) / 1.8), b = rnd(i, 1) * 6.283 + q * 3, h = rnd(i, 2); x.spark(i % 2 == 0 ? AURA[who] : "#fff6c8", Math.cos(b) * 50 * q, 10 + h * 60 * q, Math.sin(b) * 50 * q, 3.4 * (1 - q)); }
    }

    // ── олень ──────────────────────────────────────────────────────────────

    static void deer(Prop p, LivingEntity m, Pix x, float pt) {
        double k = p.shown(pt), hurt = 1 - p.a(pt);
        int busy = Math.round(p.now.b());
        Prop a = Props.act(m);
        Moves.State o = Rig.state(m);
        o.n = Math.abs(p.now.n());
        o.feed(3.2, p.now.n() < 0 ? 1 : 0, busy == 1 ? 1 : 0, busy == 2 ? 1 : 0, busy == 3 ? 1 : 0, busy == 4 ? 1 : 0);
        x.light = glowing(x.light, 11);
        x.hurt = m.hurtTime > 0;
        x.in(0, 0, 0).ry(Math.toRadians(-body(m, pt))).size(1.12 * Math.max(.01, k));
        Rig.of("deer").draw(m, x, pt, a == null ? 0 : a.now.n(), a == null ? 0 : a.s(pt));
        x.glow("#ff5a6a", 6, 19 - 10 * o.in[0], -2, 18, .2 + .7 * hurt);     // рана на боці блідне, поки здоровий
        x.out();
        x.hurt = false;
        x.glow("#9df0ff", 0, 20, 0, 90, (o.in[1] > .5 ? .12 : .3) * k);
        for (int i = 0; i < 9; i++) { double q = x.loop(i, .3), b = rnd(i, 1) * 6.283; x.spark(i % 3 == 0 ? "#ffd0e8" : "#c8fff4", Math.cos(b) * 13, 8 + q * 40, Math.sin(b) * 16, 1.5 * Math.sin(q * 3.14) * k); }
        if (o.in[0] > .6) for (int i = 0; i < 3; i++) { double q = (x.t * .25 + i / 3.0) % 1; x.spark("#ffffff", 8 + q * 8, 18 + q * 22, 14 + x.sn(1.4, 2, i), 2.6 * Math.sin(q * 3.14)); }
    }

    /** Те, що помітив олень: нічна квітка, метелики або вода. */
    private static void lure(Prop p, Pix x, float pt) {
        x.light = glowing(x.light, 13);
        double k = p.shown(pt);
        int n = p.now.n();
        if (n == 2) {
            for (int i = 0; i < 3; i++) {
                Moves.Pose q = new Moves.Pose().r("stem", x.sn(1.3, .1, i), 0, x.sn(1.1, .1, i + 1)).r("bud", x.sn(1.3, .14, i - .6), 0, 0);
                for (int j = 0; j < 6; j++) q.r("petal" + j, x.sn(1.7, .1, i + j) + .5 * (1 - k), 0, 0);
                x.in(i == 0 ? 0 : i == 1 ? 9 : -7, 0, i == 0 ? 0 : i == 1 ? 5 : 8).ry(i * 2).size((i == 0 ? 1.15 : .75) * Math.max(.01, k)); Rig.of("lure").still(x, q); x.out();
            }
            x.glow("#a8b8ff", 0, 10, 0, 56, (.6 + x.sn(2, .15)) * k);
            for (int i = 0; i < 10; i++) { double q = x.loop(i, .3), a = rnd(i, 1) * 6.283 + q * 2; x.spark("#d8e0ff", Math.cos(a) * (4 + 14 * q), 9 + q * 22, Math.sin(a) * (4 + 14 * q), 1.8 * (1 - q)); }
        } else if (n == 3) {
            for (int i = 0; i < 6; i++) {
                double a = x.t * (1.1 + .3 * rnd(i, 1)) + i * 1.05, r = 16 + 9 * Math.sin(x.t * .9 + i * 2), y = 24 + 11 * Math.sin(x.t * 1.7 + i * 1.3), f = Math.sin(x.t * 21 + i) * .95;
                x.in(Math.cos(a) * r, y * k, Math.sin(a) * r).ry(-a + .3 * Math.sin(x.t * 3 + i)).rx(-.35).size(.95 * Math.max(.01, k)); Rig.of("butterfly").still(x, new Moves.Pose().r("wing_l", 0, 0, .35 + f).r("wing_r", 0, 0, -.35 - f)); x.out();
                if (i % 2 == 0) x.spark("#ffe08a", Math.cos(a - .25) * r, y - 2, Math.sin(a - .25) * r, 1.3 * k);
            }
            x.glow("#ffc46a", 0, 24, 0, 60, .3 * k);
        } else for (int i = 0; i < 3; i++) {
            double q = (x.t * .5 + i / 3.0) % 1, r = 4 + 15 * q;
            for (int j = 0; j < 14; j++) { double a = j * .4488; x.in(Math.cos(a) * r, -1.2, Math.sin(a) * r).ry(-a); x.box(lit("#c8f4ff").fade(.7 * (1 - q) * k), 0, 0, 0, .8, .4, r * .42); x.out(); }
        }
    }

    private static double body(LivingEntity e, float pt) { return Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot); }

    /** Там, куди ступив олень, на п'ять секунд виростає трава. */
    private static void grass(Prop p, Pix x, float pt) {
        Vec3 o = p.at(pt);
        x.light = glowing(x.light, 9);
        for (double[] s : p.steps) {
            double age = p.life + pt - s[3], k = Math.min(1, age / 8) * cl((100 - age) / 25);
            if (k <= .01) continue;
            int r = (int) s[3];
            Moves.Pose q = new Moves.Pose();
            if (rnd(r, 1) > .3) q.hide("stem");
            for (int j = 0; j < 3; j++) q.r("blade" + j, x.sn(1.8, .1, r + j), 0, 0);
            for (int j = 0; j < 3; j++) { x.in((s[0] - o.x) * 16 + (rnd(r, j + 2) - .5) * 14, (s[1] - o.y) * 16, (s[2] - o.z) * 16 + (rnd(r, j + 6) - .5) * 14).ry(r + j * 2).size((.55 + .35 * rnd(r, j)) * k); if (j == 1) q.hide("stem"); Rig.of("lure").still(x, q); x.out(); }
            x.spark("#bff5ff", (s[0] - o.x) * 16, (s[1] - o.y) * 16 + 4 + age * .12, (s[2] - o.z) * 16, 1.4 * k);
        }
    }

    // ── дерева ─────────────────────────────────────────────────────────────

    /** Язик полум'я з власної картинки; k — розмір. */
    static void flame(Pix x, double X, double Y, double Z, double k, int seed) {
        if (k <= .02) return;
        int f = (int) (x.t * 11 + seed * 1.7) & 3;
        Moves.Pose q = new Moves.Pose();
        for (int i = 0; i < 4; i++) if (i != f) q.hide("f" + i);
        x.in(X, Y, Z).ry(seed * 1.3).size(k * (1 + x.sn(7, .06, seed)), k * (1 + x.sn(9, .12, seed)), k * (1 + x.sn(7, .06, seed)));
        Rig.of("flame").still(x, q);
        x.out();
        x.glow("#ff8a2a", X, Y + 8 * k, Z, 44 * k, .5);
    }

    /** Живе дерево: росте з землі, дивиться на біду, тягнеться до вогню й б'є корінням. */
    private static void oak(Prop p, Pix x, float pt) {
        Moves.State o = state(p, x);
        double rise = cl(p.s(pt) / 5), k = Grove.SIZE;
        Prop hit = null;
        for (Prop c : Props.CUES) if (c.now.kind() == SMASH && c.now.at().distanceToSqr(p.now.at()) < 484 && c.age < 40) hit = c;
        int n = p.now.n();
        double[] in = new double[12];
        in[0] = p.a(pt); in[1] = p.now.b() > .5 ? 1 : 0; in[2] = p.now.b() < -.5 ? 1 : 0;
        for (int i = 0; i < 8; i++) in[4 + i] = switch (n >> i * 2 & 3) { case 0 -> 1; case 1 -> .92; case 2 -> .72; default -> 0; };
        if (x.melt == null) {
            o.feed(2.6, in); o.n = n; o.pitch = rise; o.move = hit == null ? 0 : hit.now.n(); o.s = hit == null ? 0 : hit.s(pt);
            double to = Math.toRadians(-(hit != null && o.s < 1.6 ? hit.now.yaw() : p.yaw(pt))); o.yaw += Mth.wrapDegrees((float) Math.toDegrees(to - o.yaw)) * Math.PI / 180 * Math.min(1, o.dt * (hit == null ? 3 : 9));
        }
        x.in(0, 0, 0).size(k * Math.max(.02, x.melt == null && p.gone >= 0 ? p.shown(pt) : 1));
        Rig.of("oak").still(x, Moves.of("oak", o));
        x.out();
        if (x.melt != null) return;
        // очі в темряві, вогонь і дим на гілках
        x.in(0, 0, 0).ry(o.yaw); for (int e = -1; e <= 1; e += 2) x.glow("#8fff4a", 3.4 * e * k, 19 * k, 7 * k, 26, .45 * rise); x.out();
        for (int i = 0; i < 8; i++) {
            int s = n >> i * 2 & 3;
            Vec3 c = Grove.bough(i).scale(16);
            if (s == 1) { for (int j = 0; j < 8; j++) { double q = x.loop(i * 8 + j, .5); x.spark(j % 3 == 0 ? "#ff8a2a" : "#8a7f78", c.x + (rnd(j, i) - .5) * 26, c.y + q * 34, c.z + (rnd(j, i + 9) - .5) * 26, 3 * (1 - q)); } x.glow("#ff7a1a", c.x, c.y, c.z, 40, .3 + x.sn(5, .12, i)); flame(x, c.x + 6, c.y + 6, c.z, .55, i); }
            if (s == 2) {
                for (int j = 0; j < 5; j++) flame(x, c.x + (rnd(j, i) - .5) * 26, c.y - 8 + j * 5, c.z + (rnd(j, i + 5) - .5) * 26, .95 + .6 * rnd(j, i + 2), i * 5 + j);
                for (int j = 0; j < 10; j++) { double q = x.loop(i * 10 + j, .45); x.spark(j % 3 == 0 ? "#ffb03a" : "#3a322e", c.x + (rnd(j, i) - .5) * 30 + q * 10, c.y + 16 + q * 60, c.z + (rnd(j, i + 7) - .5) * 30, 5 * (1 - q)); }
                x.glow("#ff7a1a", c.x, c.y + 8, c.z, 70, .2);
            }
            if (s == 3) for (int j = 0; j < 3; j++) { double q = x.loop(i * 3 + j, .3); x.spark("#4a423c", c.x * .8 + (rnd(j, i) - .5) * 10, c.y + q * 40, c.z * .8, 3 * (1 - q)); }
        }
        if (o.in[2] > .3) for (int i = 0; i < 30; i++) { double q = x.loop(i, .5), a = rnd(i, 1) * 6.283 + q * 3; x.spark(i % 2 == 0 ? "#b8ff9a" : "#ffc4de", Math.cos(a) * 44, q * 130, Math.sin(a) * 44, 3.4 * (1 - q)); }
        if (rise < 1) for (int i = 0; i < 50; i++) { double r = x.loop(i, .8), b = rnd(i, 1) * 6.283 + r * 5; x.spark(i % 3 == 0 ? "#b8ff9a" : "#79553a", Math.cos(b) * (22 + 26 * r), r * 70 * rise, Math.sin(b) * (22 + 26 * r), 3.4 * (1 - r)); }
        else for (int i = 0; i < 12; i++) { double q = x.loop(i, .12), a = rnd(i, 1) * 6.283 + Math.sin(x.t * .7 + i); x.in(Math.cos(a) * (20 + 30 * rnd(i, 2)), 96 * (1 - q), Math.sin(a) * (20 + 30 * rnd(i, 2))).ry(x.t + i).rx(Math.sin(x.t * 2 + i)); x.box(i % 4 == 0 ? "#ffb0dc" : "#8fbf4a", 0, 0, 0, 1.8, .4, 2.4); x.out(); }
    }

    /** Удар дерева; усе робить коріння з-під землі. n — який: 1 кільце довкола стовбура, 2 і 3 батіг, 4 хватка під далеким ворогом. */
    private static void smash(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        switch (p.now.n()) { case 4 -> roots(p, x, s); case 1 -> ring(p, x, s); default -> whip(p, x, s, p.now.n() == 2 ? -1 : 1); }
    }

    private static final String[][] GLADES = {{"#ff9ac8", "#ffd8ec", "#e0559a"}, {"#8fd45a", "#e8ffb0", "#c8503a"}, {"#9fd0ff", "#f0faff", "#7a8cf0"}};

    /** Чарівне коло довкола духа: квіти й гриби розпускаються одне за одним, над травою пливуть вогники. */
    private static void glade(Prop p, Pix x, float pt) {
        String[] c = GLADES[Math.floorMod(p.now.n(), 3)];
        double s = x.melt == null && p.gone < 0 ? p.s(pt) : 9, k = p.shown(pt);
        for (int i = 0; i < 18; i++) {
            double a = i * .349 + rnd(i, 3) * .16, r = 40 + rnd(i, 4) * 13, q = ez(cl(s * 1.6 - i * .09)) * k, gx = Math.sin(a) * r, gz = Math.cos(a) * r, y = Kit.ground(p.now.at(), gx, gz);
            if (q < .02 || Double.isNaN(y) || Math.abs(y) > 40) continue;
            x.in(gx, y, gz).ry(rnd(i, 5) * 6.28).rz(x.sn(1.3, .05, i)).size(q * (.8 + rnd(i, 6) * .5));
            if (i % 3 == 0) {                                          // гриб із цятками
                x.box("#f0e6d0", 0, 0, 0, 2, 5, 2); x.box(c[2], 0, 5, 0, 7, 3, 7); x.box(c[2], 0, 8, 0, 5, 1, 5);
                x.box("#fff4e4", 1, 8.1, -1, 1, 1.1, 1); x.box("#fff4e4", -3, 6, 1, 1.1, 1, 1); x.box("#fff4e4", 1, 6, 3, 1, 1, 1.1);
            } else {                                                   // квітка: стебло, листок, чотири пелюстки
                double h = 6 + rnd(i, 7) * 5;
                x.box("#5f9a3e", 0, 0, 0, 1, h, 1); x.box("#7cc84a", 1.5, h * .4, 0, 2, 1, 1);
                x.box(c[0], 2, h, 0, 2, 1, 2); x.box(c[0], -2, h, 0, 2, 1, 2); x.box(c[0], 0, h, 2, 2, 1, 2); x.box(c[0], 0, h, -2, 2, 1, 2); x.box(lit("#ffe07a"), 0, h, 0, 2, 1.6, 2);
            }
            x.out();
        }
        if (x.melt != null) return;
        for (int i = 0; i < 14; i++) { double q = x.loop(i, .22), a = rnd(i, 8) * 6.28 + q * 1.4, r = 14 + rnd(i, 9) * 40; x.spark(c[i % 2], Math.sin(a) * r, 4 + q * 34, Math.cos(a) * r, 2.2 * Math.sin(q * 3.14) * k); }
        x.glow(c[0], 0, 8, 0, 120, .28 * k);
    }

    /** Де стоїть дерево, що б'є, відносно місця удару. */
    private static Vec3 oakFrom(Prop p) {
        Vec3 best = null;
        for (Prop o : Props.ALL.values()) if (o.now.kind() == OAK && (best == null || o.now.at().distanceToSqr(p.now.at()) < best.lengthSqr())) best = o.now.at().subtract(p.now.at());
        return best == null ? new Vec3(0, 0, -4) : best;
    }

    /** Коріння йде під землею від дерева горбом, а під ворогом вистромлюється, стискається й ховається. */
    private static void roots(Prop p, Pix x, double s) {
        Vec3 from = oakFrom(p).scale(16);
        double far = Math.hypot(from.x, from.z), turn = Math.atan2(-from.x, -from.z), run = cl((s - .45) / .5);
        int all = (int) Mth.clamp(far / 13, 3, 24);
        for (int i = 0; i < all; i++) {
            double q = (i + 1.0) / (all + 1), t = (run - q) * 5, up = Math.sin(cl(t * .5) * 3.14) * .75 + .25 * cl(t) * cl((1.75 - s) / .4);
            if (t <= 0 || s > 2) continue;
            double X = from.x * (1 - q) + (rnd(i, 1) - .5) * 12, Z = from.z * (1 - q) + (rnd(i, 2) - .5) * 12;
            for (int j = 0; j < 3; j++) { x.in(X + (rnd(i, 3 + j) - .5) * 14, -7 + 8 * up, Z + (rnd(i, 6 + j) - .5) * 14).ry(i * 2 + j).rz((rnd(i, j) - .5) * 1.1); x.box(j == 0 ? "moss" : j == 1 ? "dirt" : "#4a3626", 0, 0, 0, 9 - j * 2, 7, 8 - j); x.out(); }
            // спина кореня показується дугою
            Moves.Pose q2 = new Moves.Pose();
            q2.r("s0", 1.0, 0, 0).r("s1", .55, 0, 0).r("s2", .5, 0, 0).r("s3", .4, 0, 0);
            x.in(X, -9 + 12 * up, Z).ry(turn + (rnd(i, 9) - .5) * .7).size(1.1); Rig.of("spike").still(x, q2); x.out();
            for (int j = 0; j < 4; j++) { double e = cl(t * .6 - rnd(i, j) * .3); if (e > 0 && e < 1) x.spark(j % 2 == 0 ? "#79553a" : "#6f8a36", X + (rnd(i, j + 20) - .5) * 26, 34 * e - 38 * e * e, Z + (rnd(i, j + 25) - .5) * 26, 3.4 * (1 - e)); }
        }
        double up = s < .9 ? 0 : s < 1.6 ? 1.12 * ez((s - .9) / .12) - .12 * ez((s - 1.02) / .15) : 1 - ez((s - 1.6) / .5), grip = ez((s - 1.02) / .25);
        if (up > .01) for (int i = 0; i < 11; i++) {
            boolean mid = i > 7;
            double a = i * (mid ? 2.094 : .7854) + rnd(i, 1) * .4, r = mid ? 5 : 19 + 5 * rnd(i, 2), in = (mid ? .1 : .42) * grip + .07 * Math.sin(x.t * 9 + i);
            Moves.Pose q = new Moves.Pose();
            for (int j = 0; j < 4; j++) q.r("s" + j, j == 0 ? mid ? .1 : -.32 : in * (.5 + .22 * j), 0, .08 * Math.sin(x.t * 6 + i + j));
            x.in(Math.sin(a) * r, -58 * (1 - up), Math.cos(a) * r).ry(a + 3.14).size((mid ? 1.75 : 1.3) + .35 * rnd(i, 3)); Rig.of("spike").still(x, q); x.out();
        }
        if (s > .88) burst(x, s - .88, 60, 1.5);
        else for (int i = 0; i < 24 * run; i++) { double q = x.loop(i, 1.8), a = rnd(i, 1) * 6.283; x.spark(i % 2 == 0 ? "#79553a" : "#6f8a36", Math.cos(a) * 20 * rnd(i, 2), 1 + 8 * q, Math.sin(a) * 20 * rnd(i, 2), 3 * (1 - q)); }
    }

    /** Земля летить з-під удару: грудки кільцем і пил. */
    private static void burst(Pix x, double s, int n, double k) {
        double q = cl(s / .85);
        if (q >= 1) return;
        for (int i = 0; i < n; i++) {
            double a = rnd(i, 1) * 6.283, d = (12 + 52 * rnd(i, 2) * Math.sqrt(q)) * k, h = (70 * q - 82 * q * q) * (.4 + rnd(i, 3));
            if (h < -2) continue;
            x.in(Math.cos(a) * d, 2 + h, Math.sin(a) * d).ry(i + s * 6).rx(s * 9 + i);
            double w = (2.5 + 3.5 * rnd(i, 4)) * (1 - q * .6); x.box(i % 4 == 0 ? "moss" : i % 4 == 1 ? "#4a3626" : "dirt", 0, 0, 0, w, w, w); x.out();
        }
    }

    /** Земля довкола стовбура здіймається трьома хвилями коріння: від дерева назовні. */
    private static void ring(Prop p, Pix x, double s) {
        Vec3 o = oakFrom(p).scale(16);
        x.in(o.x, o.y, o.z);
        for (int w = 0; w < 3; w++) {
            double born = .84 + .13 * w, R = 48 + 24 * w, up = s < born ? 0 : 1.15 * ez((s - born) / .11) - .15 * ez((s - born - .11) / .14), down = ez((s - born - .55) / .4);
            int n = 9 + 4 * w;
            for (int i = 0; i < n; i++) {
                double a = (i + rnd(i + w * 20, 1) * .5) * 6.283 / n, X = Math.sin(a) * R, Z = Math.cos(a) * R, warn = cl((s - .25 - w * .1) / .4) * (1 - down);
                if (up < .05 && warn > 0) { x.in(X, -6 + 5 * warn + Math.sin(x.t * 34 + i) * .7, Z).ry(a + i).rz(.2); x.box(i % 2 == 0 ? "moss" : "dirt", 0, 0, 0, 10, 7, 9); x.out(); continue; }
                double k = up * (1 - down);
                if (k < .02) continue;
                Moves.Pose q = new Moves.Pose();
                for (int j = 0; j < 4; j++) q.r("s" + j, j == 0 ? .5 : -.16 * j + .1 * Math.sin(x.t * 8 + i + j), 0, .1 * Math.sin(x.t * 5 + i * 2 + j));
                x.in(X, -62 * (1 - k), Z).ry(a).size(1.35 + .3 * w + .4 * rnd(i, 3)); Rig.of("spike").still(x, q); x.out();
                x.in(X * 1.08, -2, Z * 1.08).ry(a).rx(-.5); x.box(i % 2 == 0 ? "moss" : "dirt", 0, 0, 0, 11 * k, 8, 7); x.out();
            }
        }
        if (s > .84) burst(x, s - .84, 70, 1.9);
        x.out();
    }

    /** Чотири товсті корені вириваються перед стовбуром і хльоскають низько над землею; ґрунт за ними летить дугою. */
    private static void whip(Prop p, Pix x, double s, int side) {
        Vec3 o = oakFrom(p).scale(16);
        double face = Math.atan2(-o.x, -o.z);
        x.in(o.x, o.y, o.z);
        for (int i = 0; i < 4; i++) {
            double u = s - i * .06, up = ez((u - .28) / .22), away = ez((u - 1.4) / .35), k = up * (1 - away), go = ez((u - .74) / .36);
            double at = face + side * (.95 - .34 * i), bx = Math.sin(at) * 62, bz = Math.cos(at) * 62;
            double dig = cl((u - .05) / .25) * (1 - away);
            for (int j = 0; j < 5; j++) { double a = j * 1.257 + i; x.in(bx + Math.cos(a) * 12, -8 + 8 * dig, bz + Math.sin(a) * 12).ry(-a).rz(.5); x.box(j % 2 == 0 ? "moss" : "dirt", 0, 0, 0, 10, 9, 11); x.out(); }
            if (k < .02) continue;
            Moves.Pose q = new Moves.Pose();
            double lag = Math.sin(go * 3.14) * side;       // кінчик відстає, як у батога
            for (int j = 0; j < 4; j++) q.r("s" + j, j == 0 ? -.25 + 1.45 * go : -.3 * (1 - go) + .06 * go, 0, .5 * lag * (j == 0 ? 0 : 1) + .06 * Math.sin(x.t * 7 + j + i));
            x.in(bx, -112 * (1 - k), bz).ry(face + side * (1.35 - 2.75 * go)).size(3 - .25 * i); Rig.of("spike").still(x, q); x.out();
        }
        for (int i = 0; i < 90; i++) {                                     // земля й трава з-під коренів
            double born = .8 + .3 * i / 90, t = (s - born) / (.4 + .4 * rnd(i, 1));
            if (t < 0 || t > 1) continue;
            double a = face + side * (1.2 - 2.5 * i / 90 - t * .35), r = 78 + 62 * rnd(i, 2) + 16 * t, y = 3 + 34 * t * (.5 + rnd(i, 3)) - 38 * t * t, w = (2 + 4 * rnd(i, 4)) * (1 - t * .6);
            if (y < 0) continue;
            x.in(Math.sin(a) * r, y, Math.cos(a) * r).ry(a + i).rx(t * 8 + i); x.box(i % 3 == 0 ? "moss" : i % 3 == 1 ? "dirt" : "#4a3626", 0, 0, 0, w, w, w); x.out();
        }
        x.out();
    }

    /** Струмінь води з відра. */
    private static void jet(Prop p, Pix x, float pt) {
        double s = p.s(pt), a = p.now.a() * 16, b = p.now.b() * 16, y = p.now.yaw() * 16, n = Math.sqrt(a * a + b * b + y * y);
        int all = (int) Math.min(46, n / 5);
        for (int i = 0; i < all; i++) {
            double q = (i + rnd(i, 1)) / all, t = s - q * .22; if (t < 0 || t > .3) continue;
            double w = 1 + 5 * q, k = (1 - t / .3) * Math.min(1, .15 + q * 5), drop = -t * t * 60;
            x.in(a * q + (rnd(i, 2) - .5) * w, y * q + drop + (rnd(i, 3) - .5) * w, b * q + (rnd(i, 4) - .5) * w).ry(i).rx(x.t * 6 + i); x.box(lit(i % 3 == 0 ? "#e8fbff" : i % 3 == 1 ? "#6ab8ff" : "#3a86e8").fade(.85), 0, 0, 0, 3.8 * k + .2, 3.8 * k + .2, 3.8 * k + .2); x.out();
        }
        if (s > .2) for (int i = 0; i < 24; i++) { double q = cl((s - .2) / .4), c = rnd(i, 1) * 6.283; x.spark(i % 2 == 0 ? "#c8efff" : "#6ab8ff", a + Math.cos(c) * 24 * q * rnd(i, 2), y + 14 * q - 20 * q * q + (rnd(i, 3) - .5) * 14, b + Math.sin(c) * 24 * q * rnd(i, 2), 3 * (1 - q)); }
    }

    /** Те, що б'є з рук Жаровика: хвиля від молота, вогонь із міхів. */
    static void stoke(Pix x, int move, double s) {
        if (move == 1 && s > .95 && s < 1.9) {
            double q = (s - .95) / .95, r = 18 + 74 * q;
            for (int i = 0; i < 26; i++) { double a = i * .2417 + rnd(i, 1) * .2; x.in(Math.cos(a) * r, -2, Math.sin(a) * r).ry(-a).rz(.4); x.box(i % 3 == 0 ? "dirt" : i % 3 == 1 ? "#4a3626" : "#6a5038", 0, 0, 0, 5, 13 * Math.sin(cl(1.1 - q) * 3.14) * (.5 + rnd(i, 2)), 6); x.out(); if (i % 2 == 0) x.spark("#ff8a2a", Math.cos(a) * r, 6 + 16 * rnd(i, 3), Math.sin(a) * r, 4 * (1 - q)); }
            x.glow("#ff8a2a", 0, 8, 22, 90 * (1 - q), .8);
        }
        if (move == 2 && s > .95 && s < 3.4) {
            double on = cl((s - .95) * 5) * cl((3.4 - s) * 4);
            for (int i = 0; i < 26; i++) { double q = (s * 1.7 + i / 26.0) % 1, z = 20 + q * 118 * on, w = 3 + q * 26; flame(x, 8 * (1 - q) + (rnd(i, 1) - .5) * w, 18 - 12 * q + (rnd(i, 2) - .5) * w * .5, z, (.3 + .75 * q) * on * cl((1 - q) * 4), i); }
            for (int i = 0; i < 24; i++) { double q = (s * 1.3 + rnd(i, 4)) % 1; x.spark(i % 3 == 0 ? "#ffd84a" : "#5a4a40", 8 * (1 - q) + (rnd(i, 1) - .5) * 34 * q, 18 + 18 * q * rnd(i, 2), 20 + q * 130 * on, 4 * (1 - q)); }
            x.glow("#ff8a2a", 0, 14, 70, 170, .4 * on);
        }
        for (int i = 0; i < 8; i++) { double q = x.loop(i, .8); x.spark(i % 3 == 0 ? "#ff8a2a" : "#4a423c", (i % 2 == 0 ? -4 : 4) + x.sn(3, 1, i), 36 + q * 24, -6 - q * 6, 3.6 * (1 - q)); }
    }

    private static final Map<Integer, List<Map.Entry<BlockPos, BlockState>>> PARTS = new HashMap<>();

    /** Частина дерева росте: блоки вилазять із землі по спіралі й стають на місце. Справжні сервер ставить, коли все готове;
     *  намальовані ще трохи їх прикривають, бо світло для нових блоків доходить із запізненням і листя секунду чорне. */
    private static void grow(int part, Vec3 at, Pix x, double q) {
        if (q >= 1.4 || q <= 0) return;
        List<Map.Entry<BlockPos, BlockState>> all = PARTS.computeIfAbsent(part, n -> List.copyOf(Grove.part(n).entrySet()));
        x.light = net.minecraft.client.renderer.LightTexture.pack(net.minecraft.client.renderer.LightTexture.block(x.light), 15);
        BlockPos base = BlockPos.containing(at.x, at.y + .1, at.z);
        var l = Minecraft.getInstance().level;
        for (var e : all) {
            BlockPos o = e.getKey();
            boolean stands = l.getBlockState(base.offset(o)) == e.getValue();
            if (stands && q < .7) continue;
            boolean wood = Grove.wood(e.getValue());
            double from = wood ? o.getY() / 18.0 * .5 : .42 + Math.sqrt(o.getX() * o.getX() + o.getZ() * o.getZ()) / 9 * .25 + rnd(o.hashCode(), 1) * .06, k = ez((q - from) / .22);
            if (k <= 0) continue;
            double a = (1 - k) * 2.2, c = Math.cos(a), s = Math.sin(a), X = o.getX() * 16 * k, Z = o.getZ() * 16 * k;
            double y = wood ? (o.getY() - (1 - k) * 1.4) * 16 : (o.getY() - (1 - k) * 5) * 16;
            x.block(e.getValue(), X * c - Z * s, y, X * s + Z * c, (wood ? .6 + .4 * k : Math.max(.05, k)) * (stands ? 1.015 : 1), a);
        }
        if (q >= 1) return;
        for (int i = 0; i < 50; i++) { double r = x.loop(i, .5), b = rnd(i, 1) * 6.283 + r * 5; x.spark(i % 4 == 0 ? "#79553a" : part == Grove.BLOSSOM ? "#ffb0dc" : SEASON[part - 1], Math.cos(b) * (10 + 30 * r), r * 90, Math.sin(b) * (10 + 30 * r), 2.6 * (1 - r)); }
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
