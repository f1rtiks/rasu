package ua.rasy.folk;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import ua.rasy.*;

/** Спроба квесту: гравець, її стан m і стан поточної сходинки s. */
public final class Run {
    public final ServerPlayer p;
    public final Folk kin;
    final Trail trail;
    public final CompoundTag m;

    Run(ServerPlayer p, Folk kin, Trail trail, CompoundTag m) { this.p = p; this.kin = kin; this.trail = trail; this.m = m; }

    /** Стан поточної сходинки. */
    public CompoundTag s() { if (!m.contains("s")) m.put("s", new CompoundTag()); return m.getCompound("s"); }
    public ServerLevel l() { return p.serverLevel(); }
    public Stage stage() { return trail.stages().get(Math.min(m.getInt("at"), trail.stages().size() - 1)); }

    // ── тексти ─────────────────────────────────────────────────────────────

    /** Текст цього квесту: rasy.раса.qN.ключ. */
    public MutableComponent text(String k, Object... a) { return Rasy.t(kin.id + ".q" + trail.q + "." + k, a); }
    public void say(String k, Object... a) { Quests.toast(p, RasyNet.STEP, "rasy." + kin.id + ".quest." + trail.q, text(k, a)); }
    public void note(String k, Object... a) { Quests.note(p, k, a); }
    public void sound(SoundEvent s, float pitch) { p.playNotifySound(s, SoundSource.PLAYERS, 1, pitch); }
    public void bar(Component c) { Say.line(p, c); }
    /** Рядок зі шкалою 0..1. */
    public void gauge(Component c, double v) { Say.gauge(p, c, v); }

    // ── хід ────────────────────────────────────────────────────────────────

    void enter(int i) {
        m.putInt("at", i);
        m.put("s", new CompoundTag());
        stay();
        CompoundTag f = new CompoundTag();
        f.putString("d", l().dimension().location().toString());
        f.putLong("p", p.blockPosition().asLong());
        m.put("from", f);
        m.remove("back");
        Stage s = stage();
        if (s.limit > 0) s().putInt("left", s.limit);
        s.begin(this);
    }

    /** Сходинку пройдено. */
    public void next() {
        Stage was = stage();
        was.end(this);
        unplace(true);
        int i = m.getInt("at") + 1;
        if (i >= trail.stages().size()) { Quests.complete(p); return; }
        boolean line = trail.stages().get(i).step != was.step;
        enter(i);
        if (line && m.contains("at") && Quests.data(p).getBoolean("active")) { say("s" + was.step); Quests.sendState(p, false); }
    }

    /** Сходинка з початку. */
    public void redo(String why) {
        stage().end(this);
        unplace(false);
        dismiss();
        enter(m.getInt("at"));
        note("redo." + why);
    }

    /** Сходинка з початку після смерті; відведений на неї час не вертається. */
    void over() {
        int left = s().getInt("left");
        Stage was = stage();
        redo("again");
        if (was.deadly && was.limit > 0 && stage() == was && m.contains("s")) s().putInt("left", Math.max(60, Math.min(left, was.limit)));
    }

    public void fail(String why) { Quests.fail(p, "k." + why); }

    /** Умову порушено: квест або лише сходинка з початку. */
    public void broken(String why) { if (stage().soft) redo(why); else fail(why); }

    // ── блоки ──────────────────────────────────────────────────────────────

    private ListTag put() { if (!m.contains("put")) m.put("put", new ListTag()); return m.getList("put", Tag.TAG_COMPOUND); }

    /** Ставить блок квесту; після сходинки на його місце вертається старий. */
    public void place(BlockPos at, BlockState b) {
        if (!placed(at)) {
            CompoundTag c = new CompoundTag();
            c.putLong("p", at.asLong());
            c.putString("d", l().dimension().location().toString());
            c.put("b", NbtUtils.writeBlockState(l().getBlockState(at)));
            put().add(c);
        }
        l().setBlock(at, b, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    public boolean placed(BlockPos at) {
        String dim = l().dimension().location().toString();
        for (Tag t : put()) if (((CompoundTag) t).getLong("p") == at.asLong() && ((CompoundTag) t).getString("d").equals(dim)) return true;
        return false;
    }

    /** Повертає світові старі блоки; ті, що поруч, розпадаються на очах. */
    void unplace(boolean won) {
        ListTag all = put();
        List<Look> gone = new ArrayList<>();
        String here = l().dimension().location().toString();
        for (Tag t : all) {
            CompoundTag c = (CompoundTag) t;
            BlockPos at = BlockPos.of(c.getLong("p"));
            if (!c.getString("d").equals(here) || !at.closerThan(p.blockPosition(), 48) || !l().isLoaded(at)) continue;
            BlockState b = l().getBlockState(at);
            if (!b.isAir() && !b.is(Rasy.MARK.get()) && b.getFluidState().isEmpty() && !b.equals(NbtUtils.readBlockState(l().holderLookup(Registries.BLOCK), c.getCompound("b")))) gone.add(Look.at(Look.LIFTED, at).n(Block.getId(b)).v(won ? 1 : 0, kin.index));
        }
        Collections.shuffle(gone);
        Look.show(p, gone.subList(0, Math.min(CRUMBLE, gone.size())));
        for (int i = all.size() - 1; i >= 0; i--) {
            CompoundTag c = all.getCompound(i);
            ServerLevel l = level(p, c.getString("d"));
            if (l == null) continue;
            BlockPos at = BlockPos.of(c.getLong("p"));
            if (l.getBlockEntity(at) instanceof net.minecraft.world.Container box) box.clearContent();
            l.setBlock(at, NbtUtils.readBlockState(l.holderLookup(Registries.BLOCK), c.getCompound("b")), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        m.remove("put");
    }

    /** Скільки блоків щонайбільше розпадається з малюнком. */
    private static final int CRUMBLE = 70;

    public static ServerLevel level(ServerPlayer p, String dim) { return p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dim))); }

    // ── істоти ─────────────────────────────────────────────────────────────

    /** Істота квесту поруч із місцем; health і damage 0 — як у грі. */
    public Mob spawn(String type, BlockPos at, double health, double damage, Component name) {
        Entity e = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type)).create(l());
        if (!(e instanceof Mob b)) return null;
        b.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, p.getRandom().nextFloat() * 360, 0);
        b.finalizeSpawn(l(), l().getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        Quests.own(b, p);
        if (trail.q <= 3) b.getPersistentData().putBoolean("rasy_help", true);          // II і III проходять і з друзями
        b.setPersistenceRequired();
        if (health > 0) { set(b, Attributes.MAX_HEALTH, health); b.setHealth(b.getMaxHealth()); }
        if (damage > 0) set(b, Attributes.ATTACK_DAMAGE, damage);
        if (name != null) { b.setCustomName(name); b.setCustomNameVisible(true); }
        for (EquipmentSlot s : EquipmentSlot.values()) b.setDropChance(s, 0);
        l().addFreshEntityWithPassengers(b);
        return b;
    }

    public static void set(LivingEntity b, net.minecraft.core.Holder<Attribute> a, double v) { AttributeInstance i = b.getAttribute(a); if (i != null) i.setBaseValue(v); }

    /** Ворог, який одразу йде на гравця. */
    public Mob foe(String type, double min, double max, double health, double damage, Component name) {
        Mob b = spawn(type, Site.near(l(), p.blockPosition(), min, max, p.getRandom()), health, damage, name);
        if (b != null) { b.setTarget(p); if (b.getAttribute(Attributes.FOLLOW_RANGE) != null) set(b, Attributes.FOLLOW_RANGE, 48); }
        return b;
    }

    /** Істота, що йде лише до цілі квесту: гравця не помічає, навіть коли той б'є. */
    static final String BOUND = "rasy_bound";

    public static void bind(Mob m) {
        m.getPersistentData().putBoolean(BOUND, true);
        m.goalSelector.removeAllGoals(g -> !(g instanceof net.minecraft.world.entity.ai.goal.FloatGoal));
        m.targetSelector.removeAllGoals(g -> true);
        m.setTarget(null);
        set(m, Attributes.KNOCKBACK_RESISTANCE, .5);
    }

    /** Предмет, що висить у повітрі, доки триває спроба. */
    public Display.ItemDisplay show(ItemStack i, Vec3 at, float scale) {
        Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(l());
        CompoundTag c = new CompoundTag();
        c.put("item", i.save(l().registryAccess()));
        c.putString("billboard", "vertical");
        c.put("transformation", com.mojang.math.Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, new com.mojang.math.Transformation(null, null, new org.joml.Vector3f(scale), null)).getOrThrow());
        d.load(c);
        d.moveTo(at.x, at.y, at.z, 0, 0);
        l().addFreshEntity(Quests.own(d, p));
        return d;
    }

    // ── інший світ ─────────────────────────────────────────────────────────

    /** Переносить у світ квесту й запам'ятовує, звідки. */
    public void leave(ServerLevel to, Vec3 at) {
        if (!m.contains("home")) {
            CompoundTag h = new CompoundTag();
            h.putString("d", l().dimension().location().toString());
            h.putDouble("x", p.getX()); h.putDouble("y", p.getY()); h.putDouble("z", p.getZ());
            m.put("home", h);
        }
        p.teleportTo(to, at.x, at.y, at.z, p.getYRot(), p.getXRot());
        p.resetFallDistance();
    }

    /** У світі квесту пам'ятає, де почалася сходинка; хто загинув і відродився вдома, вертається туди. */
    private void stay() {
        if (l().dimension().location().getNamespace().equals(Rasy.ID)) {
            CompoundTag t = new CompoundTag();
            t.putString("d", l().dimension().location().toString());
            t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ());
            m.put("there", t);
        } else if (m.contains("there")) {
            CompoundTag t = m.getCompound("there");
            ServerLevel to = level(p, t.getString("d"));
            if (to != null) leave(to, new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")));
        }
    }

    /** Повертає додому зі світу квесту. */
    void home() {
        if (!m.contains("home") || !l().dimension().location().getNamespace().equals(Rasy.ID)) return;
        CompoundTag h = m.getCompound("home");
        ServerLevel to = level(p, h.getString("d"));
        p.teleportTo(to == null ? p.server.overworld() : to, h.getDouble("x"), h.getDouble("y"), h.getDouble("z"), p.getYRot(), p.getXRot());
        p.resetFallDistance();
    }

    public List<Mob> mine(double range) { return l().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(range), e -> e.isAlive() && Quests.mine(e, p)); }

    /** Прибирає завантажених істот спроби. */
    void dismiss() {
        for (ServerLevel l : p.server.getAllLevels()) for (Entity e : l.getAllEntities()) if (e != null && Quests.mine(e, p) && e.getPersistentData().contains(Quests.TRY)) DOOMED.add(e);
        DOOMED.forEach(this::vanish);
        DOOMED.clear();
    }
    /** Прибирає істоту так, щоб вона розпалася на очах. */
    public void vanish(Entity e) { Quests.vanish(p, e); }
    private static final List<Entity> DOOMED = new ArrayList<>();

    public Entity entity(String key) { return s().hasUUID(key) ? l().getEntity(s().getUUID(key)) : null; }

    // ── речі й частинки ────────────────────────────────────────────────────

    public void give(ItemStack i) { if (!p.getInventory().add(i)) p.drop(i, false); }

    /** Реліквія квесту з власною назвою. */
    public ItemStack relic(String kind) {
        ItemStack i = new ItemStack(Rasy.RELICS.get(kind).get());
        i.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Rasy.t("relic." + kind).withStyle(s -> s.withItalic(false)));
        return i;
    }

    public boolean holds(String relic) { return Quests.has(p, Rasy.RELICS.get(relic).get()); }

    public void effect(net.minecraft.core.Holder<MobEffect> e, int seconds, int amp) { p.addEffect(new MobEffectInstance(e, seconds * 20, amp, false, false, true)); }

    public void puff(ParticleOptions o, Vec3 at, int n, double spread, double speed) { l().sendParticles(o, at.x, at.y, at.z, n, spread, spread, spread, speed); }

    /** Стовп частинок, який видно здалеку лише гравцеві. */
    public void beacon(ParticleOptions o, BlockPos at, int height) {
        for (int i = 0; i < height; i += 2) l().sendParticles(p, o, true, at.getX() + .5, at.getY() + 1 + i, at.getZ() + .5, 1, .05, .3, .05, 0);
    }

    /** Чи дивиться гравець на точку: в межах range і не далі як на slack блоків від лінії погляду. */
    public boolean aims(Vec3 at, double range, double slack) {
        Vec3 eye = p.getEyePosition(), to = at.subtract(eye);
        double along = to.dot(p.getLookAngle());
        return along > 0 && along < range && to.subtract(p.getLookAngle().scale(along)).length() < slack;
    }

    /** Скільки тактів минуло від запам'ятаного p.tickCount; після входу в гру лік починається знову, тоді «давно». */
    public static int since(ServerPlayer p, CompoundTag c, String k) { int d = p.tickCount - c.getInt(k); return !c.contains(k) || d < 0 ? 1000000 : d; }

    public static double far(ServerPlayer p, BlockPos at) { Vec3 v = Site.pos(p); return Math.hypot(at.getX() + .5 - v.x, at.getZ() + .5 - v.z); }

    static int whole(double v) { return Mth.floor(v); }

    /** Те саме для кожної істоти спроби поруч. */
    public void each(double range, Consumer<Mob> f) { mine(range).forEach(f); }
}
