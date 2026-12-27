package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Чугайстер: велетень-охоронець гір. */
public final class Chuhaister extends Folk {
    public static final Chuhaister KIN = new Chuhaister();
    public final Skill STOMP = spell("STOMP", 1, "stomp"), TALL = skill("TALL", 1, 1), BOULDER = skill("BOULDER", 2, 3), BARK = spell("BARK", 3, "oakskin"), LUMBER = skill("LUMBER", 3, 1),
            QUAKE = spell("QUAKE", 4, "earthquake"), MOUNT = skill("MOUNT", 4, 3), SHOULDERS = skill("SHOULDERS", 5, 3), THUMP = action("THUMP", 5, 3);

    private Chuhaister() {
        super(4, "chuhaister");
        flaw("slow", "generic.movement_speed", PART, ALWAYS, -.1);
        flaw("dull", "irons_spellbooks:max_mana", PART, ALWAYS, -.5);
        flaw("tall", "generic.scale", ADD, ALWAYS, .15, .15, .15, .15, .5);
        gift(BOULDER, "generic.max_health", ADD, 4, 6, 8);
        gift(BOULDER, "generic.knockback_resistance", ADD, .4, .6, .8);
        gift(MOUNT, "generic.max_health", ADD, 8, 10, 12);
        gift(SHOULDERS, "generic.step_height", ADD, .5);

        trail(1).add(0, new Marks(5, Marks.How.SKILL, STOMP.spell, Chuhaister::mark, Chuhaister::mark).drawn(Chuhaister::tracks).done((r, i) -> Look.show(r.p, Look.at(Look.STOMPED, BlockPos.of(Marks.all(r).get(i).getLong("p"))))).spread(30, 55).oneByOne()
                .glow(ParticleTypes.HAPPY_VILLAGER).shown((r, i) -> { if (i >= 2) Hold.foes(r, 4, "minecraft:zombie"); })
                .allow((r, at) -> { if (r.mine(32).isEmpty()) return true; r.note("kill_first"); return false; }).rules(Rule.RACIAL));
        Trail bells = trail(2).from(Level.OVERWORLD);
        for (int i = 0; i < 2; i++) bells.add(2 * i, new Reach(24, 230))
                .add(2 * i, new Marks(1, Marks.How.CLICK, "", () -> Blocks.BELL.defaultBlockState(), () -> Blocks.AIR.defaultBlockState()).spread(8, 16).dress(Chuhaister::camp))
                .add(2 * i + 1, new Carry("bell", 230).heavy().each(Chuhaister::bell).to(r -> r.m.contains("village") ? BlockPos.of(r.m.getLong("village")) : null).ambush(70, (r, n) -> { r.sound(SoundEvents.BELL_BLOCK, 1); Hold.foes(r, 2 + n, "minecraft:zombie"); }));
        Trail dance = trail(3).from(Level.OVERWORLD).add(0, new Reach(32, 200, "@mowziesmobs:umvuthana_grove", "minecraft:savanna"));
        for (int i = 0; i < 3; i++) { int no = i; dance.add(1 + i, new Rhythm(120, 32 - 6 * i, 3).beat((r, ok) -> Look.show(r.p, Look.at(Look.BEAT, r.p.position()).n(ok ? 1 : 0))).each(r -> {
            Look.show(r.p, Look.at(Look.DANCE, BlockPos.of(r.s().getLong("c"))).n(no | 32 - 6 * no << 4).v(1 - r.s().getInt("clock") / 120.0, 0).age(r.s().getInt("t")));
            if (r.p.tickCount / 20 % 20 == 0 && r.mine(40).size() < 6) Hold.foes(r, 2, Quests.exists("mowziesmobs:umvuthana_raptor") && r.p.getRandom().nextBoolean() ? "mowziesmobs:umvuthana_raptor" : "minecraft:husk"); })); }
        trail(4).add(0, new Slay(Foe.of("Вротнаута", "Візера", "mowziesmobs:ferrous_wroughtnaut", "minecraft:wither")).deadly())
                .add(1, new Slay(Foe.of("Кобольдіатора", "Вардена", "cataclysm:kobolediator", "minecraft:warden")).deadly())
                .add(2, new Duel(Foe.of("", "", "minecraft:ravager"), 160, 14, "rival").deadly().rules(Rule.FISTS));
        trail(5).add(0, new Climb(0)).add(1, new Climb(1)).add(2, new Climb(2)).add(3, new Climb(3))
                .add(4, new Duel(Foe.of("Незеритову потвору", "Вардена", "cataclysm:netherite_monstrosity", "minecraft:warden"), 0, 0, null).rules(Rule.keep("no_shield", p -> !p.isBlocking() && !(p.getOffhandItem().getItem() instanceof ShieldItem)), Rule.blow("melee", (p, s) -> s.isDirect() || Rule.RACIAL.blow().test(p, s))));
    }

    private static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }

    /** Сліди сестри: пройдений розквітає, а земля хвилею веде до наступного. */
    private static void tracks(Run r) {
        var all = Marks.all(r);
        List<Look> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            BlockPos at = BlockPos.of(all.get(i).getLong("p"));
            boolean on = i + 1 < all.size();
            Vec3 d = on ? BlockPos.of(all.get(i + 1).getLong("p")).getCenter().subtract(at.getCenter()) : Vec3.ZERO;
            out.add(Look.at(Look.TRACK, at).n(i).v(all.get(i).getInt("lit") > 0 ? 1 : 0, on ? 1 : 0).yaw(on ? Math.toDegrees(Math.atan2(-d.x, d.z)) : i * 57));
        }
        Look.show(r.p, out);
    }

    /** Дзвін мовчить, поки йдеш рівно. Стрибок чи різкий поворот чує зомбі поблизу. */
    private static void bell(Run r) {
        Look.show(r.p, Look.on(Look.BELL, r.p));
        float yaw = r.p.getYRot(), was = r.s().contains("yaw") ? r.s().getFloat("yaw") : yaw;
        r.s().putFloat("yaw", yaw);
        int quiet = Math.max(0, r.s().getInt("quiet") - 1);
        boolean loud = quiet == 0 && (!r.p.onGround() || Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - was)) > 100);
        if (loud) {
            Look.show(r.p, Look.at(Look.DONG, r.p.position()).v(1, 0));
            if (r.mine(40).size() < 4 && Quests.night(r.l())) Hold.foes(r, 1, "minecraft:zombie");
            quiet = 4;
        } else if (r.p.tickCount / 20 % 4 == 0) Look.show(r.p, Look.at(Look.DONG, r.p.position()).v(.12, 0));
        r.s().putInt("quiet", quiet);
    }

    private static void camp(Run r, BlockPos at) {
        if (!r.m.contains("village")) r.m.putLong("village", r.p.blockPosition().asLong());
        for (int i = 0; i < 4; i++) {
            Mob m = r.spawn(i == 0 ? "minecraft:vindicator" : "minecraft:pillager", Site.near(r.l(), at, 2, 6, r.p.getRandom()), 0, 0, null);
            if (m != null) m.setTarget(r.p);
        }
        BlockPos fire = Site.near(r.l(), at, 2, 4, r.p.getRandom());
        r.place(fire, Blocks.CAMPFIRE.defaultBlockState());
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    public boolean uses(ServerPlayer p, int tier, ItemStack s) {
        if (!(s.getItem() instanceof ProjectileWeaponItem)) return true;
        p.displayClientMessage(Rasy.t("chuhaister.bow").withStyle(net.minecraft.ChatFormatting.GRAY), true);
        return false;
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        int l = Quests.level(p, SHOULDERS);
        if (l > 0 && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_RESISTANCE)) e.setAmount(e.getAmount() * (1 - .15f - .05f * l));
    }

    /** Лісоруб: дерево падає ціле. Зруб будинку без листя не чіпає; присівши, рубають по одному блоку. */
    @Override
    public void broke(ServerPlayer p, int tier, BlockPos at, BlockState s) {
        if (Quests.level(p, LUMBER) == 0 || !s.is(BlockTags.LOGS) || p.isShiftKeyDown() || p.isCreative()) return;
        ServerLevel l = p.serverLevel();
        Set<BlockPos> seen = new HashSet<>(Set.of(at));
        Deque<BlockPos> todo = new ArrayDeque<>(seen);
        List<BlockPos> logs = new ArrayList<>();
        int leaves = 0;
        while (!todo.isEmpty() && logs.size() < 160) for (BlockPos n : BlockPos.betweenClosed(todo.peek().offset(-1, -1, -1), todo.poll().offset(1, 1, 1))) {
            BlockPos q = n.immutable();
            if (Math.abs(q.getX() - at.getX()) > 8 || Math.abs(q.getZ() - at.getZ()) > 8 || !seen.add(q)) continue;
            BlockState b = l.getBlockState(q);
            if (b.is(BlockTags.LOGS)) { logs.add(q); todo.add(q); }
            else if (b.is(BlockTags.LEAVES) && !b.getOptionalValue(LeavesBlock.PERSISTENT).orElse(false)) leaves++;
        }
        if (leaves < 5) return;
        for (BlockPos q : logs) l.destroyBlock(q, true, p);
        p.getMainHandItem().hurtAndBreak(Math.max(1, logs.size() / 4), p, EquipmentSlot.MAINHAND);
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (!p.onGround()) { Quests.note(p, "stand"); return 0; }
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(p.getOnPos())), p.getX(), p.getY(), p.getZ(), 300, 4, .2, 4, .3);
        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, .8f, .6f);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10, 4, 10), e -> e != p && e.isAlive() && !e.isAlliedTo(p) && !(e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())))) {
            Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.4);
            e.hurt(l.damageSources().playerAttack(p), 4 + 2 * level);
            e.push(d.x, .6, d.z);
            e.hurtMarked = true;
        }
        return new int[]{30, 24, 18}[level - 1];
    }

    // ── V. Плечі світу ─────────────────────────────────────────────────────

    /** П'ятсот блоків підйому з каменем у руці. Хто зірвався, вертається на останню стоянку. */
    private static final class Climb extends Stage {
        private final int zone;
        Climb(int zone) { this.zone = zone; }

        private static ServerLevel mountain(Run r) { return r.p.server.getLevel(Trials.MOUNTAIN); }

        @Override
        protected void begin(Run r) {
            ServerLevel l = mountain(r);
            if (l == null) { r.fail("dimension"); return; }
            if (!r.m.contains("slot")) {
                r.m.putInt("slot", Math.floorMod(r.p.getUUID().hashCode(), 900));
                double a = r.p.getRandom().nextDouble() * Math.PI * 2;
                BlockPos c = Trials.peak(r.m.getInt("slot"));
                int x = c.getX() + (int) (Math.cos(a) * 1990), z = (int) (Math.sin(a) * 1990);
                r.m.putLong("camp", new BlockPos(x, Trials.height(x, z) + 1, z).asLong());
            }
            BlockPos camp = BlockPos.of(r.m.getLong("camp"));
            if (r.l() != l || r.p.distanceToSqr(camp.getCenter()) > 40 * 40) r.leave(l, camp.getBottomCenter().add(1, .2, 0));
            r.place(camp, Blocks.CAMPFIRE.defaultBlockState());
            if (!r.holds("stone")) r.give(r.relic("stone"));
            r.s().putInt("best", r.p.getBlockY());
        }

        @Override
        protected void second(Run r) {
            ServerPlayer p = r.p;
            if (r.l() != mountain(r)) { r.redo("again"); return; }
            if (p.isFallFlying()) p.stopFallFlying();
            if (p.getAbilities().flying && !p.isCreative()) { p.getAbilities().flying = false; p.onUpdateAbilities(); }
            if (p.isPassenger()) p.stopRiding();
            p.setSprinting(false);
            if (p.getY() - r.s().getInt("last") > 24 && r.s().contains("last") || p.getY() < r.s().getInt("best") - 60) { r.redo("slipped"); return; }
            r.s().putInt("last", p.getBlockY());
            if (p.onGround()) r.s().putInt("best", Math.max(r.s().getInt("best"), p.getBlockY()));
            boolean held = p.getMainHandItem().is(Rasy.RELICS.get("stone").get()) || p.getOffhandItem().is(Rasy.RELICS.get("stone").get());
            if (!held) { r.effect(MobEffects.MOVEMENT_SLOWDOWN, 2, 3); r.bar(r.text("hold").withStyle(net.minecraft.ChatFormatting.RED)); }
            int t = p.tickCount / 20;
            boolean gust = zone == 2 && t % 20 < 5, thin = zone == 3 && t % 25 < 8;
            BlockPos peak = Trials.peak(r.m.getInt("slot"));
            Vec3 down = p.position().subtract(peak.getBottomCenter());
            Look.show(p, Look.on(Look.BELT, p).n(zone).v(gust || thin ? 1 : .1, 0).yaw(Math.toDegrees(Math.atan2(-down.x, down.z))));
            switch (zone) {
                case 0 -> { if (t % 45 == 0 && r.mine(40).size() < 5) Hold.foes(r, 2, p.getRandom().nextBoolean() ? "minecraft:spider" : "minecraft:zombie"); }
                case 1 -> { if (t % 6 == 0) rock(r); }
                case 2 -> {
                    if (gust && !p.isCrouching()) { Vec3 d = down.multiply(1, 0, 1).normalize().scale(.35); p.push(d.x, .05, d.z); p.hurtMarked = true; }
                    if (gust && t % 20 == 0) r.l().playSound(null, p.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, .8f, .7f);
                    p.setTicksFrozen(Math.min(p.getTicksFrozen() + 25, 160));
                    if (near(r, Blocks.CAMPFIRE) || near(r, Blocks.TORCH)) p.setTicksFrozen(0);
                }
                default -> { if (thin) { r.effect(MobEffects.WEAKNESS, 3, 0); r.effect(MobEffects.MOVEMENT_SLOWDOWN, 3, 1); p.causeFoodExhaustion(.6f); r.bar(r.text("thin")); } }
            }
            if (!p.onGround() || p.getY() < goalY()) return;
            r.m.putLong("camp", (zone == 3 ? new BlockPos(peak.getX(), Trials.TOP + 1, 0) : p.blockPosition()).asLong());
            r.next();
        }

        private int goalY() { return zone == 3 ? Trials.TOP + 1 : 520 + 500 * zone; }

        private static boolean near(Run r, Block b) { for (BlockPos q : BlockPos.betweenClosed(r.p.blockPosition().offset(-3, -1, -3), r.p.blockPosition().offset(3, 2, 3))) if (r.l().getBlockState(q).is(b)) return true; return false; }

        private static void rock(Run r) {
            Vec3 v = r.p.position().add((r.p.getRandom().nextDouble() - .5) * 5, 14, (r.p.getRandom().nextDouble() - .5) * 5);
            Look.show(r.p, Look.at(Look.ROCK, new Vec3(Math.floor(v.x) + .5, r.p.getY(), Math.floor(v.z) + .5)));
            FallingBlockEntity f = FallingBlockEntity.fall(r.l(), BlockPos.containing(v), Blocks.COBBLESTONE.defaultBlockState());
            f.setHurtsEntities(1.2f, 8);
            f.disableDrop();
            r.l().playSound(null, r.p.blockPosition(), SoundEvents.GRAVEL_FALL, SoundSource.BLOCKS, 1, .6f);
        }

        @Override protected int have(Run r) { return Math.max(0, Math.min(need(r), r.p.getBlockY() - (zone == 0 ? 20 : 20 + 500 * zone))); }
        @Override protected int need(Run r) { return 500; }
        @Override protected BlockPos goal(Run r) { return Trials.peak(r.m.getInt("slot")); }
    }
}
