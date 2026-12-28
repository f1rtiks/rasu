package ua.rasy.folk.craft;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Домовик: дух оселі. Дім — там, де гравець відроджується. */
public final class Domovyk extends Folk {
    private static final Foe ARCH = Foe.of("Верховного заклинача", "Спустошувача", "irons_spellbooks:archevoker", "minecraft:ravager"), KING = Foe.of("Короля-небіжчика", "Чаклуна", "irons_spellbooks:dead_king", "minecraft:evoker");
    public static final Domovyk KIN = new Domovyk();
    public final Skill PATH = action("PATH", 1, 3), WALLS = skill("WALLS", 2, 3), HOST = skill("HOST", 2, 3), HIDE = spell("HIDE", 3, "invisibility"), PANTRY = action("PANTRY", 3, 3), GUEST = skill("GUEST", 4, 3),
            TELEKINESIS = spell("TELEKINESIS", 5, "telekinesis"), SECOND = skill("SECOND", 5, 1), WARD = skill("WARD", 5, 3);
    /** Страви п'яти гостей: юшка, хліб і тісто, риба, м'ясо, солодке. */
    private static final List<TagKey<Item>> MEALS = java.util.stream.Stream.of("soup", "bakery", "fish_dish", "meat_dish", "sweet").map(n -> TagKey.create(Registries.ITEM, Rasy.id(n))).toList();

    private static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }
    private static boolean meal(ItemStack s) { return MEALS.stream().anyMatch(s::is); }

    private Domovyk() {
        super(9, "domovyk");
        flaw("homesick", "generic.max_health", ADD, p -> !home(p, 500), -6);

        trail(1).from(Level.OVERWORLD).night().add(0, new Need(1, r -> { int n = 0; for (ItemStack s : r.p.getInventory().items) if (meal(s)) n += s.getCount(); return n >= 3; })).add(1, new Knocks());
        trail(2).from(Level.OVERWORLD).add(0, new Things());
        trail(3).from(Level.OVERWORLD).add(0, new Guests());
        trail(4).from(Level.OVERWORLD).night().add(0, new Ember(Look.STOVE, 480, 68, 150, 70, s -> s.is(net.minecraft.tags.ItemTags.LOGS_THAT_BURN) || s.is(net.minecraft.tags.ItemTags.COALS), (r, i) -> {
            Hold.foes(r, 3 + i, i % 2 == 0 ? "minecraft:zombie" : "minecraft:pillager");
            if (i >= 2) Hold.foes(r, 1, "minecraft:creeper");
            if (i >= 4) Hold.foes(r, 1, "minecraft:vindicator");
        }).clear());
        trail(5).from(Level.OVERWORLD).when("domovyk.not_home", p -> home(p, 48)).add(0, raid(ARCH, 250)).add(1, raid(KING, 300)).add(2, raid(Foe.of("", "", "minecraft:warden"), 300));
    }

    // ── дім ────────────────────────────────────────────────────────────────

    /** Де дім: місце відродження або початок світу. */
    static BlockPos hearth(ServerPlayer p) { return p.getRespawnPosition() != null ? p.getRespawnPosition() : p.server.overworld().getSharedSpawnPos(); }
    private static ServerLevel land(ServerPlayer p) { ServerLevel l = p.getRespawnPosition() != null ? p.server.getLevel(p.getRespawnDimension()) : null; return l == null ? p.server.overworld() : l; }
    static boolean home(ServerPlayer p, double range) { return p.serverLevel() == land(p) && Site.pos(p).distanceTo(hearth(p).getCenter()) <= range; }

    // ── квести ─────────────────────────────────────────────────────────────

    /** V. Бос, якого квест сам приводить до хати. Поки він ближче восьми блоків до порога, стіни тріскають. */
    private static Stage raid(Foe foe, double health) {
        return new Duel(foe, health, 0, null) {
            @Override protected void begin(Run r) {
                if (!r.m.contains("hut")) { r.m.putLong("hut", Site.near(r.l(), hearth(r.p), 0, 6, r.p.getRandom()).asLong()); r.m.putInt("walls", 60); }
                super.begin(r);
            }
        }.each((r, m) -> {
            BlockPos h = BlockPos.of(r.m.getLong("hut"));
            int w = r.m.getInt("walls");
            boolean near = m.distanceToSqr(h.getCenter()) < 64;
            if (near) { r.m.putInt("walls", --w); r.l().playSound(null, h, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 1, .7f); }
            Look.show(r.p, Look.at(Look.HUT, h).v(w / 60.0, near ? 1 : 0));
            r.bar(r.text("walls", Math.max(0, w * 100 / 60)).withStyle(near ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.GOLD));
            if (w <= 15) r.fail("walls");
        }).deadly();
    }

    /** I. П'ять стуків у двері. Повільний — друг, йому їжу; швидкий — чужий, не відчиняй. */
    private static final class Knocks extends Stage {
        private static final int WAIT = 16;

        @Override protected void begin(Run r) {
            BlockPos at = Site.near(r.l(), r.p.blockPosition(), 3, 6, r.p.getRandom());
            r.s().putLong("c", at.asLong());
            Vec3 to = r.p.position().subtract(at.getCenter());
            r.s().putInt("way", Direction.getNearest(to.x, 0, to.z).get2DDataValue());
            r.place(at, mark());
            if (Site.free(r.l(), at.above())) r.place(at.above(), mark());
            r.s().putInt("quiet", 5);
            show(r);
        }

        private void show(Run r) { Look.show(r.p, Look.at(Look.DOOR, goal(r)).yaw(Direction.from2DDataValue(r.s().getInt("way")).toYRot()).n(r.s().getInt("who") | have(r) << 4).v(r.s().getInt("open") > 0 ? 1 : 0, 0)); }

        @Override protected void second(Run r) {
            if (r.s().getInt("open") > 0) r.s().putInt("open", r.s().getInt("open") - 1);
            show(r);
            int who = r.s().getInt("who");
            if (who == 0) {
                int q = r.s().getInt("quiet") - 1;
                r.s().putInt("quiet", q);
                if (q > 0) return;
                // двоє однакових поспіль бувають, троє ні
                int same = r.s().getInt("same"), last = r.s().getInt("last"), next = same >= 2 ? 3 - last : 1 + r.p.getRandom().nextInt(2);
                r.s().putInt("same", next == last ? same + 1 : 1); r.s().putInt("last", next);
                r.s().putInt("who", next); r.s().putInt("clock", WAIT);
                show(r);
                return;
            }
            int left = r.s().getInt("clock") - 1;
            r.s().putInt("clock", left);
            r.bar(r.text(who == 1 ? "slow" : "fast").withStyle(who == 1 ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.RED));
            if (left > 0) return;
            if (who == 2) { r.say("gone"); done(r); } else { r.note("domovyk.cold_friend"); rest(r); }
        }

        private void rest(Run r) { r.s().putInt("who", 0); r.s().remove("clock"); r.s().putInt("quiet", 5 + r.p.getRandom().nextInt(5)); show(r); }
        private void done(Run r) { r.s().putInt("n", have(r) + 1); if (have(r) >= 5) r.next(); else rest(r); }

        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (!b.equals(goal(r)) && !b.equals(goal(r).above())) return false;
            int who = r.s().getInt("who");
            if (who == 0) { r.note("domovyk.nobody"); return true; }
            if (who == 2) {
                r.s().putInt("open", 3);
                Look.show(r.p, Look.at(Look.CRASH, goal(r)));
                Hold.foes(r, 4, "minecraft:zombie");
                r.note("domovyk.let_in");
                r.s().putInt("n", 0);
                rest(r);
                return true;
            }
            if (!meal(held)) { r.note("wrong_item"); return true; }
            held.consume(1, r.p);
            r.s().putInt("open", 4);
            Look.show(r.p, Look.at(Look.FEED, goal(r)));
            r.l().playSound(null, b, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1, 1);
            r.sound(SoundEvents.VILLAGER_YES, 1);
            done(r);
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 5; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
    }

    /** II. П'ять речей утекли на ніжках. Загадка каже, котру ловити й куди її поставити. */
    private static final class Things extends Stage {
        private static final int N = 5;

        @Override protected void begin(Run r) {
            r.s().putLong("c", r.p.blockPosition().asLong());
            for (int i = 0; i < N; i++) {
                BlockPos at;
                int t = 0;
                do at = Site.near(r.l(), r.p.blockPosition(), 3, 8, r.p.getRandom()); while (t++ < 12 && r.placed(at));
                r.place(at, mark());
                r.s().putLong("p" + i, at.asLong());
            }
            List<Integer> order = new ArrayList<>(List.of(0, 1, 2, 3, 4));
            Collections.shuffle(order, new Random(r.p.getRandom().nextLong()));
            r.s().putIntArray("order", order);
            show(r);
        }

        private static int now(Run r) { return r.s().getIntArray("order")[Math.min(N - 1, r.s().getInt("n"))]; }

        private void show(Run r) {
            List<Look> all = new ArrayList<>();
            int[] o = r.s().getIntArray("order");
            Set<Integer> home = new HashSet<>();
            for (int k = 0; k < have(r); k++) home.add(o[k]);
            for (int i = 0; i < N; i++) all.add(Look.at(Look.PLACE, BlockPos.of(r.s().getLong("p" + i))).n(i).v(home.contains(i) ? 1 : 0, 0));
            for (Mob m : r.mine(48)) if (m.getPersistentData().contains("rasy_thing")) all.add(Look.on(Look.THING, m).n(m.getPersistentData().getInt("rasy_thing")));
            if (r.s().getBoolean("held")) all.add(Look.on(Look.THING, r.p).n(now(r)));
            Look.show(r.p, all);
        }

        @Override protected void second(Run r) {
            BlockPos c = BlockPos.of(r.s().getLong("c"));
            if (r.p.distanceToSqr(c.getCenter()) > 48 * 48) { r.redo("left"); return; }
            int[] o = r.s().getIntArray("order");
            for (int k = have(r); k < N; k++) if (r.entity("e" + o[k]) == null && !(k == have(r) && r.s().getBoolean("held"))) {
                Mob m = r.spawn("minecraft:rabbit", Site.near(r.l(), c, 6, 14, r.p.getRandom()), 0, 0, null);
                if (m == null) continue;
                m.getPersistentData().putInt("rasy_thing", o[k]);
                m.setInvulnerable(true); m.setSilent(true);
                m.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>((PathfinderMob) m, Player.class, 7, 1.5, 1.9));
                r.s().putUUID("e" + o[k], m.getUUID());
            }
            show(r);
        }

        @Override protected boolean touch(Run r, Entity e, ItemStack held) {
            int i = e.getPersistentData().getInt("rasy_thing");
            if (!e.getPersistentData().contains("rasy_thing") || r.s().getBoolean("held")) return true;
            if (i != now(r)) { r.note("domovyk.other_thing"); r.sound(SoundEvents.RABBIT_JUMP, 1.4f); return true; }
            r.s().putBoolean("held", true);
            e.discard();
            r.sound(SoundEvents.ITEM_PICKUP, .8f);
            show(r);
            return true;
        }

        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            for (int i = 0; i < N; i++) if (b.asLong() == r.s().getLong("p" + i)) {
                if (!r.s().getBoolean("held")) return true;
                if (i != now(r)) { r.s().putBoolean("held", false); r.note("domovyk.ran"); r.sound(SoundEvents.RABBIT_JUMP, .8f); show(r); return true; }
                r.s().putBoolean("held", false);
                r.s().putInt("n", have(r) + 1);
                Look.show(r.p, Look.at(Look.FEED, b));
                r.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), .8f + have(r) * .1f);
                if (have(r) >= N) r.next(); else show(r);
                return true;
            }
            return false;
        }
        @Override protected Component hint(Run r) { return r.text((r.s().getBoolean("held") ? "place" : "riddle") + (r.s().contains("order") ? now(r) : 0)); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return N; }
        @Override protected void end(Run r) { r.each(64, r::vanish); }
    }

    /** III. П'ятеро гостей лише натякають, чого хочуть. Три хибні страви, і гість іде. */
    private static final class Guests extends Stage {
        Guests() { within(600); }

        @Override protected void begin(Run r) {
            BlockPos c = r.p.blockPosition();
            r.s().putLong("c", c.asLong());
            List<Integer> want = new ArrayList<>(List.of(0, 1, 2, 3, 4));
            Collections.shuffle(want, new Random(r.p.getRandom().nextLong()));
            for (int i = 0; i < 5; i++) {
                Mob v = r.spawn("minecraft:villager", Site.near(r.l(), c, 3, 8, r.p.getRandom()), 0, 0, r.text("guest" + i));
                if (v == null) continue;
                v.setNoAi(true); v.setInvulnerable(true);
                v.getPersistentData().putInt("rasy_guest", want.get(i));
            }
            show(r);
        }
        private void show(Run r) { Look.show(r.p, r.mine(48).stream().filter(m -> m.getPersistentData().contains("rasy_guest")).map(m -> Look.on(Look.GUEST, m).n(m.getPersistentData().getInt("rasy_guest")).v(m.getPersistentData().getInt("rasy_mood"), 0)).toList()); }
        @Override protected void second(Run r) {
            if (r.p.distanceToSqr(BlockPos.of(r.s().getLong("c")).getCenter()) > 48 * 48) return;      // пішов по продукти
            show(r);
        }
        @Override protected boolean touch(Run r, Entity e, ItemStack held) {
            CompoundTag c = e.getPersistentData();
            if (!c.contains("rasy_guest") || c.getInt("rasy_mood") > 0) return true;
            int want = c.getInt("rasy_guest");
            if (!held.is(MEALS.get(want))) {
                Say.talk(r.p, e.getDisplayName(), r.text("want" + want));
                if (!meal(held)) return true;
                c.putInt("rasy_mood", c.getInt("rasy_mood") - 1);
                r.sound(SoundEvents.VILLAGER_NO, 1);
                show(r);
                if (c.getInt("rasy_mood") <= -3) r.broken("offended");
                return true;
            }
            held.consume(1, r.p);
            c.putInt("rasy_mood", 1);
            r.s().putInt("n", have(r) + 1);
            Look.show(r.p, Look.at(Look.FEED, e.position()));
            r.sound(SoundEvents.PLAYER_BURP, 1);
            show(r);
            if (have(r) >= 5) r.next();
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 5; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
        @Override protected void end(Run r) { r.each(64, r::vanish); }
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == PANTRY) {
            if (foes(p, p.position(), 12).stream().noneMatch(p::hasLineOfSight)) { Quests.note(p, "domovyk.no_foes"); return 0; }
            l.playSound(null, p.blockPosition(), SoundEvents.BARREL_OPEN, SoundSource.PLAYERS, 1, .8f);
            for (int i = 0; i < new int[]{5, 6, 8}[level - 1]; i++) { int n = i; after(p, 1 + 3 * i, () -> toss(p, n, level > 1 ? 4 : 3)); }
            return 24 - 2 * level;
        }
        Run r = Trail.of(p);
        if (r != null && (r.stage() instanceof Carry || p.level().dimension().location().getNamespace().equals(Rasy.ID))) { Quests.note(p, "fail.k.teleport"); return 0; }
        ServerLevel to = land(p);
        BlockPos h = hearth(p);
        to.getChunk(h);
        BlockPos at = Site.floor(to, h.getX(), h.getY(), h.getZ(), 4);
        if (at == null) at = Site.near(to, h, 1, 4, p.getRandom());
        List<ServerPlayer> all = new ArrayList<>(List.of(p));
        boolean second = Quests.level(p, SECOND) > 0;                // Другому дому присідати не треба, і кличе він здалека
        all.addAll(l.getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(second ? 12 : 5), o -> o != p && o.isAlive() && !o.isSpectator() && (second || o.isShiftKeyDown())));
        Look.show(p, Look.at(Look.DOORWAY, p.position()).yaw(p.getYRot()));
        for (LivingEntity e : foes(p, p.position(), 6)) { blind(p, e, 60); e.knockback(1.2, p.getX() - e.getX(), p.getZ() - e.getZ()); }      // двері гримнули перед носом
        for (ServerPlayer o : all) {
            l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, o.getX(), o.getY(.5), o.getZ(), 20, .3, .6, .3, .02);
            o.teleportTo(to, at.getX() + .5, at.getY(), at.getZ() + .5, o.getYRot(), 0);
            o.resetFallDistance();
            if (second) o.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        }
        Look.show(p, Look.at(Look.DOORWAY, at).yaw(p.getYRot()));
        return 300 - 60 * level;
    }

    /** Одна річ із комори летить у найближчих ворогів по черзі. */
    private static void toss(ServerPlayer p, int n, float damage) {
        List<LivingEntity> all = foes(p, p.position(), 14);
        all.removeIf(e -> !p.hasLineOfSight(e));
        if (all.isEmpty()) return;
        all.sort(Comparator.comparingDouble(p::distanceToSqr));
        LivingEntity e = all.get(n % Math.min(3, all.size()));
        Vec3 from = p.position().add(p.getRandom().nextDouble() * 2 - 1, 2.1, p.getRandom().nextDouble() * 2 - 1);
        Look.show(p, Look.from(Look.KITCHEN, from, e.getBoundingBox().getCenter()).n(FLIES | n % 6 << 8));
        after(p, FLIES, () -> { if (e.isAlive() && hit(p, e, damage)) e.knockback(.4, p.getX() - e.getX(), p.getZ() - e.getZ()); });
    }
    private static final int FLIES = 9;

    /** Комора колись була скринею: що в ній лишилося, вертається господареві. */
    private static void empty(ServerPlayer p) {
        CompoundTag d = Quests.data(p);
        if (!d.contains("pantry")) return;
        NonNullList<ItemStack> all = NonNullList.withSize(27, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(d.getCompound("pantry"), all, p.registryAccess());
        d.remove("pantry");
        for (ItemStack s : all) if (!s.isEmpty() && !p.getInventory().add(s)) p.drop(s, false);
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive()) return;
        empty(p);
        if (!home(p, 48)) return;
        int w = Quests.level(p, WALLS), g = Quests.level(p, GUEST);
        if (w > 0 && p.tickCount / 20 % (5 - w) == 0) p.heal(1);
        if (g > 0 && p.tickCount / 20 % 5 == 0) for (Player o : p.serverLevel().getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(hearth(p)).inflate(48), o -> o != p && !o.isSpectator())) {
            if (!o.hasEffect(MobEffects.HEALTH_BOOST)) o.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 300, 0, false, false, true));
            else o.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 300, o.getEffect(MobEffects.HEALTH_BOOST).getAmplifier(), false, false, true));
            o.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, g > 2 ? 1 : 0, false, false, true));
            if (g > 1) o.addEffect(new MobEffectInstance(MobEffects.LUCK, 200, 0, false, false, true));
        }
    }

    @Override public void ate(ServerPlayer p, int tier, ItemStack s) {
        int l = Quests.level(p, HOST);
        var f = s.getItem().components().get(net.minecraft.core.component.DataComponents.FOOD);
        if (l == 0 || f == null) return;
        p.getFoodData().eat(Math.max(1, Math.round(f.nutrition() * (.15f + .1f * l))), .5f);
        for (Player o : p.serverLevel().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8), o -> o != p && o.isAlive() && !o.isSpectator() && o.getHealth() < o.getMaxHealth())) {
            o.heal(1 + l);
            Look.show(p, Look.at(Look.FEED, o.position()));
        }
    }

    @Override public boolean spawns(ServerPlayer p, int tier, Vec3 at) {
        int l = Quests.level(p, WARD);
        return l == 0 || !home(p, 200) || at.distanceTo(hearth(p).getCenter()) > 24 + 8 * l;
    }
}
