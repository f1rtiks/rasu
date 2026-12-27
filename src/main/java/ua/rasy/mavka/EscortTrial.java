package ua.rasy.mavka;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/** III. Проводи: поранений олень-дух іде за Мавкою крізь ніч. Світло його лякає, хижаки полюють на нього, а цвіт, метелики й вода відволікають. */
final class EscortTrial implements Trial {
    private static final ResourceLocation DEER = ResourceLocation.parse("twilightforest:deer"), PORTAL = ResourceLocation.parse("twilightforest:twilight_portal");
    /** Стоянка кожні 300 блоків: туди олень вертається після загибелі. */
    static final int STAGE = 300;
    /** Світло, від якого олень тікає. */
    private static final int BRIGHT = 8;
    /** Чим відволікається: ті самі числа, що b у {@link Look#DEER}. */
    static final int FLOWER = 2, BUTTERFLIES = 3, WATER = 4;
    /** Скільки секунд спокою, перш ніж щось його зацікавить, скільки він там, якщо не кликати. */
    private static final int CALM = 35, STAY = 14;

    @Override
    public boolean ready(ServerPlayer p) {
        if (p.level().dimension() != Level.OVERWORLD) { note(p, "overworld_only"); return false; }
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) { note(p, "mavka.peaceful"); return false; }
        return true;
    }

    @Override
    public Component begin(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        BlockPos at = Raid.spot(l, p.blockPosition(), 6, 12, p.getRandom());
        int len = RasyConfig.ESCORT.get(), best = -1;
        for (int i = 0; i < 32; i++) {                 // шукаємо бік, де портал стане в лісі, а не в морі
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            int x = at.getX() + (int) (Math.cos(a) * len), z = at.getZ() + (int) (Math.sin(a) * len);
            int score = 0;
            for (int k = 1; k <= 4; k++) {
                Holder<net.minecraft.world.level.biome.Biome> b = l.getUncachedNoiseBiome(QuartPos.fromBlock(at.getX() + (x - at.getX()) * k / 4), QuartPos.fromBlock(l.getSeaLevel() + 8), QuartPos.fromBlock(at.getZ() + (z - at.getZ()) * k / 4));
                boolean wet = b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER);
                score += wet ? 0 : k == 4 ? b.is(Mavka.FOREST) ? 6 : 4 : 1;
            }
            if (score > best) { best = score; m.putInt("tx", x); m.putInt("tz", z); }
        }
        place(m, "at", at);
        place(m, "camp", at);
        return deer(p, m) == null ? null : t(night(l) ? "escort.go" : "escort.wait");
    }

    /** Дух: рана на боці блідне зі здоров'ям, на рогах по цвіту за кожну стоянку, від світла блимає, удень спить. */
    private static void look(ServerPlayer p, CompoundTag m, Mob d, boolean night) {
        int bloom = m.getInt("stage") + 1;
        Look.show(p, Look.on(Look.DEER, d).v(d.getHealth() / d.getMaxHealth(), m.getInt("fear") > 0 ? 1 : m.getInt("busy")).n(night ? bloom : -bloom));
    }

    private static void place(CompoundTag m, String k, BlockPos at) { m.putLong(k, at.asLong()); }
    static BlockPos place(CompoundTag m, String k) { return BlockPos.of(m.getLong(k)); }

    /** Олень або null, якщо він у незавантаженому шматку світу; загиблого повертає до стоянки. */
    static Mob deer(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        if (l.dimension() != Level.OVERWORLD) return null;
        if (m.hasUUID("deer") && l.getEntity(m.getUUID("deer")) instanceof Mob d && d.isAlive()) return d;
        BlockPos at = place(m, "at");
        if (!Raid.loaded(l, at.getX(), at.getZ()) || at.distToCenterSqr(p.position()) > 64 * 64) return null;
        @SuppressWarnings("unchecked") EntityType<? extends Mob> type = BuiltInRegistries.ENTITY_TYPE.containsKey(DEER) ? (EntityType<? extends Mob>) BuiltInRegistries.ENTITY_TYPE.get(DEER) : EntityType.HORSE;
        Mob d = Raid.ward(p, type, at, "deer");
        if (d == null) return null;
        d.getAttribute(Attributes.MAX_HEALTH).setBaseValue(24);
        d.setHealth(24);
        d.setCustomName(t("deer"));
        m.putUUID("deer", d.getUUID());
        look(p, m, d, night(l));
        return d;
    }

    @Override
    public void second(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        Mob d = deer(p, m);
        if (d == null) return;
        place(m, "at", d.blockPosition());
        d.removeFreeWill();
        boolean night = night(l);
        look(p, m, d, night);
        d.setNoAi(!night);
        if (!night) {                                  // удень дух спить і нікого не цікавить
            Raid.near(p, d.blockPosition(), 48).forEach(e -> Quests.vanish(p, e));
            if (p.tickCount % 60 < 20) l.playSound(null, d.blockPosition(), SoundEvents.HORSE_BREATHE, SoundSource.NEUTRAL, .3f, 1.5f);
            return;
        }
        for (Mob e : Raid.near(p, d.blockPosition(), 40)) if (e.getTarget() == null || !e.getTarget().isAlive()) e.setTarget(d);
        BlockPos to = new BlockPos(m.getInt("tx"), 0, m.getInt("tz"));
        double left = Math.hypot(to.getX() - d.getX(), to.getZ() - d.getZ());
        if (left < 80) portal(p, m);
        if (left < 12) { arrive(p, d); return; }
        int stage = (int) ((RasyConfig.ESCORT.get() - left) / STAGE);
        if (stage > m.getInt("stage")) {
            m.putInt("stage", stage);
            place(m, "camp", d.blockPosition());
            l.playSound(null, d.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 1.5f, 1.3f);
            Look.show(p, Look.at(Look.BLOOM, d.position().add(0, 1.6, 0)));
            hunt(p, m, d, stage);
        }
        if (afraid(p, m, d, l)) { m.remove("lure"); m.remove("busy"); return; }
        if (wander(p, m, d, l)) return;
        double far = d.distanceTo(p);
        if (far > 48 || p.isFallFlying() || p.isPassenger()) { d.getNavigation().stop(); return; }
        // крізь хащі й воду дух просто з'являється ближче, якщо Мавка поруч і стоїть на землі
        if (far > 16 && p.onGround() && m.getInt("behind") >= 3) {
            Vec3 back = p.position().subtract(p.getLookAngle().multiply(3, 0, 3));
            BlockPos at = Raid.ground(l, (int) Math.floor(back.x), (int) Math.floor(back.z));
            if (Math.abs(at.getY() - p.getY()) > 4) at = p.blockPosition();
            l.sendParticles(ParticleTypes.END_ROD, d.getX(), d.getY(.5), d.getZ(), 15, .3, .5, .3, .03);
            d.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            m.putInt("behind", 0);
        }
        m.putInt("behind", far > 16 ? m.getInt("behind") + 1 : 0);
        if (far > 4) d.getNavigation().moveTo(p, 1.5); else d.getNavigation().stop();
    }

    /** Чи відволікся олень. Він підходить до того, що помітив, і забуває про дорогу, поки його не покличуть або сам не награється. */
    private static boolean wander(ServerPlayer p, CompoundTag m, Mob d, ServerLevel l) {
        boolean safe = Raid.near(p, d.blockPosition(), 40).isEmpty() && d.distanceTo(p) < 24;
        if (!m.contains("lure")) {
            int calm = safe ? m.getInt("calm") + 1 : 0;
            m.putInt("calm", calm);
            if (calm < CALM + d.getId() % 7 || !lure(m, d, l)) return false;
            m.putInt("calm", 0);
            m.putInt("bored", 0);
            step(p, "escort.lure." + m.getInt("lure"));
        }
        int kind = m.getInt("lure"), bored = m.getInt("bored") + 1;
        BlockPos at = place(m, "bait");
        m.putInt("bored", bored);
        if (!safe || bored > STAY + 8) { leave(m); return false; }
        Look.show(p, Look.at(Look.LURE, at).n(kind));
        double near = Math.hypot(at.getX() + .5 - d.getX(), at.getZ() + .5 - d.getZ());
        boolean there = near < (kind == BUTTERFLIES ? 4 : 2.6);
        if (!there) { m.putInt("busy", 0); d.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1.15); return true; }
        m.putInt("busy", kind);
        m.putInt("stay", m.getInt("stay") + 1);
        if (kind == BUTTERFLIES) {                     // ганяє їх по колу
            double a = p.tickCount * .05;
            d.getNavigation().moveTo(at.getX() + .5 + Math.cos(a) * 2.4, at.getY(), at.getZ() + .5 + Math.sin(a) * 2.4, 1.2);
        } else {
            d.getNavigation().stop();
            d.getLookControl().setLookAt(at.getX() + .5, at.getY(), at.getZ() + .5, 60, 60);
            float yaw = (float) Math.toDegrees(Math.atan2(d.getX() - at.getX() - .5, at.getZ() + .5 - d.getZ()));
            d.setYRot(yaw); d.setYBodyRot(yaw);
            l.playSound(null, d.blockPosition(), kind == FLOWER ? SoundEvents.HORSE_EAT : SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, .5f, 1.3f);
        }
        if (m.getInt("stay") < STAY) return true;
        if (kind == FLOWER) d.heal(2);
        leave(m);
        return false;
    }

    private static void leave(CompoundTag m) { m.remove("lure"); m.remove("busy"); m.remove("stay"); }

    /** Вибирає поряд те, що олень помітить: воду, якщо вона є, інакше квітку чи метеликів. */
    private static boolean lure(CompoundTag m, Mob d, ServerLevel l) {
        var r = d.getRandom();
        for (int i = 0; i < 40; i++) {
            double a = r.nextDouble() * Math.PI * 2, far = 5 + r.nextDouble() * 6;
            BlockPos at = Raid.ground(l, (int) Math.floor(d.getX() + Math.cos(a) * far), (int) Math.floor(d.getZ() + Math.sin(a) * far));
            if (!l.isLoaded(at) || Math.abs(at.getY() - d.getY()) > 2) continue;
            boolean wet = l.getFluidState(at.below()).is(net.minecraft.tags.FluidTags.WATER);
            if (!wet && (i < 12 || !Grove.free(l, at) || !l.getBlockState(at.below()).isFaceSturdy(l, at.below(), Direction.UP))) continue;
            place(m, "bait", at);
            m.putInt("lure", wet ? WATER : r.nextBoolean() ? FLOWER : BUTTERFLIES);
            return true;
        }
        return false;
    }

    /** ПКМ по оленю, який загрався: він згадує про дорогу. */
    private static boolean call(ServerPlayer p, CompoundTag m, Mob d) {
        if (!m.contains("lure") || m.getInt("busy") == 0) return false;
        leave(m);
        m.putInt("calm", 0);
        Look.show(p, Look.on(Look.ACTED, d).n(1));
        look(p, m, d, true);
        p.serverLevel().playSound(null, d.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1, 1.4f);
        step(p, "escort.called");
        return true;
    }

    /** Чи налякало оленя світло; наляканий він п'ять секунд біжить назад. */
    private static boolean afraid(ServerPlayer p, CompoundTag m, Mob d, ServerLevel l) {
        boolean light = l.getBrightness(LightLayer.BLOCK, d.blockPosition()) >= BRIGHT || d.distanceTo(p) < 16 && (torch(p.getMainHandItem()) || torch(p.getOffhandItem()));
        int fear = light ? 5 : m.getInt("fear") - 1;
        if (light && m.getInt("fear") <= 0) { m.putInt("fear", fear); look(p, m, d, true); step(p, "escort.light"); l.playSound(null, d.blockPosition(), SoundEvents.HORSE_BREATHE, SoundSource.NEUTRAL, 1, 1.4f); }
        m.putInt("fear", Math.max(0, fear));
        if (fear <= 0) return false;
        BlockPos camp = place(m, "camp");
        Vec3 back = new Vec3(camp.getX() - d.getX(), 0, camp.getZ() - d.getZ());
        if (back.lengthSqr() < 9) back = d.position().subtract(p.position()).multiply(1, 0, 1);
        back = d.position().add(back.normalize().scale(12));
        BlockPos at = Raid.ground(l, (int) back.x, (int) back.z);
        d.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1.8);
        return true;
    }

    static boolean torch(ItemStack s) {
        return s.is(Items.LAVA_BUCKET) || s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() >= BRIGHT;
    }

    /** На кожній стоянці на оленя чатує зграя, щоразу більша. */
    static int hunt(ServerPlayer p, CompoundTag m, Mob d, int stage) {
        int n = 0;
        for (int i = 0; i < 2 + Math.min(4, stage); i++) {
            Mob e = Raid.enemy(p, i % 3 == 0 ? EntityType.SPIDER : i % 3 == 1 ? EntityType.ZOMBIE : EntityType.SKELETON, d.blockPosition());
            if (e != null) { e.setTarget(d); n++; }
        }
        p.playNotifySound(SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 1, .7f);
        step(p, "escort.hunt");
        return n;
    }

    /** ПКМ із яблуком чи ягодами підліковує оленя. */
    static void feed(ServerPlayer p, CompoundTag m, Entity hit, ItemStack s) {
        if (!(hit instanceof Mob d) || call(p, m, d) || !(s.is(Items.APPLE) || s.is(Items.SWEET_BERRIES) || s.is(Items.GLOW_BERRIES) || s.is(Items.WHEAT)) || d.getHealth() >= d.getMaxHealth()) return;
        s.consume(1, p);
        d.heal(4);
        p.serverLevel().sendParticles(ParticleTypes.HEART, d.getX(), d.getY(1), d.getZ(), 4, .3, .2, .3, 0);
    }

    /** Ставок із квітами в кінці дороги; з Twilight Forest це справжній портал. */
    static void portal(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        int x = m.getInt("tx"), z = m.getInt("tz");
        if (m.getBoolean("portal") || !Raid.loaded(l, x - 3, z - 3) || !Raid.loaded(l, x + 4, z + 4)) return;
        m.putBoolean("portal", true);
        int y = Raid.ground(l, x, z).getY() - 1;
        Block pool = BuiltInRegistries.BLOCK.getOptional(PORTAL).orElse(Blocks.WATER);
        Block[] flowers = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY};
        for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 2; dz++) {
            BlockPos at = new BlockPos(x + dx, y, z + dz);
            boolean in = dx >= 0 && dx < 2 && dz >= 0 && dz < 2;
            l.setBlock(at.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!in) l.setBlock(at, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int up = 1; up <= 3; up++) if (!l.getBlockState(at.above(up)).isAir()) l.setBlock(at.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!in) l.setBlock(at.above(), flowers[Math.floorMod(dx * 3 + dz, 4)].defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) l.setBlock(new BlockPos(x + dx, y, z + dz), pool.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void arrive(ServerPlayer p, Mob d) {
        ServerLevel l = p.serverLevel();
        Look.show(p, Look.at(Look.BLOOM, d.position().add(0, 1, 0)));
        l.sendParticles(ParticleTypes.END_ROD, d.getX(), d.getY(.5), d.getZ(), 120, .6, 1, .6, .1);
        l.playSound(null, d.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.NEUTRAL, .4f, 1.6f);
        complete(p);
    }

    @Override
    public void died(ServerPlayer p, CompoundTag m, LivingEntity dead, Entity killer) {
        if (!m.hasUUID("deer") || !m.getUUID("deer").equals(dead.getUUID())) return;
        m.remove("deer");
        leave(m);
        m.putLong("at", m.getLong("camp"));
        Raid.near(p, dead.blockPosition(), 48).forEach(e -> Quests.vanish(p, e));
        step(p, "escort.fallen");
    }

    @Override public int steps(CompoundTag m) { return 0; }

    @Override
    public void describe(ServerPlayer p, CompoundTag m, Tale t) {
        int len = RasyConfig.ESCORT.get();
        BlockPos at = place(m, "at");
        double left = Math.hypot(m.getInt("tx") - at.getX(), m.getInt("tz") - at.getZ());
        boolean here = p.level().dimension() == Level.OVERWORLD;
        Mob d = here && m.hasUUID("deer") && p.serverLevel().getEntity(m.getUUID("deer")) instanceof Mob e ? e : null;
        t.step(t("step.escort.road"), (int) Math.max(0, Math.min(len - 1, len - left)), len);
        t.health(t("step.escort.deer"), d == null ? 100 : (int) Math.ceil(d.getHealth() / d.getMaxHealth() * 100));
        long clock = p.server.overworld().getDayTime() % 24000;
        boolean night = night(p.server.overworld());
        t.time = t(night ? "time.dawn" : "time.dusk");
        t.left = (int) (night ? DAWN - clock : Math.floorMod(DUSK - clock, 24000L)) / 20;
        if (!here) { t.hint = t("hint.wisp.home"); return; }
        if (d == null || d.distanceTo(p) > 32) { t.goal(at.getX(), at.getZ()); t.hint = t("hint.escort.back"); return; }
        t.goal(m.getInt("tx"), m.getInt("tz"));
        t.hint = t(!night ? "hint.escort.day" : m.getInt("fear") > 0 ? "hint.escort.light" : !Raid.near(p, d.blockPosition(), 40).isEmpty() ? "hint.escort.hunt" : m.contains("lure") ? "hint.escort.lure" : "hint.escort.go");
    }
}
