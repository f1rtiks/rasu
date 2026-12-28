package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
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

        trail(1).add(0, new Marks(5, Marks.How.SKILL, STOMP.spell, HillTrials::mark, HillTrials::mark).drawn(HillTrials::tracks).done((r, i) -> Look.show(r.p, Look.at(Look.STOMPED, BlockPos.of(Marks.all(r).get(i).getLong("p"))))).spread(30, 55).oneByOne()
                .glow(ParticleTypes.HAPPY_VILLAGER).shown((r, i) -> { if (i >= 2) HillTrials.rotten(r, 4, 6); }).level().second(r -> Folks.hurry(r.p, STOMP.spell, 100))
                .allow((r, at) -> { if (r.mine(32).isEmpty()) return true; r.note("kill_first"); return false; }).rules(Rule.RACIAL_FISTS))
                .add(0, new HillTrials.Sister(0, 7));
        Trail bells = trail(2).from(Level.OVERWORLD);
        for (int i = 0; i < 2; i++) bells.add(2 * i, new HillTrials.Way()).add(2 * i, new HillTrials.Camp(i)).add(2 * i + 1, new HillTrials.Haul());
        bells.add(3, new HillTrials.Peal());
        trail(3).from(Level.OVERWORLD).add(0, new Reach(32, 200, "@mowziesmobs:umvuthana_grove", "minecraft:savanna"))
                .add(1, new HillTrials.Dance(0, 60, 32, 3)).add(2, new HillTrials.Dance(1, 75, 29, 4)).add(3, new HillTrials.Dance(2, 90, 27, 5));
        trail(4).add(0, new Slay(Foe.of("Вротнаута", "Візера", "mowziesmobs:ferrous_wroughtnaut", "minecraft:wither")).deadly())
                .add(1, new Slay(Foe.of("Кобольдіатора", "Вардена", "cataclysm:kobolediator", "minecraft:warden")).deadly())
                .add(2, new HillTrials.Rival().deadly().rules(Rule.FISTS));
        trail(5).add(0, new HillTrials.Climb(0)).add(1, new HillTrials.Climb(1)).add(2, new HillTrials.Climb(2)).add(3, new HillTrials.Climb(3))
                .add(4, new Duel(Foe.of("Незеритову потвору", "Вардена", "cataclysm:netherite_monstrosity", "minecraft:warden"), 0, 0, null).rules(Rule.keep("no_shield", p -> !p.isBlocking() && !(p.getOffhandItem().getItem() instanceof ShieldItem)), Rule.blow("melee", (p, s) -> s.isDirect() || Rule.RACIAL.blow().test(p, s))))
                .add(4, new HillTrials.Sister(1, 10));
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    public boolean uses(ServerPlayer p, int tier, ItemStack s) {
        if (!(s.getItem() instanceof ProjectileWeaponItem)) return true;
        Say.line(p, Rasy.t("chuhaister.bow").withStyle(net.minecraft.ChatFormatting.GRAY));
        return false;
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        int l = Quests.level(p, SHOULDERS);
        if (l > 0 && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_RESISTANCE)) e.setAmount(e.getAmount() * (1 - .15f - .05f * l));
    }

    /** Дерево падає: звідки, куди, яке завдовжки, який удар і на якому такті гравця ляже. */
    private record Fall(ServerLevel l, Vec3 at, Vec3 way, int top, float damage, int lands) {}
    private static final Map<UUID, Fall> FALLS = new HashMap<>();
    /** Скільки тактів дерево падає (як у сцени TIMBER), скільки притискає і раз на скільки секунд можна валити. */
    private static final int TIP = 23, PIN = 50, REST = 8;

    /** Лісоруб: від удару по стовбуру дерево цілим падає туди, куди дивиться Чугайстер. Стовп без листя чи садове листя не чіпає; присівши, рубають як завжди. */
    @Override
    public boolean punch(ServerPlayer p, int tier, BlockPos at, BlockState s) {
        if (Quests.level(p, LUMBER) == 0 || !s.is(BlockTags.LOGS) || p.isShiftKeyDown() || p.isCreative() || !p.mayBuild() || cooling(p, LUMBER) > 0) return false;
        ServerLevel l = p.serverLevel();
        Set<BlockPos> seen = new HashSet<>(Set.of(at)), crown = new LinkedHashSet<>();
        Deque<BlockPos> todo = new ArrayDeque<>(seen);
        List<BlockPos> logs = new ArrayList<>(todo);
        BlockState leaf = null;
        while (!todo.isEmpty() && logs.size() < 160) for (BlockPos n : BlockPos.betweenClosed(todo.peek().offset(-1, -1, -1), todo.poll().offset(1, 1, 1))) {
            BlockPos q = n.immutable();
            if (Math.abs(q.getX() - at.getX()) > 8 || Math.abs(q.getZ() - at.getZ()) > 8 || !seen.add(q)) continue;
            BlockState b = l.getBlockState(q);
            if (b.is(BlockTags.LOGS)) { logs.add(q); todo.add(q); }
            else if (leafy(b)) { crown.add(q); leaf = b; }
        }
        if (crown.size() < 5 || !l.mayInteract(p, at) || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(l, at, s, p)).isCanceled()) return false;
        int top = Mth.clamp(logs.stream().mapToInt(BlockPos::getY).max().orElse(at.getY()) - at.getY() + 1, 4, 24);
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot());
        Look.show(p, Look.at(Look.TIMBER, at).n(Block.getId(s)).v(top, Block.getId(leaf)).yaw(p.getYRot()));
        for (BlockPos q : logs) l.setBlock(q, l.getFluidState(q).createLegacyBlock(), 3);
        for (int i = 0; i < 3; i++) for (BlockPos q : List.copyOf(crown)) for (Direction d : Direction.values()) if (leafy(l.getBlockState(q.relative(d)))) crown.add(q.relative(d));
        for (BlockPos q : crown) if (BlockPos.betweenClosedStream(q.offset(-2, -2, -2), q.offset(2, 2, 2)).noneMatch(o -> l.getBlockState(o).is(BlockTags.LOGS))) l.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
        Block.popResource(l, at, new ItemStack(s.getBlock(), 1 + logs.size() / 12));                  // це удар, а не ферма: колод майже нема
        FALLS.put(p.getUUID(), new Fall(l, at.getBottomCenter(), way, top, Math.min(30, 6 + logs.size()), p.tickCount + TIP));
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        cool(p, LUMBER, REST);
        return true;
    }
    private static boolean leafy(BlockState b) { return b.is(BlockTags.LEAVES) && !b.getOptionalValue(LeavesBlock.PERSISTENT).orElse(false); }

    @Override
    public void tick(ServerPlayer p, int tier) {
        Fall f = FALLS.get(p.getUUID());
        if (f == null || p.tickCount < f.lands && f.lands - p.tickCount <= TIP) return;
        FALLS.remove(p.getUUID());
        if (f.l != p.level()) return;
        f.l.playSound(null, BlockPos.containing(f.at.add(f.way.scale(f.top * .5))), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1, .6f);
        for (LivingEntity e : f.l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(f.at, f.at.add(f.way.scale(f.top + 1))).inflate(4), e -> foe(p, e))) {
            Vec3 v = e.position().subtract(f.at);
            double along = v.dot(f.way), aside = Math.abs(v.x * f.way.z - v.z * f.way.x) - e.getBbWidth() / 2;
            if (along < 0 || along > f.top + 1 || aside > (along > f.top - 4 ? 2.6 : 1.3)) continue;       // крона ширша за стовбур
            e.hurt(f.l.damageSources().playerAttack(p), f.damage);
            e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PIN, 9, false, false));
            if (e instanceof Mob m) m.getNavigation().stop();
        }
    }

    private static boolean foe(ServerPlayer p, LivingEntity e) { return e != p && e.isAlive() && !e.isAlliedTo(p) && !(e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())); }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (!p.onGround()) { Quests.note(p, "stand"); return 0; }
        Look.show(p, Look.at(Look.THUMPED, p.position()));
        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, .8f, .6f);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10, 4, 10), e -> foe(p, e))) {
            Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.4);
            e.hurt(l.damageSources().playerAttack(p), 4 + 2 * level);
            e.push(d.x, .6, d.z);
            e.hurtMarked = true;
        }
        return new int[]{30, 24, 18}[level - 1];
    }
}
