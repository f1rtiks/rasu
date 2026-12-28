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

/** Магмар: серце надр. */
public final class Magmar extends Folk {
    public static final Magmar KIN = new Magmar();
    public final Skill WARM = skill("WARM", 1, 3), SWIM = skill("SWIM", 2, 1), BOMB = spell("BOMB", 3, "magma_bomb"), FISTS = skill("FISTS", 3, 3), BATH = skill("BATH", 4, 3), CRUST = skill("CRUST", 4, 3),
            VOLCANO = action("VOLCANO", 5, 3), STORM = spell("STORM", 5, "blaze_storm");

    private Magmar() {
        super(19, "magmar");
        flaw("wet", "generic.attack_damage", PART, Entity::isInWaterRainOrBubble, -.3, -.3, -.3, -.3, 0);
        flaw("slow", "generic.movement_speed", PART, Entity::isInWaterRainOrBubble, 0, 0, 0, 0, -.3);
        flaw("cold", "generic.max_health", ADD, Magmar::cold, -4);
        gift(CRUST, "generic.armor", ADD, 4, 5, 6);
        gift(VOLCANO, "generic.scale", ADD, p -> on(p, KIN.VOLCANO), .4, .4, .4);
        gift(VOLCANO, "generic.attack_damage", ADD, p -> on(p, KIN.VOLCANO), 3, 4, 5);

        trail(1).from(Level.OVERWORLD).add(0, new Heat());
        trail(2).add(0, new River().soft());
        trail(3).add(0, new Furnace().soft()).add(1, new Masters(Masters.SALAMANDER));
        trail(4).add(0, new Masters(Masters.FORGE, Masters.ASH).boost(r -> r.m.getInt("won") > 0 ? 1.25 : .9).deadly()).add(1, new Seal());
        trail(5).add(0, new Masters(Masters.GIANT).within(10800).deadly()).add(1, new Masters(Masters.TEARS).within(10800).deadly()).add(2, new Slay(Foe.of("Тироса", "Візера", "irons_spellbooks:fire_boss", "minecraft:wither")) {
            @Override protected void begin(Run r) { if (r.l().dimension() == Trials.VOID) Planet.home(r); super.begin(r); }
        }.within(10800).deadly());
    }

    private static boolean cold(ServerPlayer p) { return p.level().getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition()) || p.level().getBiome(p.blockPosition()).is(BiomeTags.SPAWNS_SNOW_FOXES); }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Три блоки магми в стінах печери. Серце стукає частіше, що ближче; вода збиває слід на хвилину. */
    private static final class Heat extends Stage {
        @Override protected boolean roams(Run r) { return true; }
        static final double FAR = 44;
        @Override protected void begin(Run r) { seek(r); }
        /** Ховає по одному: камінь, який хоч одним боком виходить у печеру. */
        private void seek(Run r) {
            CompoundTag s = r.s();
            RandomSource rnd = r.p.getRandom();
            ServerLevel l = r.l();
            for (int t = 0; t < 900 && !s.contains("at"); t++) {
                double a = rnd.nextDouble() * 6.283, d = 14 + rnd.nextDouble() * 26;
                BlockPos at = r.p.blockPosition().offset((int) (Math.cos(a) * d), rnd.nextInt(33) - 20, (int) (Math.sin(a) * d));
                if (at.getY() < l.getMinBuildHeight() + 6 || !l.isLoaded(at) || at.getY() > Site.top(l, at.getX(), at.getZ()).getY() - 5) continue;
                BlockState b = l.getBlockState(at);
                if (!b.is(BlockTags.BASE_STONE_OVERWORLD)) continue;
                for (Direction o : Direction.Plane.HORIZONTAL) if (l.getBlockState(at.relative(o)).isAir() && Site.floor(l, at.relative(o).getX(), at.getY(), at.relative(o).getZ(), 3) != null) { s.putLong("at", at.asLong()); r.place(at, Blocks.MAGMA_BLOCK.defaultBlockState()); break; }
            }
        }
        @Override protected BlockPos goal(Run r) { return null; }
        private double near(Run r) { return r.s().contains("at") ? 1 - Mth.clamp((Math.sqrt(BlockPos.of(r.s().getLong("at")).getCenter().distanceToSqr(r.p.getEyePosition())) - 2) / FAR, 0, 1) : 0; }
        @Override protected void second(Run r) {
            CompoundTag s = r.s();
            if (r.p.isInWaterRainOrBubble()) { if (s.getInt("cold") == 0) { r.note("magmar.chill"); r.sound(SoundEvents.FIRE_EXTINGUISH, .7f); } s.putInt("cold", 60); } else s.putInt("cold", Math.max(0, s.getInt("cold") - 1));
            if (!s.contains("at") && r.p.tickCount / 20 % 3 == 0) seek(r);
            if (s.contains("at") && near(r) == 0 && BlockPos.of(s.getLong("at")).distSqr(r.p.blockPosition()) > 90 * 90) { BlockPos old = BlockPos.of(s.getLong("at")); if (r.l().isLoaded(old)) r.place(old, Blocks.STONE.defaultBlockState()); s.remove("at"); }
            Look.show(r.p, Look.on(Look.WARMTH, r.p).v(s.getInt("cold") > 0 ? 0 : near(r), s.getInt("cold") > 0 ? 1 : 0));
        }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("at") || s.getInt("cold") > 0) return;
            double n = near(r);
            int t = s.getInt("beat") - 1;
            if (t <= 0) { t = (int) (46 - 38 * n); if (n > 0) { r.sound(SoundEvents.WARDEN_HEARTBEAT, .8f + (float) n * .7f); } }
            s.putInt("beat", t);
        }
        private boolean take(Run r, BlockPos b) {
            if (!r.s().contains("at") || r.s().getLong("at") != b.asLong()) return false;
            r.place(b, Blocks.COBBLESTONE.defaultBlockState());
            r.s().remove("at");
            r.s().putInt("n", have(r) + 1);
            Look.show(r.p, Look.at(Look.FOUND, b).n(have(r)));
            if (have(r) >= 3) { r.next(); return true; }
            Quests.step(r.p, "magmar.found", have(r));
            seek(r);
            return true;
        }
        @Override protected boolean broke(Run r, BlockPos at) { take(r, at); return false; }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) { return take(r, b); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected Component hint(Run r) { return r.text(!r.s().contains("at") ? "cave" : r.s().getInt("cold") > 0 ? "chill" : "h0"); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Триста блоків лави. Камені тонуть за дві секунди під ногами й виринають за вісім; що сто блоків — берег. */
    private static final class River extends Stage {
        static final int LONG = 300, HALF = 5, HOLD = 42, BACK = 160;
        static BlockPos hall(Run r) { return new BlockPos(Math.floorMod(r.p.getUUID().hashCode(), 900) * 3000 + 600, 100, 30000); }
        private static boolean bank(int z) { return z < 5 || z % 100 < 5 || z > LONG; }
        /** Камінь номер i: зсув убік. Кожні чотири блоки по одному, сусідні близько. */
        private static int side(int i) { return (int) Math.round(Math.sin(i * .9) * 2.4 + Math.sin(i * 2.3) * 1.2); }
        private static BlockPos stone(Run r, int i) { return hall(r).offset(side(i), -1, i * 4 + 7); }
        private static int stones() { return (LONG - 4) / 4; }
        @Override protected void begin(Run r) {
            BlockPos c = hall(r);
            ServerLevel l = r.p.server.getLevel(Trials.VOID);
            l.getChunk(c);
            for (int z = -3; z <= LONG + 8; z++) for (int x = -HALF - 1; x <= HALF + 1; x++) {
                boolean wall = Math.abs(x) > HALF || z == -3 || z == LONG + 8;
                l.setBlock(c.offset(x, -2, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
                l.setBlock(c.offset(x, -1, z), (wall || bank(z) ? Blocks.BASALT : Blocks.LAVA).defaultBlockState(), 2);
                if (wall) for (int y = 0; y < 2 + Math.floorMod(x * 7 + z * 5, 3); y++) l.setBlock(c.offset(x, y, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
            }
            for (int i = 0; i < stones(); i++) if (!bank(i * 4 + 7) && !bank(i * 4 + 8)) set(l, stone(r, i), true);
            r.leave(l, c.offset(0, 0, 1).getBottomCenter());
            r.s().put("sunk", new CompoundTag());
        }
        private static void set(ServerLevel l, BlockPos at, boolean up) { for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) l.setBlock(at.offset(x, 0, z), (up ? Blocks.SMOOTH_BASALT : Blocks.LAVA).defaultBlockState(), 2); }
        private static int gone(Run r) { return r.p.getBlockZ() - hall(r).getZ(); }
        @Override protected void second(Run r) {
            if (!r.s().contains("sunk") || r.l().dimension() != Trials.VOID) return;
            if (r.p.tickCount / 20 % 11 == 0 && r.mine(60).size() < 3 && !bank(gone(r))) { Mob m = r.spawn("minecraft:blaze", hall(r).offset(r.p.getRandom().nextBoolean() ? 4 : -4, 3, gone(r) + 16), 16, 0, null); if (m != null) m.setTarget(r.p); }
            r.each(120, m -> { if (m.getZ() < r.p.getZ() - 20) m.discard(); });
            show(r);
        }
        private void show(Run r) {
            List<Look> all = new ArrayList<>();
            CompoundTag sunk = r.s().getCompound("sunk");
            for (String k : sunk.getAllKeys()) if (sunk.getInt(k) < HOLD) all.add(Look.at(Look.SLAG, Vec3.atLowerCornerOf(stone(r, Integer.parseInt(k))).add(1, 1, 1)).v(1 - sunk.getInt(k) / (double) HOLD, 0));
            Look.show(r.p, all);
        }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("sunk") || r.l().dimension() != Trials.VOID) return;
            int z = gone(r), far = have(r);
            if (r.p.onGround() && bank(z) && z >= 100 && z / 100 * 100 > s.getInt("bank") && z <= LONG) { s.putInt("bank", z / 100 * 100); r.sound(SoundEvents.BASALT_BREAK, .6f); Quests.step(r.p, "magmar.bank", z / 100 * 100); }
            if (r.p.onGround() && z > far) s.putInt("far", Math.min(LONG, z));
            if (r.p.onGround() && z >= LONG) { r.next(); return; }
            if (r.p.isInLava() || r.p.getY() < hall(r).getY() - 1.5) {
                BlockPos to = hall(r).offset(0, 0, s.getInt("bank") + 1);
                r.p.teleportTo(to.getX() + .5, to.getY(), to.getZ() + .5); r.p.setDeltaMovement(Vec3.ZERO); r.p.clearFire(); r.p.resetFallDistance();
                Look.show(r.p, Look.at(Look.SUNK, to).n(1));
                r.note("magmar.bank_back");
                return;
            }
            CompoundTag sunk = s.getCompound("sunk");
            boolean fresh = false;
            if (r.p.onGround() && z >= 7) {
                int i = (z - 7) / 4;
                BlockPos at = stone(r, i);
                if (i < stones() && !bank(i * 4 + 7) && !bank(i * 4 + 8) && !sunk.contains("" + i) && r.p.getX() > at.getX() - .4 && r.p.getX() < at.getX() + 2.4 && (z - 7) % 4 < 2) { sunk.putInt("" + i, 0); fresh = true; r.sound(SoundEvents.MAGMA_CUBE_SQUISH, .6f); }
            }
            for (String k : List.copyOf(sunk.getAllKeys())) {
                int t = sunk.getInt(k) + 1, i = Integer.parseInt(k);
                sunk.putInt(k, t);
                if (t == HOLD) { set(r.l(), stone(r, i), false); Look.show(r.p, Look.at(Look.SUNK, Vec3.atLowerCornerOf(stone(r, i)).add(1, 1, 1))); }
                if (t >= BACK) { set(r.l(), stone(r, i), true); sunk.remove(k); }
            }
            if (fresh) show(r);
        }
        @Override protected int have(Run r) { return r.s().getInt("far"); }
        @Override protected int need(Run r) { return LONG; }
        @Override protected void end(Run r) { r.each(150, r::vanish); }
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Чотири хвилини тримати жар печі в межах: міх додає, вода збиває, а межі щохвилини інші. */
    private static final class Furnace extends Stage {
        static final int LAST = 240, SPARE = 14;
        static final int[][] BAND = {{35, 70}, {50, 80}, {25, 55}, {60, 85}};
        @Override protected void begin(Run r) {
            BlockPos c = Planet.land(r, Planet.FORGE, Masters.RADIUS);
            Planet.second(r, Planet.FORGE, Masters.RADIUS);
            for (int y = 0; y < 3; y++) r.place(c.above(y), Rasy.MARK.get().defaultBlockState());
            for (int i = 0; i < 2; i++) r.place(pump(c, i), Rasy.MARK.get().defaultBlockState());
            r.s().putDouble("heat", 50); r.s().putInt("clock", LAST); r.s().putInt("spare", SPARE);
            show(r);
        }
        static BlockPos pump(BlockPos c, int i) { return c.offset(3 - 6 * i, 0, -1); }
        private static int[] band(Run r) { return BAND[Math.min(3, (LAST - r.s().getInt("clock")) / 60)]; }
        private static boolean good(Run r) { double h = r.s().getDouble("heat"); return h >= band(r)[0] && h <= band(r)[1]; }
        private void show(Run r) {
            BlockPos c = Planet.hall(r, Planet.FORGE);
            Look.show(r.p, Look.at(Look.SMELTER, c).v(r.s().getDouble("heat") / 100, have(r) / (double) LAST).n(band(r)[0] | band(r)[1] << 8 | (good(r) ? 1 << 16 : 0)), Look.at(Look.PUMP, pump(c, 0)).n(0), Look.at(Look.PUMP, pump(c, 1)).n(1));
        }
        @Override protected void second(Run r) {
            CompoundTag s = r.s();
            if (!Planet.here(r, Planet.FORGE)) { Planet.land(r, Planet.FORGE, Masters.RADIUS); return; }
            Planet.second(r, Planet.FORGE, Masters.RADIUS);
            int past = have(r);
            if (past % 8 == 0) s.putDouble("drift", (r.p.getRandom().nextDouble() - .55) * (4 + past / 60.0));
            s.putDouble("heat", Mth.clamp(s.getDouble("heat") + s.getDouble("drift"), 0, 100));
            if (good(r)) { s.putInt("clock", s.getInt("clock") - 1); if (s.getInt("clock") <= 0) { r.next(); return; } if (have(r) % 60 == 0) r.note("magmar.band"); }
            else { int left = s.getInt("spare") - 1; s.putInt("spare", left); r.sound(SoundEvents.NOTE_BLOCK_BASS.value(), .6f); if (left <= 0) { r.broken(s.getDouble("heat") > 50 ? "overheated" : "cooled"); return; } }
            if (past % 22 == 12 && r.mine(60).size() < 5) for (int i = 0; i < 1 + past / 80; i++) r.foe("minecraft:magma_cube", 6, 11, 0, 0, null);
            show(r);
        }
        @Override protected void tick(Run r) { Planet.fell(r, Planet.FORGE); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            BlockPos c = Planet.hall(r, Planet.FORGE);
            int k = b.equals(pump(c, 0)) ? 0 : b.equals(pump(c, 1)) ? 1 : -1;
            if (k < 0) return false;
            if (Run.since(r.p, r.s(), "click") < 7) return true;
            r.s().putInt("click", r.p.tickCount);
            r.s().putDouble("heat", Mth.clamp(r.s().getDouble("heat") + (k == 0 ? 7 : -8), 0, 100));
            Look.show(r.p, Look.at(Look.STOKED, b).n(k));
            show(r);
            return true;
        }
        @Override protected int have(Run r) { return LAST - r.s().getInt("clock"); }
        @Override protected int need(Run r) { return LAST; }
        @Override protected void end(Run r) { r.each(80, r::vanish); }
        @Override protected Component hint(Run r) { double h = r.s().getDouble("heat"); return good(r) ? r.text("h0", (int) h, band(r)[0], band(r)[1]) : r.text(h < band(r)[0] ? "low" : "high", (int) h, band(r)[0], band(r)[1], r.s().getInt("spare")); }
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    /** Третя печать: шість рун довкола, три загадки. Руну треба торкнути ту, про яку загадка. */
    private static final class Seal extends Stage {
        static final int N = 6;
        @Override protected void begin(Run r) {
            BlockPos c = Planet.land(r, Planet.MYCELIUM, Masters.RADIUS);
            Planet.second(r, Planet.MYCELIUM, Masters.RADIUS);
            for (int i = 0; i < N; i++) r.place(rune(c, i), Rasy.MARK.get().defaultBlockState());
            fresh(r);
        }
        static BlockPos rune(BlockPos c, int i) { double a = i * 1.0472 + .5236; return c.offset((int) Math.round(Math.sin(a) * 6), 0, (int) Math.round(Math.cos(a) * 6)); }
        private void fresh(Run r) {
            List<Integer> all = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
            Collections.shuffle(all, new Random(r.p.getRandom().nextLong()));
            int n = 0;
            for (int i = 0; i < N; i++) n |= all.get(i) << 3 * i;
            r.s().putInt("where", n);
            Collections.shuffle(all, new Random(r.p.getRandom().nextLong()));
            r.s().putInt("ask", all.get(0) | all.get(1) << 3 | all.get(2) << 6);
            r.s().putInt("n", 0);
            show(r);
        }
        private static int ask(Run r) { return r.s().getInt("ask") >> 3 * Math.min(2, r.s().getInt("n")) & 7; }
        private void show(Run r) {
            BlockPos c = Planet.hall(r, Planet.MYCELIUM);
            List<Look> all = new ArrayList<>(List.of(Look.at(Look.SEALS, c.offset(0, 0, 0)).n(have(r))));
            for (int i = 0; i < N; i++) all.add(Look.at(Look.RUNE, rune(c, i)).n(r.s().getInt("where") >> 3 * i & 7));
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) { if (!Planet.here(r, Planet.MYCELIUM)) { Planet.land(r, Planet.MYCELIUM, Masters.RADIUS); return; } Planet.second(r, Planet.MYCELIUM, Masters.RADIUS); show(r); }
        @Override protected void tick(Run r) { Planet.fell(r, Planet.MYCELIUM); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            BlockPos c = Planet.hall(r, Planet.MYCELIUM);
            for (int i = 0; i < N; i++) if (b.equals(rune(c, i))) {
                if (Run.since(r.p, r.s(), "click") < 12) return true;
                r.s().putInt("click", r.p.tickCount);
                if ((r.s().getInt("where") >> 3 * i & 7) != ask(r)) {
                    r.note("magmar.rune");
                    Look.show(r.p, Look.on(Look.TREMBLE, r.p).n(9));
                    r.p.igniteForSeconds(3); r.p.hurt(r.p.damageSources().magic(), 4);
                    for (int k = 0; k < 2; k++) r.foe("minecraft:magma_cube", 5, 9, 0, 0, null);
                    if (r.s().contains("ask")) fresh(r);
                    return true;
                }
                r.s().putInt("n", have(r) + 1);
                Look.show(r.p, Look.at(Look.STOKED, b).n(4));
                r.sound(SoundEvents.HEAVY_CORE_PLACE, .6f + .2f * have(r));
                show(r);
                if (have(r) >= 3) r.next();
                return true;
            }
            return false;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected Component hint(Run r) { return r.text("riddle" + ask(r)); }
        @Override protected void end(Run r) { r.each(80, r::vanish); }
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        if (!e.getSource().is(DamageTypeTags.IS_FIRE)) return;
        if (Quests.level(p, SWIM) > 0 && (p.isInLava() || e.getSource().is(net.minecraft.world.damagesource.DamageTypes.ON_FIRE) || e.getSource().is(net.minecraft.world.damagesource.DamageTypes.LAVA))) { e.setCanceled(true); return; }
        int l = Quests.level(p, WARM);
        if (l > 0) e.setAmount(e.getAmount() * (.6f - .1f * l));
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (p.isInWaterRainOrBubble() && tier < 5 && !p.isCreative() && p.tickCount / 20 % 2 == 0) p.hurt(p.damageSources().drown(), 1);
        int b = Quests.level(p, BATH);
        if (p.isInLava()) { if (Quests.level(p, SWIM) > 0) p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false)); if (b > 0) p.heal(b); }
        if (!on(p, VOLCANO)) return;
        int l = Quests.level(p, VOLCANO);
        p.serverLevel().sendParticles(ParticleTypes.LAVA, p.getX(), p.getY(.8), p.getZ(), 8, .5, .6, .5, 0);
        for (LivingEntity o : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(3.5), o -> o != p && (o instanceof Enemy || o instanceof Mob m && m.getTarget() == p))) { o.igniteForSeconds(4); o.hurt(p.damageSources().source(net.minecraft.world.damagesource.DamageTypes.IN_FIRE, p), 2 + l); }
    }

    @Override public void struck(ServerPlayer p, int tier, LivingEntity to, LivingDamageEvent.Post e) { int l = Quests.level(p, FISTS); if (l > 0 && e.getSource().getDirectEntity() == p) to.igniteForSeconds(2 + 2 * l); }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        run(p, VOLCANO, 30 + 10 * level);
        p.clearFire();
        Look.show(p, Look.at(Look.FOUND, p.position().add(0, .5, 0)).n(9));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1, .6f);
        return 240 - 20 * level;
    }
}
