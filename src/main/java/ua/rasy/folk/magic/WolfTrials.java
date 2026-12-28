package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ua.rasy.Look;
import ua.rasy.Quests;
import ua.rasy.Rasy;
import ua.rasy.folk.*;

/**
 * Випробування Вовкулаки: пеньок із ножем і три привиди, слід білого оленя, альфа, облава й Ловчий.
 * Прийоми ворогів: спершу замах, який видно ({@link Look#ACTED}), і лише тоді удар, тож від кожного можна ухилитися.
 */
final class WolfTrials {
    /** Ролі для {@link Quests#GUISE}. */
    private static final int HOUND = 7, NETTER = 8, PRIEST = 9, CATCHER = 10;
    /** Прийоми вовків: стрибок, виття, розгін рогами, оглушений, тане, з'являється, хапає збоку. */
    static final int LEAP = 1, CRY = 2, RAM = 3, DAZED = 4, FADE = 5, RISE = 6, SNATCH = 7;
    /** Прийоми Ловчого: помах глевією, сітка, випад; оглушений так само 4. */
    static final int SWEEP = 1, NET = 2, DASH = 3;

    static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }

    // ── спільне ────────────────────────────────────────────────────────────

    private static void act(Run r, Mob m, int move) { Look.show(r.p, Look.on(Look.ACTED, m).n(move)); }

    private static void noise(Run r, Entity at, SoundEvent s, double volume, double pitch) { r.l().playSound(null, at.blockPosition(), s, SoundSource.HOSTILE, (float) volume, (float) pitch); }

    private static Vec3 flat(Vec3 v) { Vec3 f = v.multiply(1, 0, 1); return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize(); }

    private static Vec3 to(Mob m, Entity e) { return flat(e.position().subtract(m.position())); }

    private static void face(Mob m, Vec3 way) { float y = (float) Math.toDegrees(Math.atan2(-way.x, way.z)); m.setYRot(y); m.yBodyRot = y; m.yHeadRot = y; }

    private static void push(Mob m, Vec3 way, double speed, double up) { m.setDeltaMovement(way.x * speed, up, way.z * speed); m.hasImpulse = true; m.hurtMarked = true; }

    /** Удар ворога по гравцеві; true — влучив. */
    private static boolean bite(Run r, Mob m, double reach, float damage, double throwUp) {
        if (m.distanceTo(r.p) > reach || r.p.isCreative()) return false;
        if (r.p.hurt(r.l().damageSources().mobAttack(m), damage)) { Vec3 w = to(m, r.p); r.p.push(w.x * .6, throwUp, w.z * .6); r.p.hurtMarked = true; }
        return true;
    }

    /** Дає істоті роль і одразу каже про неї клієнтові. */
    private static Mob role(Run r, Mob m, int role) {
        if (m == null) return null;
        m.getPersistentData().putInt(Quests.GUISE, role);
        Look.show(r.p, Look.on(Look.GUISE, m).n(r.kin.index | role << 8));
        return m;
    }

    private static int role(Entity e) { return e.getPersistentData().getInt(Quests.GUISE); }

    private static void angry(Mob m, ServerPlayer p) {
        if (p.isCreative()) return;
        if (m instanceof NeutralMob u) { u.setPersistentAngerTarget(p.getUUID()); u.setRemainingPersistentAngerTime(600); }
        m.setTarget(p);
    }

    private static Mob hound(Run r, BlockPos at) {
        Mob m = role(r, r.spawn("minecraft:wolf", at, 16, 4, r.text("hound")), HOUND);
        if (m != null) { Run.set(m, Attributes.MOVEMENT_SPEED, .36); Run.set(m, Attributes.FOLLOW_RANGE, 48); angry(m, r.p); }
        return m;
    }

    /** Оглушує ворога на стільки секунд. */
    private static void daze(Run r, Mob m, int seconds) { m.getPersistentData().putInt("held", seconds); m.setDeltaMovement(Vec3.ZERO); m.setNoAi(true); act(r, m, DAZED); }
    private static boolean held(Mob m) { return m.getPersistentData().getInt("held") > 0; }

    /** Щосекунди: хто відлежав своє, той підводиться. */
    private static void rouse(Run r) {
        for (Mob m : r.mine(64)) if (held(m)) {
            int left = m.getPersistentData().getInt("held") - 1;
            m.getPersistentData().putInt("held", left);
            if (left <= 0) m.setNoAi(false);
        }
    }

    // ── сітка й капкани ────────────────────────────────────────────────────

    /** Гравець заплутався: присідаючи раз по раз, виривається швидше. */
    private static void snare(Run r, int ticks) {
        if (r.p.isCreative()) return;
        r.s().putInt("snare", ticks);
        r.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false));
        r.p.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 200, false, false));
        Look.show(r.p, Look.on(Look.SNARED, r.p));
        r.bar(r.text("torn"));
    }

    private static void struggle(Run r) {
        int left = r.s().getInt("snare");
        if (left <= 0) return;
        boolean down = r.p.isShiftKeyDown();
        if (down && !r.s().getBoolean("shift")) { left -= 14; noise(r, r.p, SoundEvents.LEASH_KNOT_PLACE, 1, .7); }
        r.s().putBoolean("shift", down);
        r.s().putInt("snare", --left);
        if (left > 0) { if (left % 20 == 0) Look.show(r.p, Look.on(Look.SNARED, r.p)); return; }
        r.p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        r.p.removeEffect(MobEffects.JUMP);
        Look.show(r.p, Look.on(Look.TORN, r.p));
    }

    private static List<CompoundTag> traps(Run r) { return r.s().getList("traps", Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast).toList(); }

    private static void lay(Run r, int n) {
        ListTag all = new ListTag();
        for (int i = 0; i < n; i++) {
            BlockPos at = null;
            for (int t = 0; t < 12; t++) {
                BlockPos q = Site.near(r.l(), r.p.blockPosition(), 5, 12, r.p.getRandom());
                if (all.stream().allMatch(c -> BlockPos.of(((CompoundTag) c).getLong("p")).distSqr(q) > 9)) { at = q; break; }
            }
            if (at == null) continue;
            CompoundTag c = new CompoundTag();
            c.putLong("p", at.asLong());
            all.add(c);
        }
        r.s().put("traps", all);
        jaws(r);
    }

    private static void jaws(Run r) { Look.show(r.p, traps(r).stream().map(c -> Look.at(Look.TRAP, BlockPos.of(c.getLong("p"))).v(c.getInt("shut") > 0 ? 1 : 0, 0).n(1)).toList()); }

    /** Капкани хапають і гравця, і ловчих: туди їх можна заманити. */
    private static void trapped(Run r) {
        if (r.p.tickCount % 2 != 0) return;
        for (CompoundTag c : traps(r)) {
            if (c.getInt("shut") > 0) continue;
            Vec3 at = BlockPos.of(c.getLong("p")).getBottomCenter();
            Mob m = r.mine(48).stream().filter(e -> !held(e) && e.position().distanceTo(at) < (role(e) == CATCHER ? 1.5 : 1.05)).findFirst().orElse(null);
            boolean me = m == null && !r.p.isCreative() && r.p.position().distanceTo(at) < .85;
            if (m == null && !me) continue;
            c.putInt("shut", 12);
            Look.show(r.p, Look.at(Look.SNAPPED, at));
            r.l().playSound(null, BlockPos.containing(at), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 2, 1.5f);
            if (me) { r.p.hurt(r.l().damageSources().cactus(), 4); snare(r, 50); }
            else { m.hurt(r.l().damageSources().playerAttack(r.p), role(m) == CATCHER ? 16 : 10); if (m.isAlive()) daze(r, m, role(m) == CATCHER ? 4 : 3); }
            jaws(r);
        }
    }

    private static void rearm(Run r) { for (CompoundTag c : traps(r)) if (c.getInt("shut") > 0) c.putInt("shut", c.getInt("shut") - 1); jaws(r); }

    /** Сітка летить туди, де гравець стояв, коли її кинули. */
    private static void net(Run r, Mob m, CompoundTag d, int t, int throwAt) {
        if (t == throwAt) {
            Vec3 at = r.p.position();
            d.putDouble("nx", at.x); d.putDouble("ny", at.y); d.putDouble("nz", at.z);
            Look.show(r.p, Look.from(Look.NETTED, m.position().add(0, 1.6, 0), at).n(9));
            noise(r, m, SoundEvents.FISHING_BOBBER_THROW, 1.6, .6);
        }
        if (t == throwAt + 9) {
            Vec3 at = new Vec3(d.getDouble("nx"), d.getDouble("ny"), d.getDouble("nz"));
            if (r.p.position().distanceTo(at) < 1.9) snare(r, 70);
            r.l().playSound(null, BlockPos.containing(at), SoundEvents.CHAIN_FALL, SoundSource.HOSTILE, 1.5f, .8f);
        }
    }

    /** Священник лікує пораненого, поки його не вдарили: тоді нитка рветься на три секунди. */
    private static List<Look> mend(Run r, List<Mob> all) {
        List<Look> out = new ArrayList<>();
        for (Mob o : all) if (role(o) == PRIEST) {
            CompoundTag d = o.getPersistentData();
            int cut = d.getInt("cut");
            if (cut > 0) { d.putInt("cut", cut - 1); continue; }
            Mob hurt = all.stream().filter(m -> role(m) != PRIEST && m.distanceTo(o) < 18 && m.getHealth() < m.getMaxHealth()).max(Comparator.comparingDouble(m -> m.getMaxHealth() - m.getHealth())).orElse(null);
            if (hurt == null || held(o)) continue;
            hurt.heal(role(hurt) == CATCHER ? 2 : 1);
            out.add(Look.on(Look.THREAD, o).n(hurt.getId()));
        }
        return out;
    }

    private static void cut(Run r, LivingEntity to) {
        if (role(to) != PRIEST) return;
        to.getPersistentData().putInt("cut", 3);
        Look.show(r.p, Look.at(Look.SNAP, to.position()));
    }

    // ── I. пеньок ──────────────────────────────────────────────────────────

    /** Тричі перекинутися через пеньок і щоразу здолати привида; четвертий раз прокидається звір. */
    static final class Stump extends Stage {
        private static final String[] CALL = {"ghost", "ghost2", "ghost3"};
        /** Скільки секунд гравець побуде звіром. */
        private static final int WILD = 8;

        static BlockPos at(Run r) { return BlockPos.of(r.m.getLong("stump")); }

        @Override protected void begin(Run r) { r.place(at(r), mark()); look(r); }

        private static void look(Run r) {
            int n = r.s().getInt("n");
            Look.show(r.p, Look.at(Look.STUMP, at(r)).n(n).v(r.s().getInt("wild") > 0 ? 1 : 0, 0));
            if (r.entity("w") instanceof Mob w) Look.show(r.p, Look.on(Look.GHOST, w).n(n));
        }

        @Override protected void second(Run r) {
            CompoundTag s = r.s();
            int wild = s.getInt("wild");
            if (wild > 0) {
                s.putInt("wild", wild - 1);
                if (wild == 6) Vovkulaka.howl(r.p);
                if (wild > 2) Look.show(r.p, Look.on(Look.WERE, r.p));
                else if (wild == 2) Vovkulaka.morph(r.p, false);
                else { r.give(knife(r)); r.next(); return; }
            } else if (!Quests.night(r.l())) { r.fail("dawn"); return; }
            look(r);
            rouse(r);
            if (s.hasUUID("w") && r.entity("w") == null) s.remove("w");
            if (r.entity("w") instanceof Mob w) angry(w, r.p);
        }

        private static ItemStack knife(Run r) {
            ItemStack i = new ItemStack(Items.IRON_SWORD);
            i.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, r.text("knife").withStyle(q -> q.withItalic(false)));
            return i;
        }

        @Override protected boolean click(Run r, BlockPos b, ItemStack held) { if (!b.equals(at(r))) return false; r.bar(r.text(r.s().hasUUID("w") ? "fight" : "h1")); return true; }

        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            Vec3 now = r.p.position(), c = at(r).getBottomCenter();
            double speed = s.contains("x") ? Math.hypot(now.x - s.getDouble("x"), now.z - s.getDouble("z")) : 0, d = Math.hypot(now.x - c.x, now.z - c.z);
            s.putDouble("x", now.x); s.putDouble("z", now.z);
            if (r.entity("w") instanceof Mob w && w.isAlive()) haunt(r, w);
            if (d > 1.7) s.remove("over");
            if (d > 1.15 || now.y - c.y < .5 || now.y - c.y > 3 || speed < .05 || s.getBoolean("over")) return;
            s.putBoolean("over", true);
            jump(r);
        }

        private void jump(Run r) {
            CompoundTag s = r.s();
            if (s.getInt("wild") > 0) return;
            if (s.hasUUID("w")) { r.note("kill_first"); Look.show(r.p, Look.at(Look.CLANG, at(r)).v(1, 0)); return; }
            int n = s.getInt("n");
            Look.show(r.p, Look.on(Look.FLIPPED, r.p), Look.at(Look.CLANG, at(r)));
            if (n >= 3) {
                s.putInt("wild", WILD);
                Look.show(r.p, Look.at(Look.PULL, at(r)));
                Vovkulaka.morph(r.p, true);
                r.effect(MobEffects.MOVEMENT_SPEED, WILD, 1);
                r.effect(MobEffects.JUMP, WILD, 1);
                r.say("wild");
                look(r);
                return;
            }
            Mob w = r.spawn("minecraft:wolf", Site.near(r.l(), at(r), 4, 7, r.p.getRandom()), 14 + 6 * n, 3 + n, r.text(CALL[n]));
            if (w == null) return;
            angry(w, r.p);
            s.putUUID("w", w.getUUID());
            s.putInt("gt", 0);
            Look.show(r.p, Look.at(Look.SMOKE, w.position()));
            act(r, w, RISE);
            look(r);
            r.sound(SoundEvents.WOLF_GROWL, .8f);
            r.say("g" + n);
        }

        /** Вдача привида: сірий стрибає, чорний зникає й заходить зі спини, рогатий бере розгін, і його можна звести на пеньок. */
        private static void haunt(Run r, Mob w) {
            CompoundTag s = r.s();
            int t = s.getInt("gt") + 1, n = s.getInt("n");
            s.putInt("gt", t);
            if (held(w)) { s.putInt("gt", 20); return; }
            if (n == 0) {
                int u = t % 70;
                if (u == 40 && w.distanceTo(r.p) < 9) { s.putBoolean("go", true); w.getNavigation().stop(); face(w, to(w, r.p)); act(r, w, LEAP); noise(r, w, SoundEvents.WOLF_GROWL, 1, 1.3); }
                if (!s.getBoolean("go")) return;
                if (u > 40 && u < 51) w.getNavigation().stop();
                if (u == 51) push(w, to(w, r.p), Mth.clamp(w.distanceTo(r.p) * .17, .5, 1.3), .42);
                if (u > 52 && u < 62 && bite(r, w, 1.6, 4, .25) || u >= 62) s.remove("go");
            } else if (n == 1) {
                int u = t % 110;
                if (u == 50) { act(r, w, FADE); noise(r, w, SoundEvents.PHANTOM_AMBIENT, 1, .6); }
                if (u > 50 && u < 84) w.getNavigation().stop();
                if (u == 62) {
                    Vec3 back = flat(r.p.getLookAngle()).scale(-3.4).add(r.p.position());
                    BlockPos f = Site.floor(r.l(), Mth.floor(back.x), r.p.getBlockY(), Mth.floor(back.z), 4);
                    if (f != null) w.teleportTo(f.getX() + .5, f.getY(), f.getZ() + .5);
                    face(w, to(w, r.p));
                    act(r, w, RISE);
                    noise(r, w, SoundEvents.WOLF_GROWL, 1.4, .5);
                }
                if (u == 72) { face(w, to(w, r.p)); act(r, w, LEAP); }
                if (u == 83) push(w, to(w, r.p), .8, .34);
                if (u == 88) bite(r, w, 2.1, 6, .25);
            } else {
                int u = t % 130;
                if (u == 50) { face(w, to(w, r.p)); act(r, w, RAM); noise(r, w, SoundEvents.RAVAGER_STUNNED, 1, 1.4); s.putBoolean("go", true); }
                if (!s.getBoolean("go")) return;
                if (u > 50 && u < 74) { w.getNavigation().stop(); if (u < 66) face(w, to(w, r.p)); }
                if (u == 66) { Vec3 way = to(w, r.p); s.putDouble("wx", way.x); s.putDouble("wz", way.z); }
                if (u < 74) return;
                Vec3 way = new Vec3(s.getDouble("wx"), 0, s.getDouble("wz"));
                push(w, way, .85, w.getDeltaMovement().y);
                face(w, way);
                Vec3 c = at(r).getBottomCenter();
                if (Math.hypot(w.getX() - c.x, w.getZ() - c.z) < 1.75) {
                    s.remove("go");
                    w.setHealth(Math.max(1, w.getHealth() - 12));
                    daze(r, w, 4);
                    Look.show(r.p, Look.at(Look.CLANG, at(r)).v(1, 1), Look.at(Look.SMOKE, w.position()));
                    noise(r, w, SoundEvents.SHIELD_BREAK, 1.5, .6);
                } else if (bite(r, w, 1.7, 7, .45) || u > 104) s.remove("go");
            }
        }

        @Override
        protected void died(Run r, LivingEntity dead, Entity killer) {
            if (!r.s().hasUUID("w") || !dead.getUUID().equals(r.s().getUUID("w"))) return;
            r.s().remove("w");
            r.s().remove("go");
            r.s().putInt("n", r.s().getInt("n") + 1);
            Look.show(r.p, Look.at(Look.SMOKE, dead.position()), Look.at(Look.CLANG, at(r)), Look.from(Look.SOUL, dead.position().add(0, .8, 0), at(r).getCenter()));
            look(r);
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected BlockPos goal(Run r) { return at(r); }
        @Override protected Component hint(Run r) { return r.text(r.s().getInt("wild") > 0 ? "wild" : r.s().getInt("n") >= 3 ? "take" : r.s().hasUUID("w") ? r.s().getInt("n") == 2 ? "fight3" : "fight" : "h1"); }
    }

    // ── II. слід ───────────────────────────────────────────────────────────

    /** Шість підказок: справжня має шерсть і рівний запах, біля хибної ловчі поставили капкан і пустили гончаків. */
    static final class Clues extends Stage {
        @Override protected void begin(Run r) { r.s().putDouble("a", r.p.getRandom().nextDouble() * Math.PI * 2); lay(r); }

        private void lay(Run r) {
            double a = r.s().getDouble("a") + (r.p.getRandom().nextDouble() - .5) * 1.4;
            r.s().putDouble("a", a);
            boolean flip = r.p.getRandom().nextBoolean();
            r.s().putLong("yes", put(r, a + (flip ? .5 : -.5)).asLong());
            r.s().putLong("no", put(r, a + (flip ? -.5 : .5)).asLong());
            r.s().putInt("kind", r.s().getInt("n") % 3);
            look(r);
        }

        /** n: перший біт — справжній, далі вид: кущ, обгризена кора, лежанка. */
        private static void look(Run r) {
            List<Look> all = new ArrayList<>();
            for (String k : List.of("yes", "no")) if (r.s().contains(k)) all.add(Look.at(Look.SCENT, BlockPos.of(r.s().getLong(k))).n((k.equals("yes") ? 1 : 0) | r.s().getInt("kind") << 1));
            Look.tell(r.p, all);
        }

        private static BlockPos put(Run r, double a) {
            BlockPos c = r.p.blockPosition().offset((int) (Math.cos(a) * 26), 0, (int) (Math.sin(a) * 26)), at = Site.near(r.l(), c, 0, 6, r.p.getRandom());
            r.place(at, mark());
            return at;
        }

        @Override protected void second(Run r) { if (!Quests.night(r.l())) { r.fail("dawn"); return; } look(r); }
        @Override protected void tick(Run r) { struggle(r); }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            CompoundTag s = r.s();
            if (s.contains("no") && b.asLong() == s.getLong("no")) {
                r.note("false_trail");
                Look.show(r.p, Look.at(Look.CAW, b), Look.at(Look.SNAPPED, r.p.position()));
                r.l().playSound(null, b, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 2, 1.5f);
                r.p.hurt(r.l().damageSources().cactus(), 3);
                snare(r, 50);
                for (int i = 0; i < 2; i++) hound(r, Site.near(r.l(), r.p.blockPosition(), 8, 13, r.p.getRandom()));
                r.place(b, Blocks.AIR.defaultBlockState());
                s.remove("no");
                return true;
            }
            if (b.asLong() != s.getLong("yes")) return false;
            int n = s.getInt("n") + 1;
            s.putInt("n", n);
            r.sound(SoundEvents.FOX_SNIFF, 1);
            Look.show(r.p, Look.from(Look.SOUL, b.getCenter(), r.p.getEyePosition().subtract(0, .4, 0)));
            r.place(b, Blocks.AIR.defaultBlockState());
            if (s.contains("no")) r.place(BlockPos.of(s.getLong("no")), Blocks.AIR.defaultBlockState());
            if (n < 6) { lay(r); return true; }
            r.m.putLong("last", b.asLong());
            r.next();
            return true;
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 6; }
    }

    /** Білий олень у капкані ловчих: розтиснути дуги, поки гончаки не дають спокою. */
    static final class Snared extends Stage {
        private static final int PRY = 4;

        @Override
        protected void begin(Run r) {
            BlockPos from = r.m.contains("last") ? BlockPos.of(r.m.getLong("last")) : r.p.blockPosition();
            Mob d = r.spawn("minecraft:goat", Site.near(r.l(), from, 6, 10, r.p.getRandom()), 40, 0, r.text("deer"));
            if (d == null) return;
            d.setNoAi(true);
            d.setInvulnerable(true);
            d.setSilent(true);
            r.s().putUUID("deer", d.getUUID());
            r.s().putLong("at", d.blockPosition().asLong());
            look(r, d);
            for (int i = 0; i < 3; i++) hound(r, Site.near(r.l(), d.blockPosition(), 5, 9, r.p.getRandom()));
            r.l().playSound(null, d.blockPosition(), SoundEvents.GOAT_SCREAMING_HURT, SoundSource.NEUTRAL, 3, .7f);
        }

        private static void look(Run r, Entity d) {
            boolean free = r.s().contains("bye");
            Look.show(r.p, Look.on(Look.WHITE, d).v(free ? 1 : 0, r.s().getInt("n") / (double) PRY));
            if (!free) Look.show(r.p, Look.at(Look.TRAP, d.position()).v(1 - r.s().getInt("n") / (double) PRY * .8, 1));
        }

        @Override
        protected void second(Run r) {
            Entity d = r.entity("deer");
            if (d == null) { if (r.s().getInt("lost") > 5) r.redo("lost"); r.s().putInt("lost", r.s().getInt("lost") + 1); return; }
            look(r, d);
            if (!r.s().contains("bye")) return;
            int bye = r.s().getInt("bye") - 1;
            r.s().putInt("bye", bye);
            if (bye > 0) return;
            Look.show(r.p, Look.at(Look.GONEWHITE, d.position()).yaw(((Mob) d).yBodyRot));
            d.discard();
            r.next();
        }

        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            if (e != r.entity("deer")) return false;
            if (r.s().contains("bye") || r.p.tickCount - r.s().getInt("last") < 8 && r.p.tickCount >= r.s().getInt("last")) return true;
            if (r.mine(14).stream().anyMatch(m -> role(m) == HOUND)) { r.note("kill_first"); return true; }
            r.s().putInt("last", r.p.tickCount);
            int n = r.s().getInt("n") + 1;
            r.s().putInt("n", n);
            Look.show(r.p, Look.at(Look.CLANG, e.position()), Look.on(Look.ACTED, e).n(1));
            r.l().playSound(null, e.blockPosition(), n < PRY ? SoundEvents.CHAIN_HIT : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.6f, .7f + .1f * n);
            if (n >= PRY) { r.s().putInt("bye", 5); r.say("free"); }
            look(r, e);
            return true;
        }

        @Override protected int have(Run r) { return Math.min(PRY, r.s().getInt("n")); }
        @Override protected int need(Run r) { return PRY; }
        @Override protected BlockPos goal(Run r) { return r.s().contains("at") ? BlockPos.of(r.s().getLong("at")) : null; }
    }

    // ── III. альфа ─────────────────────────────────────────────────────────

    /** Альфа стрибає, хапає збоку, а поранений скликає зграю. Коли ледве живий, лягає: удар добиває, кістка щадить. */
    static final class Alpha extends Duel {
        Alpha() {
            super(Foe.of("", "", "minecraft:wolf"), 120, 6, "alpha");
            dress((r, m) -> { Run.set(m, Attributes.SCALE, 1.7); Run.set(m, Attributes.MOVEMENT_SPEED, .36); Run.set(m, Attributes.KNOCKBACK_RESISTANCE, .7); r.s().putLong("yard", r.p.blockPosition().asLong()); });
            each((r, m) -> {
                rouse(r);
                boolean down = r.s().getBoolean("down");
                if (!down) angry(m, r.p);
                look(r, m);
                if (m.getHealth() > m.getMaxHealth() * .14 || down) return;
                r.s().putBoolean("down", true);
                m.getPersistentData().remove("held");
                m.setNoAi(true);
                m.setDeltaMovement(Vec3.ZERO);
                r.mine(48).forEach(o -> { if (o != m) r.vanish(o); });
                look(r, m);
                r.say("mercy");
            });
        }

        private static void look(Run r, Mob m) {
            List<Look> all = new ArrayList<>(List.of(Look.on(Look.ALPHA, m).v(r.s().getBoolean("down") ? 1 : 0, 0), Look.at(Look.PACK, BlockPos.of(r.s().getLong("yard"))).v(r.s().getBoolean("down") ? 1 : 0, 0)));
            for (Mob o : r.mine(48)) if (o != m) all.add(Look.on(Look.ALPHA, o).n(1));
            Look.show(r.p, all);
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!(foe(r) instanceof Mob m) || !m.isAlive() || s.getBoolean("down") || held(m)) return;
            int t = s.getInt("t") + 1, move = s.getInt("move");
            s.putInt("t", t);
            if (move == 0) {
                if (m.distanceTo(r.p) < 2.3) m.getNavigation().stop();                         // не топче гравця, тримає відстань удару
                if (t < 45) return;
                double far = m.distanceTo(r.p);
                int calls = s.getInt("calls");
                move = m.getHealth() < m.getMaxHealth() * (calls == 0 ? .68 : .36) && calls < 2 ? CRY : far < 4 ? SNATCH : far < 14 ? LEAP : 0;
                if (move == 0) return;
                s.putInt("move", move);
                s.putInt("t", 0);
                m.getNavigation().stop();
                face(m, to(m, r.p));
                act(r, m, move);
                noise(r, m, move == CRY ? SoundEvents.WOLF_HOWL : SoundEvents.WOLF_GROWL, 2, move == CRY ? .6 : .55);
                return;
            }
            m.getNavigation().stop();
            switch (move) {
                case LEAP -> {
                    if (t < 14) face(m, to(m, r.p));
                    if (t == 14) { push(m, to(m, r.p), Mth.clamp(m.distanceTo(r.p) * .17, .6, 1.9), .46); noise(r, m, SoundEvents.RAVAGER_ATTACK, 1.2, 1.2); }
                    if (t > 15 && t < 27 && bite(r, m, 2.5, 9, .4)) { over(s); return; }
                    if (t >= 27) { over(s); daze(r, m, 2); }                                  // промахнувся: ковзає й мить не може встати
                }
                case SNATCH -> {
                    if (t < 9) face(m, to(m, r.p));
                    if (t == 11 && to(m, r.p).dot(Vec3.directionFromRotation(0, m.yBodyRot)) > .2) bite(r, m, 3.6, 8, .3);
                    if (t >= 24) over(s);
                }
                default -> {
                    if (t == 26) {
                        s.putInt("calls", s.getInt("calls") + 1);
                        for (int i = 0; i < 2; i++) {
                            Mob o = r.spawn("minecraft:wolf", Site.near(r.l(), m.blockPosition(), 7, 11, r.p.getRandom()), 12, 3, r.text("pack"));
                            if (o != null) angry(o, r.p);
                        }
                        look(r, m);
                    }
                    if (t >= 44) over(s);
                }
            }
        }

        private static void over(CompoundTag s) { s.putInt("move", 0); s.putInt("t", 0); }

        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            if (!r.s().getBoolean("down") || !held.is(Items.BONE) || e != foe(r)) return false;
            held.consume(1, r.p);
            Quests.data(r.p).putString("alpha", "spared");
            Look.show(r.p, Look.at(Look.MERCY, e.position()).yaw(((LivingEntity) e).yBodyRot));
            r.l().playSound(null, e.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL, 4, .7f);
            e.discard();
            r.next();
            return true;
        }

        @Override protected void died(Run r, LivingEntity dead, Entity killer) { if (dead == foe(r)) { Quests.data(r.p).putString("alpha", "killed"); Look.show(r.p, Look.at(Look.ASH, dead.position()).yaw(dead.yBodyRot)); } super.died(r, dead, killer); }
        @Override protected Component hint(Run r) { return r.text(r.s().getBoolean("down") ? "mercy" : "h0"); }
    }

    // ── IV. облава ─────────────────────────────────────────────────────────

    /** Чотири загони ловчих, кожен інший. Довкола капкани: вони хапають і самих ловчих. */
    static final class Hunt extends Stage {
        /** Стрільці, ловці із сіткою, гончаки, священники. */
        private static final int[][] SQUADS = {{2, 0, 2, 0}, {1, 1, 3, 0}, {2, 2, 1, 1}, {3, 1, 3, 1}};
        private static final int REST = 5;

        @Override
        protected void begin(Run r) {
            r.s().putLong("c", r.p.blockPosition().asLong());
            r.s().putString("dim", r.l().dimension().location().toString());
            r.s().putInt("rest", 4);
            lay(r, 5);
        }

        private static void squad(Run r, int[] w) {
            double a = r.p.getRandom().nextDouble() * Mth.TWO_PI;
            BlockPos from = Site.near(r.l(), r.p.blockPosition().offset((int) (Math.cos(a) * 15), 0, (int) (Math.sin(a) * 15)), 0, 5, r.p.getRandom());
            for (int k = 0; k < 4; k++) for (int i = 0; i < w[k]; i++) {
                BlockPos at = Site.near(r.l(), from, 0, 4, r.p.getRandom());
                if (k == 2) { hound(r, at); continue; }
                Mob m = r.spawn(k == 0 ? "minecraft:pillager" : k == 1 ? "minecraft:vindicator" : "minecraft:evoker", at, k == 3 ? 24 : 22, k == 1 ? 6 : 0, r.text(k == 0 ? "shooter" : k == 1 ? "netter" : "priest"));
                if (m == null) continue;
                if (k > 0) role(r, m, k == 1 ? NETTER : PRIEST);
                if (k == 3) { m.goalSelector.removeAllGoals(g -> !(g instanceof net.minecraft.world.entity.ai.goal.FloatGoal)); m.targetSelector.removeAllGoals(g -> true); }
                Run.set(m, Attributes.FOLLOW_RANGE, 48);
            }
            r.l().playSound(null, from, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 1.2f);
        }

        @Override
        protected void second(Run r) {
            CompoundTag s = r.s();
            if (!s.getString("dim").equals(r.l().dimension().location().toString()) || r.p.distanceToSqr(BlockPos.of(s.getLong("c")).getCenter()) > 64 * 64) { r.redo("left"); return; }
            rearm(r);
            rouse(r);
            List<Mob> all = r.mine(64);
            int n = s.getInt("n");
            if (s.getInt("rest") > 0) {
                s.putInt("rest", s.getInt("rest") - 1);
                if (s.getInt("rest") == 0) { squad(r, SQUADS[n]); s.putInt("age", 0); }
                return;
            }
            if (all.isEmpty()) {
                s.putInt("n", ++n);
                if (n >= SQUADS.length) { r.next(); return; }
                s.putInt("rest", REST);
                Quests.sendState(r.p, false);
                return;
            }
            int age = s.getInt("age") + 1;
            s.putInt("age", age);
            List<Look> looks = mend(r, all);
            for (Mob m : all) {
                if (role(m) == 0) looks.add(Look.on(Look.HUNTER, m).n(1));
                if (role(m) == PRIEST) { follow(r, m, all); continue; }
                if (m.getTarget() == null) angry(m, r.p);
                if (age > 45) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
                if (m.distanceTo(r.p) > 40) { Vec3 at = Site.near(r.l(), r.p.blockPosition(), 9, 14, r.p.getRandom()).getBottomCenter(); m.teleportTo(at.x, at.y, at.z); }
            }
            Look.show(r.p, looks);
        }

        @Override
        protected void tick(Run r) {
            struggle(r);
            trapped(r);
            for (Mob m : r.mine(24)) if (role(m) == NETTER && !held(m)) {
                CompoundTag d = m.getPersistentData();
                int t = d.getInt("nt") + 1;
                double far = m.distanceTo(r.p);
                if (t == 60 && (far < 3 || far > 13 || r.s().getInt("snare") > 0 || !m.hasLineOfSight(r.p))) t = 40;
                if (t == 60) { act(r, m, 1); face(m, to(m, r.p)); }
                if (t > 60 && t < 84) m.getNavigation().stop();
                net(r, m, d, t, 74);
                d.putInt("nt", t > 90 ? -50 : t);
            }
        }

        @Override protected void dealt(Run r, LivingEntity to, net.minecraft.world.damagesource.DamageSource s, float amount) { cut(r, to); }
        @Override protected void died(Run r, LivingEntity dead, Entity killer) { if (dead instanceof AbstractVillager && dead.distanceToSqr(r.p) < 4096) r.fail("villager"); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return SQUADS.length; }
        @Override protected void end(Run r) { r.each(80, m -> { if (m.isAlive()) r.vanish(m); }); }
    }

    /** Священник тримається за спинами своїх. */
    private static void follow(Run r, Mob m, List<Mob> all) {
        Mob near = all.stream().filter(o -> role(o) != PRIEST).min(Comparator.comparingDouble(o -> o.distanceToSqr(m))).orElse(null);
        Vec3 to = near == null ? m.position().add(to(m, r.p).scale(-6)) : near.position().add(flat(near.position().subtract(r.p.position())).scale(4).yRot(m.getId() % 2 == 0 ? .7f : -.7f));
        if (m.position().distanceTo(to) > 2) m.getNavigation().moveTo(to.x, to.y, to.z, 1); else m.getLookControl().setLookAt(r.p);
    }

    /** Ловчий: помах довкола себе, сітка здалеку й випад. Випадом він сам може влетіти в капкан. */
    static final class Catcher extends Duel {
        Catcher() {
            super(Foe.of("", "", "minecraft:vindicator"), 150, 8, "leader");
            dress((r, m) -> { role(r, m, CATCHER); Run.set(m, Attributes.SCALE, 1.15); Run.set(m, Attributes.KNOCKBACK_RESISTANCE, .8); });
            each((r, m) -> {
                rearm(r);
                rouse(r);
                List<Mob> all = r.mine(48);
                List<Look> looks = mend(r, all);
                looks.add(Look.on(Look.HUNTER, m).n(2));
                for (Mob o : all) if (role(o) == PRIEST) follow(r, o, all);
                Look.show(r.p, looks);
            });
        }

        @Override
        protected void begin(Run r) {
            super.begin(r);
            for (int i = 0; i < 2; i++) {
                Mob o = role(r, r.spawn("minecraft:evoker", Site.near(r.l(), r.p.blockPosition(), 10, 14, r.p.getRandom()), 26, 0, r.text("priest")), PRIEST);
                if (o != null) { o.goalSelector.removeAllGoals(g -> !(g instanceof net.minecraft.world.entity.ai.goal.FloatGoal)); o.targetSelector.removeAllGoals(g -> true); }
            }
            lay(r, 4);
        }

        @Override
        protected void tick(Run r) {
            struggle(r);
            trapped(r);
            CompoundTag s = r.s();
            if (!(foe(r) instanceof Mob m) || !m.isAlive()) return;
            if (held(m)) { s.putInt("move", 0); s.putInt("t", 20); return; }
            int t = s.getInt("t") + 1, move = s.getInt("move");
            s.putInt("t", t);
            if (move == 0) {
                if (m.distanceTo(r.p) < 2.3) m.getNavigation().stop();
                if (t < 50) return;
                double far = m.distanceTo(r.p);
                int c = s.getInt("count");
                move = far < 4.5 ? SWEEP : far > 16 ? 0 : c % 2 == 0 ? NET : DASH;
                if (move == 0) return;
                s.putInt("count", c + 1);
                s.putInt("move", move);
                s.putInt("t", 0);
                m.getNavigation().stop();
                face(m, to(m, r.p));
                act(r, m, move);
                noise(r, m, move == DASH ? SoundEvents.RAVAGER_ROAR : SoundEvents.VINDICATOR_CELEBRATE, 1.5, move == DASH ? 1.4 : .7);
                return;
            }
            m.getNavigation().stop();
            switch (move) {
                case SWEEP -> {
                    if (t < 14) face(m, to(m, r.p));
                    if (t == 19) { noise(r, m, SoundEvents.PLAYER_ATTACK_SWEEP, 2, .6); bite(r, m, 4.8, 11, .35); }
                    if (t >= 36) rest(s);
                }
                case NET -> { if (t < 14) face(m, to(m, r.p)); net(r, m, s, t, 15); if (t >= 32) rest(s); }
                default -> {
                    if (t < 15) { face(m, to(m, r.p)); return; }
                    if (t == 15) { Vec3 w = to(m, r.p); s.putDouble("wx", w.x); s.putDouble("wz", w.z); }
                    if (t < 20) return;
                    Vec3 w = new Vec3(s.getDouble("wx"), 0, s.getDouble("wz"));
                    if (t < 32) { push(m, w, 1.05, Math.min(0, m.getDeltaMovement().y)); face(m, w); if (!s.getBoolean("did") && bite(r, m, 2.2, 12, .4)) s.putBoolean("did", true); }
                    if (t >= 44) { s.remove("did"); rest(s); }
                }
            }
        }

        private static void rest(CompoundTag s) { s.putInt("move", 0); s.putInt("t", 0); }

        @Override protected void dealt(Run r, LivingEntity to, net.minecraft.world.damagesource.DamageSource s, float amount) { cut(r, to); }
        @Override protected Component hint(Run r) { return r.text(r.mine(48).stream().anyMatch(m -> role(m) == PRIEST) ? "h1" : "h1b"); }
    }

    // ── V. три серця ───────────────────────────────────────────────────────

    /** Серце кожного звіра летить до Вовкулаки. */
    static final class Hearts extends Slay {
        private Vec3 at;
        Hearts(Foe... f) { super(f); }
        @Override protected void died(Run r, LivingEntity dead, Entity killer) { at = dead.position().add(0, dead.getBbHeight() * .5, 0); super.died(r, dead, killer); }
        @Override protected void won(Run r, String id) {
            if (at == null || at.distanceTo(r.p.position()) > 90) return;
            Look.show(r.p, Look.from(Look.HEARTED, at, r.p.position().add(0, 1.2, 0)).n(have(r)));
            Vovkulaka.howl(r.p);
        }
    }

    private WolfTrials() {}
}
