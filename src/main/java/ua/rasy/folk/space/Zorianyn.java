package ua.rasy.folk.space;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Зорянин: мандрівник між планетами. */
public final class Zorianyn extends Folk {
    public static final Zorianyn KIN = new Zorianyn();
    public final Skill EYES = skill("EYES", 1, 1), DRIFT = skill("DRIFT", 2, 3), LEAP = spell("LEAP", 3, "teleport"), TOUGH = skill("TOUGH", 3, 3), SUIT = skill("SUIT", 4, 1), LINES = skill("LINES", 4, 3),
            STARFALL = spell("STARFALL", 5, "starfall"), LUNGS = skill("LUNGS", 5, 1), CORE = skill("CORE", 5, 3);

    private Zorianyn() {
        super(16, "zorianyn");
        flaw("earth", "generic.movement_speed", PART, Planet::earth, -.15, -.15, -.15, -.15, 0);
        gift(DRIFT, "generic.movement_speed", PART, Planet::space, .2, .25, .3);
        gift(TOUGH, "generic.max_health", ADD, 4, 6, 8);
        gift(CORE, "generic.max_health", ADD, 10, 12, 14);
        gift(SUIT, "generic.oxygen_bonus", ADD, 1);
        gift(LINES, "irons_spellbooks:spell_power", PART, .2, .25, .3);

        trail(1).from(Level.OVERWORLD).add(0, new Gazing())
                .add(1, new Reach(7, 300) { @Override protected void second(Run r) { if (dawn(r)) return; super.second(r); } }.soft())
                .add(1, new Marks(1, Marks.How.CLICK, "", () -> Rasy.MARK.get().defaultBlockState(), () -> Blocks.AIR.defaultBlockState()).spread(3, 9).glow(ParticleTypes.END_ROD)
                        .shown((r, i) -> Look.show(r.p, Look.at(Look.METEOR, BlockPos.of(Marks.all(r).get(0).getLong("p")))))
                        .drawn(r -> { if (!dawn(r)) for (CompoundTag c : Marks.all(r)) Look.show(r.p, Look.at(Look.PIT, BlockPos.of(c.getLong("p"))).v(Mth.clamp((23200 - r.l().getDayTime() % 24000) / 9000.0, .1, 1), 0)); }));
        trail(2).from(Level.OVERWORLD).add(0, new Hulk().within(1200).soft());
        trail(3).from(Level.OVERWORLD).add(0, new Scope()).add(1, new Masters(Masters.MARS));
        trail(4).add(0, new Pulsar()).add(1, new Masters(Masters.JUPITER, Masters.SATURN).deadly());
        trail(5).add(0, new Masters(Masters.URANUS, Masters.NEPTUNE, Masters.PLUTO));
    }

    private static boolean night(ServerLevel l) { long t = l.getDayTime() % 24000; return t > 12800 && t < 23200; }
    /** Світанок гасить уламок: квест починається з нової ночі. */
    private static boolean dawn(Run r) { if (night(r.l())) return false; r.fail("dawn"); return true; }

    // ── I ──────────────────────────────────────────────────────────────────

    /** П'ять зір на небі. Утримай приціл на кожній дві секунди. */
    private static final class Gazing extends Stage {
        @Override protected boolean roams(Run r) { return true; }
        static final int HOLD = 40;
        /** Куди дивитися на зорю i; клієнт малює за тією ж формулою. */
        static Vec3 star(double yaw, int i) { double a = Math.toRadians(yaw + (i - 2) * 19), e = Math.toRadians(34 + new int[]{0, 17, 5, 22, 3}[i]); return new Vec3(-Math.sin(a) * Math.cos(e), Math.sin(e), Math.cos(a) * Math.cos(e)); }
        @Override protected void begin(Run r) { r.s().putDouble("yaw", r.p.getYRot()); }
        private void show(Run r) { CompoundTag s = r.s(); Look.show(r.p, Look.on(Look.STARS, r.p).yaw(s.getDouble("yaw")).n(s.getInt("lit") | s.getInt("cur") << 5).v(s.getInt("held") / (double) HOLD, 0)); }
        @Override protected void second(Run r) { if (night(r.l())) show(r); }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("yaw") || !night(r.l())) return;
            int cur = 7;
            for (int i = 0; i < 5; i++) if ((s.getInt("lit") >> i & 1) == 0 && r.p.getLookAngle().dot(star(s.getDouble("yaw"), i)) > .9965 && r.l().canSeeSky(BlockPos.containing(r.p.getEyePosition()))) cur = i;
            boolean same = cur == s.getInt("cur") && cur != 7;
            int held = same ? s.getInt("held") + 1 : 0;
            s.putInt("held", held);
            if (cur != s.getInt("cur") || held % 5 == 1) { s.putInt("cur", cur); show(r); }
            if (held > 0 && held % 8 == 0) r.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), .6f + held * .02f);
            if (held < HOLD) return;
            s.putInt("lit", s.getInt("lit") | 1 << cur); s.putInt("held", 0); s.putInt("cur", 7);
            Look.show(r.p, Look.on(Look.STARLIT, r.p).n(have(r)));
            show(r);
            if (have(r) == 5) r.next(); else Quests.step(r.p, "zorianyn.star", have(r));
        }
        @Override protected int have(Run r) { return Integer.bitCount(r.s().getInt("lit")); }
        @Override protected int need(Run r) { return 5; }
        @Override protected Component hint(Run r) { return night(r.l()) ? super.hint(r) : r.text("wait"); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Розбитий корабель на Місяці: п'ять частин лежать довкола, носити можна по одній. */
    private static final class Hulk extends Stage {
        static final int R = 38;
        @Override protected void begin(Run r) {
            BlockPos c = Planet.land(r, Planet.MOON, R);
            r.place(c, Rasy.MARK.get().defaultBlockState()); r.place(c.above(), Rasy.MARK.get().defaultBlockState());
            for (int i = 0; i < 5; i++) { double a = i * 1.2566 + r.p.getRandom().nextDouble() * .8, d = 18 + r.p.getRandom().nextDouble() * 13; BlockPos at = c.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d)); r.s().putLong("p" + i, at.asLong()); r.place(at, Rasy.MARK.get().defaultBlockState()); }
            r.s().putInt("held", -1);
            Planet.second(r, Planet.MOON, R);
            show(r);
        }
        private static BlockPos at(Run r, int i) { return BlockPos.of(r.s().getLong("p" + i)); }
        private void show(Run r) {
            List<Look> all = new ArrayList<>(List.of(Look.at(Look.HULK, Planet.hall(r, Planet.MOON)).n(r.s().getInt("done")).v(have(r) / 5.0, 0)));
            for (int i = 0; i < 5; i++) if ((r.s().getInt("got") >> i & 1) == 0) all.add(Look.at(Look.SCRAPS, at(r, i)).n(i));
            all.add(Look.on(Look.HAUL, r.p).n(r.s().getInt("held")));
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) {
            if (!Planet.here(r, Planet.MOON)) { Planet.land(r, Planet.MOON, R); return; }
            Planet.second(r, Planet.MOON, R);
            show(r);
            int t = r.s().getInt("t") + 1;
            r.s().putInt("t", t);
            if (t % 25 == 15 && r.mine(80).size() < 4) for (int i = 0; i < 2; i++) r.foe("minecraft:endermite", 8, 14, 14, 3, null);
        }
        @Override protected void tick(Run r) {
            Planet.fell(r, Planet.MOON);
            int fly = r.s().getInt("fly");
            if (fly > 0) { r.s().putInt("fly", fly - 1); if (fly == 1) r.next(); }                    // корабель злітає, тоді додому
        }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            CompoundTag s = r.s();
            if (s.contains("fly")) return true;
            int h = s.getInt("held");
            for (int i = 0; i < 5; i++) if (b.equals(at(r, i)) && (s.getInt("got") >> i & 1) == 0) {
                if (h >= 0) { r.note("zorianyn.full"); return true; }
                s.putInt("got", s.getInt("got") | 1 << i); s.putInt("held", i);
                r.place(b, Blocks.AIR.defaultBlockState());
                r.sound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, .8f);
                show(r);
                return true;
            }
            BlockPos c = Planet.hall(r, Planet.MOON);
            if (!b.equals(c) && !b.equals(c.above())) return false;
            if (h < 0) { r.note("zorianyn.empty"); return true; }
            s.putInt("held", -1); s.putInt("n", have(r) + 1); s.putInt("done", s.getInt("done") | 1 << h);
            Look.show(r.p, Look.at(Look.FIXED, c).n(h));
            show(r);
            if (have(r) < 5) { Quests.step(r.p, "zorianyn.fixed", have(r)); return true; }
            Look.show(r.p, Look.at(Look.LIFTOFF, c));
            s.putInt("fly", 70);
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 5; }
        @Override protected BlockPos goal(Run r) { CompoundTag s = r.s(); if (s.getInt("held") >= 0) return Planet.hall(r, Planet.MOON); BlockPos best = null; for (int i = 0; i < 5; i++) if ((s.getInt("got") >> i & 1) == 0 && (best == null || best.distSqr(r.p.blockPosition()) > at(r, i).distSqr(r.p.blockPosition()))) best = at(r, i); return best; }
        @Override protected void end(Run r) { r.each(90, r::vanish); }
        @Override protected Component hint(Run r) { return r.text(r.s().getInt("held") >= 0 ? "carry" : "find"); }
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Телескоп показує малюнок; на небі чотири схожих, і три з них хибні: дзеркальний чи інший. */
    private static final class Scope extends Stage {
        /** Малюнків шість, із сьомого — ті самі дзеркально. */
        static final int KINDS = 6;
        static Vec3 spot(double yaw, int i) { double a = Math.toRadians(yaw + (i - 1.5) * 44), e = Math.toRadians(38); return new Vec3(-Math.sin(a) * Math.cos(e), Math.sin(e), Math.cos(a) * Math.cos(e)); }
        @Override protected void begin(Run r) {
            BlockPos at = Site.near(r.l(), r.p.blockPosition(), 3, 7, r.p.getRandom());
            r.s().putLong("at", at.asLong());
            r.place(at, Rasy.MARK.get().defaultBlockState());
            r.s().putDouble("yaw", r.p.getYRot());
            deal(r);
        }
        private void deal(Run r) {
            RandomSource rnd = r.p.getRandom();
            int want = rnd.nextInt(KINDS) + (rnd.nextBoolean() ? 6 : 0);
            List<Integer> four = new ArrayList<>(List.of(want, (want + 6) % 12));
            while (four.size() < 4) { int k = rnd.nextInt(12); if (!four.contains(k)) four.add(k); }
            Collections.shuffle(four, new Random(rnd.nextLong()));
            int n = 0;
            for (int i = 0; i < 4; i++) n |= four.get(i) << 4 * i;
            r.s().putInt("four", n); r.s().putInt("want", want); r.s().putInt("cur", 7); r.s().putInt("held", 0);
            r.s().putBoolean("seen", false);
            show(r);
        }
        private void show(Run r) {
            CompoundTag s = r.s();
            Look.show(r.p, Look.at(Look.SCOPE, goal(r)).n(s.getInt("want") | (s.getBoolean("seen") ? 16 : 0)).v(have(r) / 3.0, 0));
            if (s.getBoolean("seen") && night(r.l())) Look.show(r.p, Look.on(Look.SKIES, r.p).yaw(s.getDouble("yaw")).n(s.getInt("four") | s.getInt("cur") << 16).v(s.getInt("held") / 40.0, 0));
        }
        @Override protected void second(Run r) { show(r); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) { if (!b.equals(goal(r))) return false; if (!night(r.l())) r.note("zorianyn.day"); else { r.s().putBoolean("seen", true); r.sound(SoundEvents.SPYGLASS_USE, .8f); show(r); } return true; }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.getBoolean("seen") || !night(r.l())) return;
            int cur = 7;
            for (int i = 0; i < 4; i++) if (r.p.getLookAngle().dot(spot(s.getDouble("yaw"), i)) > .985) cur = i;
            int held = cur == s.getInt("cur") && cur != 7 ? s.getInt("held") + 1 : 0;
            s.putInt("held", held);
            if (cur != s.getInt("cur") || held % 5 == 1) { s.putInt("cur", cur); show(r); }
            if (held < 40) return;
            if ((s.getInt("four") >> 4 * cur & 15) == s.getInt("want")) {
                s.putInt("n", have(r) + 1);
                Look.show(r.p, Look.on(Look.STARLIT, r.p).n(have(r)));
                if (have(r) >= 3) { r.next(); return; }
                Quests.step(r.p, "zorianyn.sky", have(r));
            } else {
                Look.show(r.p, Look.on(Look.TREMBLE, r.p).n(cur));
                r.note("zorianyn.false");
                for (int i = 0; i < 3; i++) r.foe("minecraft:stray", 8, 14, 0, 0, null);
            }
            deal(r);
        }
        @Override protected void end(Run r) { r.each(60, r::vanish); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("at")); }
        @Override protected Component hint(Run r) { return r.text(!night(r.l()) ? "wait" : r.s().getBoolean("seen") ? "sky" : "look"); }
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    /** Пульсар блимає коротко й довго; повтори послання двома важелями. Три послання, кожне довше. */
    private static final class Pulsar extends Stage {
        static final int R = 22;
        @Override protected void begin(Run r) {
            BlockPos c = Planet.land(r, Planet.JUPITER, R);
            for (int i = 0; i < 2; i++) r.place(key(r, i), Rasy.MARK.get().defaultBlockState());
            Planet.second(r, Planet.JUPITER, R);
            fresh(r);
        }
        static BlockPos key(Run r, int i) { return Planet.hall(r, Planet.JUPITER).offset(2 - 4 * i, 0, 2); }
        private int length(Run r) { return 3 + have(r); }
        private void fresh(Run r) { r.s().putInt("seq", 1 + r.p.getRandom().nextInt((1 << length(r)) - 2)); again(r); }      // самі короткі чи самі довгі не випадають
        private void again(Run r) { r.s().putInt("i", 0); r.s().putInt("t", -30); show(r); }
        private void show(Run r) {
            CompoundTag s = r.s();
            Look.show(r.p, Look.at(Look.PULSAR, Planet.hall(r, Planet.JUPITER).offset(0, 0, 6)).n(s.getInt("seq") | length(r) << 5 | have(r) << 8 | s.getInt("i") << 10).age(Math.max(0, s.getInt("t"))).v(s.getInt("t") < 0 ? 0 : 1, 0),
                    Look.at(Look.KEYS, key(r, 0)).n(0), Look.at(Look.KEYS, key(r, 1)).n(1));
        }
        /** Скільки тактів триває одне коло послання разом із паузою. */
        static int span(int seq, int length) { int n = 70; for (int i = 0; i < length; i++) n += (seq >> i & 1) != 0 ? 36 : 20; return n; }
        @Override protected void second(Run r) { if (!Planet.here(r, Planet.JUPITER)) { Planet.land(r, Planet.JUPITER, R); return; } Planet.second(r, Planet.JUPITER, R); show(r); }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("seq")) return;
            Planet.fell(r, Planet.JUPITER);
            int t = s.getInt("t") + 1, all = span(s.getInt("seq"), length(r));
            s.putInt("t", t >= all ? 0 : t);
            if (t < 0) return;
            for (int i = 0, at = 0; i < length(r); i++) { boolean big = (s.getInt("seq") >> i & 1) != 0; if (t == at) r.sound(SoundEvents.NOTE_BLOCK_BIT.value(), big ? .6f : 1.3f); at += big ? 36 : 20; }
        }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            int k = b.equals(key(r, 0)) ? 0 : b.equals(key(r, 1)) ? 1 : -1;
            if (k < 0) return false;
            CompoundTag s = r.s();
            if (Run.since(r.p, s, "click") < 5) return true;
            s.putInt("click", r.p.tickCount);
            int i = s.getInt("i");
            Look.show(r.p, Look.at(Look.STOKED, b).n(2 + k));
            if ((s.getInt("seq") >> i & 1) != k) {
                r.note("zorianyn.noise");
                Look.show(r.p, Look.at(Look.TREMBLE, b).n(9));
                r.p.hurt(r.p.damageSources().magic(), 3);
                if (r.s().contains("seq")) fresh(r);
                return true;
            }
            s.putInt("i", i + 1);
            if (i + 1 < length(r)) { show(r); return true; }
            s.putInt("n", have(r) + 1);
            r.sound(SoundEvents.BEACON_ACTIVATE, 1.5f);
            if (have(r) >= 3) { r.next(); return true; }
            Quests.step(r.p, "zorianyn.signal", have(r));
            fresh(r);
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    public void live(ServerPlayer p, int tier) {
        boolean open = p.level().canSeeSky(BlockPos.containing(p.getEyePosition())) && (!p.level().isDay() || Planet.space(p));
        if (Quests.level(p, EYES) > 0 && open) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        if (Quests.level(p, LUNGS) > 0) p.setAirSupply(p.getMaxAirSupply());
    }
    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        String t = e.getSource().typeHolder().unwrapKey().map(k -> k.location().getPath()).orElse("");
        boolean vacuum = t.matches(".*(oxygen|vacuum|suffocat|decompress).*");
        if (vacuum && Quests.level(p, LUNGS) > 0) e.setCanceled(true);
        else if (vacuum && Quests.level(p, SUIT) > 0) e.setAmount(e.getAmount() / 2);
    }
}
