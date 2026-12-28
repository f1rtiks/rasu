package ua.rasy.client.scene;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import ua.rasy.*;

import static ua.rasy.Look.*;

/** Речі квестів, про які сказав сервер. Сервер повторює їх щосекунди; хто замовк, той ховається. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
public final class Props {
    /** Скільки тактів чекати нового слова сервера і скільки річ з'являється чи зникає. */
    private static final int SILENCE = 50, FADE = 14, MELT = 40;
    private static final double RANGE = 96, NEAR = 48;

    /** Річ або разова подія на клієнті. */
    static final class Prop {
        Look now;
        float a, b, pa, pb, yaw, pyaw;
        int age, life, gone = -1, heard, owner;
        /** Як зникає: null — просто меншає, інакше розпадається на шматки. */
        Melt melt;
        /** Істота, яку ми малюємо самі: лишається тут, коли сервер її вже прибрав. */
        LivingEntity was;
        boolean fresh;
        /** Сліди оленя: де й коли ступив. */
        final Deque<double[]> steps = new ArrayDeque<>();
        Vec3 last;
        /** Те, що річ запам'ятала для руху: куди дивиться паросток. */
        double look, plook;
        /** Ще одне таке число: нахил потяга. */
        double turn, pturn;

        Prop(Look l) { now = l; a = pa = l.a(); b = pb = l.b(); yaw = pyaw = l.yaw(); age = l.age(); fresh = l.age() < 40; }

        double a(float pt) { return Mth.lerp(pt, pa, a); }
        double b(float pt) { return Mth.lerp(pt, pb, b); }
        double yaw(float pt) { return Mth.rotLerp(pt, pyaw, yaw); }
        /** Секунди від появи. */
        double s(float pt) { return (age + pt) / 20.0; }
        /** 0..1: виростає, коли з'явилася, і ховається, коли сервер про неї забув. */
        double shown(float pt) {
            double in = fresh ? (life + pt) / FADE : 1, out = gone < 0 || melt != null ? 1 : 1 - (gone + pt) / FADE;
            return Pix.ez(Math.min(in, out));
        }
        Entity entity() { return now.entity() < 0 || Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(now.entity()); }
        Vec3 at(float pt) { Entity e = entity(); return e != null ? e.getPosition(pt) : was != null ? was.position() : now.at(); }
        /** Почати зникати; how — див. {@link Melt}. */
        void leave(int how, int kin) { if (gone >= 0) return; gone = 0; if (melts()) melt = new Melt(how, kin, owner); }
        /** Небо, погляди, сліди й те, що на тілі гравця, на шматки не розпадаються. */
        private boolean melts() {
            if (now.entity() >= 0 && was == null) return false;
            return switch (now.kind()) { case SKY, SONG, EYES, GAZE, BITTEN, SNOW, SNIZHKA, GLARE, SCENT, CONE, STARS, SKIES, ALOFT, PULLED, PILLAR, ISLE, WALLS, SPOT, THREAD, THERMAL, SPUN, LEVEL, RAY, VEINS, WERE, SNARED, DEALT -> false; default -> true; };
        }
        boolean mine() { return Minecraft.getInstance().player != null && now.entity() == Minecraft.getInstance().player.getId(); }
    }

    static final Map<Long, Prop> ALL = new LinkedHashMap<>();
    static final List<Prop> CUES = new ArrayList<>();
    private static int clock;
    private static ClientLevel world;

    static double time(double pt) { return (clock + pt) / 20; }

    public static void receive(int owner, List<Look> all) {
        for (Look l : all) {
            if (l.kind() == GONE) { for (Prop p : ALL.values()) if (p.owner == owner) p.leave(l.a() > 0 ? Melt.WON : Melt.LOST, l.n()); continue; }
            if (l.cue()) { Prop p = new Prop(l); p.owner = owner; CUES.add(p); Upyr.cue(p); Mavka.cue(p); Molfar.cue(p); for (Act a : Act.ALL) a.cue(p); if (l.kind() == SHAKE) Edge.shake(l.a()); continue; }
            Prop p = ALL.get(l.key());
            if (p == null) ALL.put(l.key(), p = new Prop(l));
            if ((l.kind() == DANCE || l.kind() == PRESS || l.kind() == HEARTH || l.kind() == ANVIL || l.kind() == FEATHER || l.kind() == LOAD || l.kind() == PULSAR || l.kind() == SISTER || l.kind() == SNIZHKA || l.kind() == SENTRY || l.kind() == CLERK && l.n() == 1) && Math.abs(p.age - l.age()) > 2) p.age = l.age();      // такт рахує сервер
            p.now = l;
            p.owner = owner;
            p.melt = null;
            p.heard = clock;
            p.gone = -1;
        }
    }

    /** Речі цього виду поряд зникають одразу, не чекаючи, доки сервер про них забуде. */
    static void drop(int kind, Vec3 at, double d) { for (Prop p : ALL.values()) if (p.now.kind() == kind && p.gone < 0 && p.now.at().distanceTo(at) < d) p.gone = 0; }
    /** Те саме, але без прощання: замість речі вже грає інша сцена. */
    static void cut(int kind, Vec3 at, double d) { ALL.values().removeIf(p -> p.now.kind() == kind && p.now.at().distanceTo(at) < d); }
    /** Річ цього виду на істоті. */
    static Prop on(int kind, Entity e) {
        for (Prop p : ALL.values()) if (p.now.kind() == kind && p.now.entity() == e.getId()) return p;
        return null;
    }

    static Prop cueOn(int kind, Entity e) {
        for (Prop p : CUES) if (p.now.kind() == kind && p.now.entity() == e.getId()) return p;
        return null;
    }

    /** Останній прийом істоти, якщо він ще триває. */
    static Prop act(Entity e) { Prop last = null; for (Prop p : CUES) if (p.now.kind() == ACTED && p.now.entity() == e.getId()) last = p; return last; }

    private static int lasts(int kind) {
        return switch (kind) {
            case SEAL -> 70; case BITE -> 100; case KNOCK, STEAM -> 24; case KNEEL -> 140; case BATS -> 34; case PETAL -> 40; case GIFT, SCATTER -> 90; case ACTED -> 80; case POTTED -> 20; case SMASH -> 46; case JET -> 12; case FALL -> 30; case BLOOM -> 30; case WAVE -> 26; case FLY -> 36; case HOP -> 20; case GUST -> 44; case NOTED, TURNS -> 14; default -> Act.ALL.stream().mapToInt(a -> a.lasts(kind)).max().orElse(1);
        };
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) { ALL.clear(); CUES.clear(); Edge.reset(); world = mc.level; }
        if (mc.level == null) { Edge.tick(); return; }
        if (mc.isPaused()) return;
        clock++;
        for (Iterator<Prop> i = ALL.values().iterator(); i.hasNext(); ) {
            Prop p = i.next();
            p.pa = p.a; p.pb = p.b; p.pyaw = p.yaw; p.plook = p.look; p.pturn = p.turn;
            p.a += Mth.clamp((p.now.a() - p.a) * .2f, -.08f, .08f);
            p.b += Mth.clamp((p.now.b() - p.b) * .2f, -.08f, .08f);
            p.yaw = Mth.rotLerp(.15f, p.yaw, p.now.yaw());
            p.age++; p.life++;
            if (p.entity() instanceof LivingEntity m && m != mc.player) p.was = m;
            if (p.gone < 0 && (clock - p.heard > SILENCE || p.was != null && p.entity() == null && (p.now.kind() == GUISE || p.now.kind() == GHOST || p.now.kind() == ALPHA || p.now.kind() == RIVAL || p.now.kind() == ZHAROVAR || p.now.kind() == KUTSYI || p.now.kind() == DZYHAR || p.now.kind() == PUP || p.was.getHealth() > 0))) p.leave(Melt.QUIET, -1);
            if (p.gone >= 0 && ++p.gone > (p.melt == null ? FADE : MELT)) { i.remove(); continue; }
            if (p.melt != null) { p.melt.tick(p, mc.level); continue; }
            Upyr.tick(p); Mavka.tick(p); Molfar.tick(p);
            for (Act a : Act.ALL) a.tick(p);
        }
        CUES.removeIf(p -> ++p.age > lasts(p.now.kind()));
        Edge.tick();
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { Upyr.sky(e); return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || ALL.isEmpty() && CUES.isEmpty()) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        PoseStack ps = new PoseStack();
        for (Prop p : ALL.values()) one(mc, p, pt, cam, ps, buf);
        for (Prop p : CUES) one(mc, p, pt, cam, ps, buf);
        Molfar.arcs(new Pix(ps, buf, 0, time(pt)), cam, pt);
        buf.endBatch();
    }

    private static void one(Minecraft mc, Prop p, float pt, Vec3 cam, PoseStack ps, MultiBufferSource buf) {
        Vec3 at = p.at(pt);
        double d = at.distanceTo(cam);
        if (d > (p.now.kind() >= HOOP && p.now.kind() <= THERMAL ? 220 : RANGE) && p.now.kind() != SONG && p.now.kind() != PILLAR) return;
        ps.pushPose();
        // далекий промінь малюється ближче й меншим: на око те саме, а межа видимості й туман його не ховають
        double edge = Math.min(150, mc.options.getEffectiveRenderDistance() * 16 * .6);
        if (p.now.kind() == PILLAR && d > edge) ps.scale((float) (edge / d), (float) (edge / d), (float) (edge / d));
        ps.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Pix x = new Pix(ps, buf, LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, at.y + .6, at.z)), time(pt));
        x.far = d > NEAR;
        if (p.melt != null) {
            p.melt.start(ps, at, pt, p.gone);
            x.melt = p.melt;
            if (p.was != null && p.entity() == null) { body(p, p.was, x, pt); ps.popPose(); return; }
        }
        Upyr.draw(p, x, pt); Mavka.draw(p, x, pt); Molfar.draw(p, x, pt);
        for (Act a : Act.ALL) a.draw(p, x, pt);
        ps.popPose();
    }

    private static boolean ownKind(Prop o) { if (o.now.kind() == DEER || o.now.kind() == WISP || o.now.kind() == ANCESTOR) return true; for (Act a : Act.ALL) if (a.replaces(o)) return true; return false; }

    /** Чи цю істоту малюємо самі. */
    static boolean ownBody(LivingEntity m) {
        for (Prop p : ALL.values()) if (p.now.entity() == m.getId()) { if (p.now.kind() == DEER || p.now.kind() == WISP || p.now.kind() == ANCESTOR) return true; for (Act a : Act.ALL) if (a.replaces(p)) return true; }
        return false;
    }

    /** Істота, яку малюємо самі; false — не наша. */
    private static boolean body(Prop p, LivingEntity m, Pix x, float pt) {
        if (p.now.kind() == GUISE) for (Prop o : ALL.values()) if (o != p && o.now.entity() == p.now.entity() && ownKind(o)) return true;
        for (Act a : Act.ALL) if (a.replaces(p)) { a.entity(p, m, x, pt); return true; }
        switch (p.now.kind()) { case DEER -> Mavka.deer(p, m, x, pt); case WISP -> Mavka.wisp(p, m, x, pt); case ANCESTOR -> Upyr.ancestor(p, m, x, pt); default -> { return false; } }
        return true;
    }

    /** Мертвий такт для істот, яких малюємо самі. */
    @SubscribeEvent
    static void entity(RenderLivingEvent.Pre<?, ?> e) {
        if (ALL.isEmpty() && CUES.isEmpty()) return;
        LivingEntity m = e.getEntity();
        PoseStack ps = e.getPoseStack();
        Prop deer = on(DEER, m), wisp = on(WISP, m), old = on(ANCESTOR, m), bite = cueOn(BITE, m);
        if (bite != null) sway(m, ps, bite.s(e.getPartialTick()));
        Chuhaister.pinned(m, ps, e.getPartialTick());
        Prop own = null;
        Act who = null;
        if (deer == null && wisp == null && old == null) for (Prop p : ALL.values()) if (p.now.entity() == m.getId()) for (Act a : Act.ALL) if ((own == null || own.now.kind() == GUISE) && a.replaces(p)) { own = p; who = a; }
        if (deer == null && wisp == null && old == null && own == null) return;
        e.setCanceled(true);
        ps.pushPose();
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Pix x = new Pix(ps, e.getMultiBufferSource(), e.getPackedLight(), time(e.getPartialTick()));
        x.far = m.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > NEAR * NEAR;
        if (own != null) who.entity(own, m, x, e.getPartialTick());
        else if (deer != null) Mavka.deer(deer, m, x, e.getPartialTick());
        else if (wisp != null) Mavka.wisp(wisp, m, x, e.getPartialTick());
        else Upyr.ancestor(old, m, x, e.getPartialTick());
        ps.popPose();
    }

    /** Упир у польоті: замість моделі гри наш кажан; поки зграя злітається в людину, самої людини ще не видно. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    static void flying(RenderPlayerEvent.Pre e) {
        Prop bat = on(BATTED, e.getEntity()), back = cueOn(BATS, e.getEntity());
        if (back != null && back.now.n() == 1 && back.s(e.getPartialTick()) < 1) { e.setCanceled(true); return; }
        if (bat == null || bat.gone >= 0) return;
        e.setCanceled(true);
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Upyr.flying(e.getEntity(), new Pix(ps, e.getMultiBufferSource(), e.getPackedLight(), time(e.getPartialTick())), e.getPartialTick());
        ps.popPose();
    }

    /** Вовкулака в подобі: замість гравця наш звір, а стрибок через пеньок — сальто. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    static void wild(RenderPlayerEvent.Pre e) {
        if (e.isCanceled() || ALL.isEmpty() && CUES.isEmpty() || e.getEntity().isInvisible()) return;
        float pt = e.getPartialTick();
        PoseStack ps = e.getPoseStack();
        double[] act = Vovkulaka.beast(e.getEntity(), pt);
        Prop flip = cueOn(FLIPPED, e.getEntity());
        if (act == null && flip != null && flip.s(pt) < .6) {
            double a = Math.toRadians(-Mth.rotLerp(pt, e.getEntity().yBodyRotO, e.getEntity().yBodyRot)), turn = Pix.ez(flip.s(pt) / .6) * 6.2832;
            ps.translate(0, .9, 0);
            ps.mulPose(new org.joml.Quaternionf().rotationAxis((float) turn, (float) Math.cos(a), 0, (float) -Math.sin(a)));
            ps.translate(0, -.9, 0);
        }
        if (act == null) return;
        e.setCanceled(true);
        ps.pushPose();
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Vovkulaka.werewolf(e.getEntity(), act, new Pix(ps, e.getMultiBufferSource(), e.getPackedLight(), time(pt)), pt);
        ps.popPose();
    }

    /** Укушений хитається, ніби дрімає. Далі гра малює його сама в цій самій позі. */
    private static void sway(LivingEntity m, PoseStack ps, double s) {
        double k = Math.min(1, s * 2) * Pix.cl(5 - s), a = Math.toRadians(-Mth.rotLerp(.5f, m.yBodyRotO, m.yBodyRot));
        ps.mulPose(new org.joml.Quaternionf().rotationAxis((float) (Math.sin(s * 2.4) * .12 * k), (float) Math.sin(a), 0, (float) Math.cos(a)));
    }

    @SubscribeEvent
    static void out(ClientPlayerNetworkEvent.LoggingOut e) { ALL.clear(); CUES.clear(); Edge.reset(); }

    private Props() {}
}
