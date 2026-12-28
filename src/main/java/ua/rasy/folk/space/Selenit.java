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

/** Селеніт: дитя Місяця. */
public final class Selenit extends Folk {
    public static final Selenit KIN = new Selenit();
    public final Skill STEP = skill("STEP", 1, 1), LIGHT = skill("LIGHT", 2, 3), DUST = skill("DUST", 2, 3), SHIELD = skill("SHIELD", 3, 3), GLOW = skill("GLOW", 4, 3), TIDES = skill("TIDES", 4, 1), FORM = action("FORM", 5, 3);

    private Selenit() {
        super(17, "selenit");
        flaw("day", "generic.max_health", ADD, p -> Planet.earth(p) && p.level().isDay(), -4);
        gift(LIGHT, "generic.jump_strength", PART, .25, .35, .45);
        gift(FORM, "generic.attack_knockback", ADD, p -> on(p, KIN.FORM), 1.5, 2, 2.5);

        trail(1).from(Level.OVERWORLD).add(0, new Ledges().soft());
        trail(2).add(0, new Shadows()).add(0, new Quiz("q", 3, 3).wrong(r -> { r.m.putInt("angry", r.m.getInt("angry") + 1); r.note("selenit.angry"); Look.show(r.p, Look.on(Look.TREMBLE, r.p).n(9)); }))
                .add(1, new Masters(Masters.SPHINX).boost(r -> 1 + .2 * r.m.getInt("angry")));
        trail(3).add(0, new Mirrors()).add(1, new Masters(Masters.COLOSSUS).boost(r -> .8));
        trail(4).add(0, new Masters(Masters.MARS, Masters.MERCURY).within(9600));
        trail(5).add(0, new Masters(Masters.COLOSSUS).cursed().deadly()).add(1, new Masters(Masters.PLUTO).deadly()).add(2, new Masters(Masters.SHADOW).boost(r -> r.p.getMaxHealth() / 24.0 + .4).deadly());
    }

    private static boolean night(ServerLevel l) { long t = l.getDayTime() % 24000; return t > 12800 && t < 23200; }
    private static boolean torch(ServerPlayer p) { for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem())) if (s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 0) return true; return false; }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Промінь підіймає вгору, а вниз ведуть десять уступів. З двох наступних один несправжній: над ним немає пилу. */
    private static final class Ledges extends Stage {
        static final int N = 10;
        @Override protected void begin(Run r) {
            if (!night(r.l())) { r.s().putBoolean("wait", true); return; }
            rise(r);
        }
        private void rise(Run r) {
            r.s().remove("wait");
            BlockPos top = Site.top(r.l(), r.p.getBlockX(), r.p.getBlockZ()).above(92);
            Look.show(r.p, Look.at(Look.MOONBEAM, r.p.blockPosition()));
            pad(r, top, true);
            r.s().putLong("on", top.asLong());
            r.p.teleportTo(top.getX() + .5, top.getY(), top.getZ() + .5);
            r.p.resetFallDistance();
            next(r);
        }
        /** at — місце ніг над уступом. */
        private static void pad(Run r, BlockPos at, boolean up) { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) r.place(at.offset(x, -1, z), (up ? Blocks.BARRIER : Blocks.AIR).defaultBlockState()); }
        private static BlockPos at(Run r, String k) { return BlockPos.of(r.s().getLong(k)); }
        private void next(Run r) {
            RandomSource rnd = r.p.getRandom();
            BlockPos on = at(r, "on");
            for (int t = 0; t < 40; t++) {
                double a = rnd.nextDouble() * 6.283, b = a + 1.3 + rnd.nextDouble() * 3.4;
                BlockPos yes = side(on, a, rnd), no = side(on, b, rnd);
                if (t < 39 && (!clear(r, yes) || !clear(r, no))) continue;
                r.s().putLong("yes", yes.asLong()); r.s().putLong("no", no.asLong());
                pad(r, yes, true); pad(r, no, true);
                break;
            }
            show(r);
        }
        private static BlockPos side(BlockPos on, double a, RandomSource rnd) { double d = 5 + rnd.nextDouble() * 1.5; return on.offset((int) Math.round(Math.cos(a) * d), -6 - rnd.nextInt(3), (int) Math.round(Math.sin(a) * d)); }
        private static boolean clear(Run r, BlockPos at) { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y < 2; y++) if (!r.l().getBlockState(at.offset(x, y, z)).isAir()) return false; return true; }
        private void show(Run r) {
            if (r.s().getBoolean("wait")) return;
            boolean dark = !torch(r.p);
            Look.show(r.p, Look.at(Look.LEDGE, at(r, "on")).n(3), Look.at(Look.LEDGE, at(r, "yes")).n(dark ? 0 : 2), Look.at(Look.LEDGE, at(r, "no")).n(dark ? 1 : 2));
        }
        @Override protected void second(Run r) {
            if (r.s().getBoolean("wait")) { if (night(r.l())) rise(r); return; }
            if (!night(r.l())) { r.fail("dawn"); return; }
            show(r);
        }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("yes")) return;
            BlockPos yes = at(r, "yes"), no = at(r, "no"), on = at(r, "on");
            Vec3 p = r.p.position();
            if (r.p.onGround() && p.distanceTo(yes.getBottomCenter()) < 2.6) {
                pad(r, on, false); pad(r, no, false);
                s.putLong("on", yes.asLong()); s.remove("yes"); s.putInt("n", have(r) + 1);
                r.sound(SoundEvents.AMETHYST_BLOCK_CHIME, .7f + have(r) * .1f);
                if (have(r) >= N) { r.effect(MobEffects.SLOW_FALLING, 30, 0); r.next(); return; }
                Quests.step(r.p, "selenit.ledge", have(r));
                next(r);
            } else if (r.p.onGround() && s.getLong("gone") != no.asLong() && p.distanceTo(no.getBottomCenter()) < 2.6) {
                s.putLong("gone", no.asLong());
                pad(r, no, false);
                Look.show(r.p, Look.at(Look.VANISH, no));
                r.note("selenit.fake");
            } else if (p.y < Math.min(yes.getY(), no.getY()) - 3) {
                int falls = s.getInt("falls") + 1;
                s.putInt("falls", falls);
                if (falls > 4) { r.broken("falls"); return; }
                Look.show(r.p, Look.at(Look.MOONBEAM, on));
                r.p.teleportTo(on.getX() + .5, on.getY(), on.getZ() + .5);
                r.p.setDeltaMovement(Vec3.ZERO); r.p.resetFallDistance();
                r.note("selenit.lifted", 5 - falls);
                if (s.getLong("gone") == no.asLong()) { pad(r, yes, false); next(r); }
            }
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return N; }
        @Override protected Component hint(Run r) { return r.text(r.s().getBoolean("wait") ? "wait" : torch(r.p) ? "torch" : "h0"); }
        @Override protected void end(Run r) { if (!r.p.onGround()) r.effect(MobEffects.SLOW_FALLING, 30, 0); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Вісім каменів на Місяці. Сім кидають тінь від Землі, а восьмий навпаки. */
    private static final class Shadows extends Stage {
        static final int R = 34, N = 8;
        @Override protected void begin(Run r) {
            BlockPos c = Planet.land(r, Planet.MOON, R);
            Planet.second(r, Planet.MOON, R);
            for (int i = 0; i < N; i++) for (int y = 0; y < 4; y++) r.place(stone(c, i).above(y), Blocks.CALCITE.defaultBlockState());
            r.s().putInt("odd", r.p.getRandom().nextInt(N));
            show(r);
        }
        static BlockPos stone(BlockPos c, int i) { double a = i * 6.2832 / N + .3, d = 17 + i * 5 % 7; return c.offset((int) Math.round(Math.cos(a) * d), 0, (int) Math.round(Math.sin(a) * d)); }
        private void show(Run r) { BlockPos c = Planet.hall(r, Planet.MOON); List<Look> all = new ArrayList<>(); for (int i = 0; i < N; i++) all.add(Look.at(Look.STONE, stone(c, i)).yaw(i == r.s().getInt("odd") ? 215 : 35).n(i)); Look.show(r.p, all); }
        @Override protected void second(Run r) { if (!Planet.here(r, Planet.MOON)) { Planet.land(r, Planet.MOON, R); return; } Planet.second(r, Planet.MOON, R); show(r); }
        @Override protected void tick(Run r) { Planet.fell(r, Planet.MOON); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            BlockPos c = Planet.hall(r, Planet.MOON);
            for (int i = 0; i < N; i++) if (b.getX() == stone(c, i).getX() && b.getZ() == stone(c, i).getZ()) {
                if (i == r.s().getInt("odd")) { r.sound(SoundEvents.STONE_BREAK, .5f); r.sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, .6f); r.next(); return true; }
                if (Run.since(r.p, r.s(), "click") < 20) return true;
                r.s().putInt("click", r.p.tickCount);
                r.note("selenit.stone");
                Look.show(r.p, Look.on(Look.TREMBLE, r.p).n(9));
                for (int k = 0; k < 2; k++) r.foe("minecraft:silverfish", 4, 7, 16, 3, null);
                return true;
            }
            return false;
        }
        @Override protected void end(Run r) { r.each(80, r::vanish); }
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Промінь іде сіткою 7×7. Дзеркало повертається торканням; промінь має пройти крізь п'ять кристалів. */
    private static final class Mirrors extends Stage {
        static final int W = 7, GAP = 3, R = 22;
        @Override protected void begin(Run r) {
            BlockPos c = Planet.land(r, Planet.MOON, R);
            Planet.second(r, Planet.MOON, R);
            deal(r.p.getRandom(), r.s());
            for (int i = 0; i < W * W; i++) if (r.s().getIntArray("g")[i] != 0) r.place(cell(c, i), Rasy.MARK.get().defaultBlockState());
            shine(r);
        }
        static BlockPos cell(BlockPos c, int i) { return c.offset((i % W - W / 2) * GAP, 0, (i / W - W / 2) * GAP); }

        /** Прокладає шлях із шести поворотів, ставить кристали на прямих, а тоді збиває дзеркала. 1 — «/», 2 — «\», 3 — кристал. */
        static void deal(RandomSource rnd, CompoundTag s) {
            for (int t = 0; t < 4000; t++) {
                int[] g = new int[W * W];
                boolean[] used = new boolean[W * W];
                int row = rnd.nextInt(W), x = -1, z = row, dx = 1, dz = 0, gems = 0;
                boolean ok = true;
                for (int leg = 0; leg < 7 && ok; leg++) {
                    int len = 2 + rnd.nextInt(3), gem = gems < 5 ? 1 + rnd.nextInt(len - 1) : 0;
                    for (int k = 1; k <= len; k++) {
                        x += dx; z += dz;
                        if (x < 0 || z < 0 || x >= W || z >= W || used[z * W + x]) { ok = false; break; }
                        used[z * W + x] = true;
                        if (k == gem) { g[z * W + x] = 3; gems++; }
                    }
                    if (!ok || leg == 6) break;
                    int m = 1 + rnd.nextInt(2);
                    g[z * W + x] = m;
                    int nx = m == 1 ? -dz : dz, nz = m == 1 ? -dx : dx;
                    dx = nx; dz = nz;
                }
                if (!ok || gems < 5) continue;
                for (int i = 0; i < 3; i++) { int at = rnd.nextInt(W * W); if (!used[at]) g[at] = 1 + rnd.nextInt(2); }                 // зайві дзеркала
                int[] mixed = g.clone();
                int turned = 0;
                for (int i = 0; i < W * W; i++) if ((g[i] == 1 || g[i] == 2) && rnd.nextBoolean()) { mixed[i] = 3 - g[i]; turned++; }
                if (turned < 3 || lit(trace(mixed, row), mixed) >= 3) continue;
                s.putIntArray("g", mixed); s.putInt("row", row);
                return;
            }
            throw new IllegalStateException("дзеркала");
        }
        /** Клітинки променя по порядку, доки він не вийшов за край. */
        static List<Integer> trace(int[] g, int row) {
            List<Integer> path = new ArrayList<>();
            int x = 0, z = row, dx = 1, dz = 0;
            while (x >= 0 && z >= 0 && x < W && z < W && path.size() < 60) {
                int i = z * W + x;
                path.add(i);
                if (g[i] == 1 || g[i] == 2) { int nx = g[i] == 1 ? -dz : dz, nz = g[i] == 1 ? -dx : dx; dx = nx; dz = nz; }
                x += dx; z += dz;
            }
            return path;
        }
        static int lit(List<Integer> path, int[] g) { return (int) path.stream().distinct().filter(i -> g[i] == 3).count(); }

        private void shine(Run r) {
            BlockPos c = Planet.hall(r, Planet.MOON);
            int[] g = r.s().getIntArray("g");
            int row = r.s().getInt("row"), rays = 0;
            List<Integer> path = trace(g, row);
            List<Look> all = new ArrayList<>();
            Vec3 from = cell(c, row * W).getBottomCenter().add(-GAP * 1.6, 0, 0);
            all.add(Look.at(Look.BEAMER, from));
            Vec3 dir = new Vec3(1, 0, 0);
            for (int k = 0; k < path.size(); k++) if (g[path.get(k)] == 1 || g[path.get(k)] == 2 || k == path.size() - 1) {
                Vec3 to = cell(c, path.get(k)).getBottomCenter();
                if (k == path.size() - 1 && g[path.get(k)] != 1 && g[path.get(k)] != 2) to = to.add(to.subtract(from).normalize().scale(GAP * 1.4));
                Vec3 d = to.subtract(from);
                all.add(Look.at(Look.RAY, from).yaw(Math.toDegrees(Math.atan2(-d.x, d.z))).v(d.length() / 100, Math.max(.35, 1 - rays * .09)).n(rays++));
                from = to;
            }
            for (int i = 0; i < W * W; i++) if (g[i] == 1 || g[i] == 2) all.add(Look.at(Look.MIRROR, cell(c, i)).n(g[i])); else if (g[i] == 3) all.add(Look.at(Look.GEM, cell(c, i)).n(i % 5).v(path.contains(i) ? 1 : 0, 0));
            r.s().putInt("n", lit(path, g));
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) {
            if (!Planet.here(r, Planet.MOON)) { Planet.land(r, Planet.MOON, R); return; }
            Planet.second(r, Planet.MOON, R);
            shine(r);
            if (have(r) >= 5) { r.sound(SoundEvents.BEACON_POWER_SELECT, 1); r.next(); }
        }
        @Override protected void tick(Run r) { Planet.fell(r, Planet.MOON); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            BlockPos c = Planet.hall(r, Planet.MOON);
            int[] g = r.s().getIntArray("g").clone();
            for (int i = 0; i < g.length; i++) if (cell(c, i).equals(b)) {
                if (g[i] != 1 && g[i] != 2) return true;
                if (Run.since(r.p, r.s(), "click") < 4) return true;
                r.s().putInt("click", r.p.tickCount);
                g[i] = 3 - g[i];
                int was = have(r);
                r.s().putIntArray("g", g);
                Look.show(r.p, Look.at(Look.TURNED, b).n(g[i]));
                shine(r);
                if (have(r) > was) r.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, .7f + .15f * have(r));
                return true;
            }
            return false;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 5; }
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    public void fell(ServerPlayer p, int tier, LivingFallEvent e) {
        if (e.getDistance() >= 1) dust(p);
        if (Quests.level(p, STEP) > 0) e.setDistance(Math.max(0, e.getDistance() - 8));
    }

    /** Реголіт: приземлення підіймає пил, у якому вороги гублять гравця. */
    private void dust(ServerPlayer p) {
        int l = Quests.level(p, DUST);
        if (l == 0 || cooling(p, DUST) > 0) return;
        List<LivingEntity> all = foes(p, p.position(), 3 + l);
        if (all.isEmpty()) return;
        for (LivingEntity o : all) blind(p, o, 40 + 20 * l);
        Look.show(p, Look.at(Look.DUSTED, p.position()).v(3 + l, 0));
        cool(p, DUST, 11 - l);
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        CompoundTag d = Quests.data(p);
        int shield = Quests.level(p, SHIELD);
        if (shield > 0 && p.getAbsorptionAmount() <= 0) {                             // щит вертається за дві хвилини після того, як його збили
            int wait = d.getInt("shield") - 1;
            d.putInt("shield", wait);
            if (wait <= 0) { var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_ABSORPTION); if (a != null) a.addOrUpdateTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(Rasy.id("moon_shield"), 6 + 2 * shield, ADD)); p.setAbsorptionAmount(6 + 2 * shield); d.putInt("shield", 140 - 20 * shield); p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .6f, 1.4f); }
        }
        int glow = Quests.level(p, GLOW);
        if (glow > 0 && (night(p.serverLevel()) || Planet.space(p)) && p.tickCount / 20 % (5 - glow) == 0) p.heal(1);
        if (Quests.level(p, TIDES) > 0) for (LivingEntity o : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), o -> o != p)) {
            if (o instanceof ServerPlayer) o.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 1, true, false, true));
            if (o instanceof ServerPlayer || o instanceof Enemy) o.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false, true));
        }
        if (on(p, FORM)) p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(.6), p.getZ(), 6, .4, .7, .4, .02);
    }

    @Override protected void lost(ServerPlayer p) { super.lost(p); var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_ABSORPTION); if (a != null) a.removeModifier(Rasy.id("moon_shield")); }

    @Override public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) { if (on(p, FORM)) e.setAmount(e.getAmount() * .6f); }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        run(p, FORM, 50 + 10 * level);
        Look.show(p, Look.at(Look.MOONBEAM, p.position()));
        return p.level().getMoonPhase() == 0 && night(p.serverLevel()) ? -1 : 330 - 30 * level;
    }
}
