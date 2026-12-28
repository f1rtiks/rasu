package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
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

        trail(1).add(0, new Marks(5, Marks.How.SKILL, STOMP.spell, HillTrials::mark, HillTrials::mark).drawn(HillTrials::tracks).done((r, i) -> Look.show(r.p, Look.at(Look.STOMPED, BlockPos.of(Marks.all(r).get(i).getLong("p"))))).spread(30, 55).oneByOne()
                .glow(ParticleTypes.HAPPY_VILLAGER).shown((r, i) -> { if (i >= 2) HillTrials.rotten(r, 4); })
                .allow((r, at) -> { if (r.mine(32).isEmpty()) return true; r.note("kill_first"); return false; }).rules(Rule.RACIAL))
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

    /** Лісоруб: дерево падає ціле. Зруб будинку без листя не чіпає; присівши, рубають по одному блоку. */
    @Override
    public void broke(ServerPlayer p, int tier, BlockPos at, BlockState s) {
        if (Quests.level(p, LUMBER) == 0 || !s.is(BlockTags.LOGS) || p.isShiftKeyDown() || p.isCreative()) return;
        ServerLevel l = p.serverLevel();
        Set<BlockPos> seen = new HashSet<>(Set.of(at));
        Deque<BlockPos> todo = new ArrayDeque<>(seen);
        List<BlockPos> logs = new ArrayList<>();
        int leaves = 0;
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState();
        while (!todo.isEmpty() && logs.size() < 160) for (BlockPos n : BlockPos.betweenClosed(todo.peek().offset(-1, -1, -1), todo.poll().offset(1, 1, 1))) {
            BlockPos q = n.immutable();
            if (Math.abs(q.getX() - at.getX()) > 8 || Math.abs(q.getZ() - at.getZ()) > 8 || !seen.add(q)) continue;
            BlockState b = l.getBlockState(q);
            if (b.is(BlockTags.LOGS)) { logs.add(q); todo.add(q); }
            else if (b.is(BlockTags.LEAVES) && !b.getOptionalValue(LeavesBlock.PERSISTENT).orElse(false)) { leaves++; leaf = b; }
        }
        if (leaves < 5) return;
        // клієнт валить намальоване дерево, а світ одразу лишається без колод
        int top = logs.stream().mapToInt(BlockPos::getY).max().orElse(at.getY()) - at.getY() + 1;
        Look.show(p, Look.at(Look.TIMBER, at).n(Block.getId(s)).v(top, Block.getId(leaf)).yaw(p.getYRot()));
        for (BlockPos q : logs) { Block.dropResources(l.getBlockState(q), l, q, null, p, p.getMainHandItem()); l.setBlock(q, l.getFluidState(q).createLegacyBlock(), 3); }
        p.getMainHandItem().hurtAndBreak(Math.max(1, logs.size() / 4), p, EquipmentSlot.MAINHAND);
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (!p.onGround()) { Quests.note(p, "stand"); return 0; }
        Look.show(p, Look.at(Look.THUMPED, p.position()));
        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, .8f, .6f);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10, 4, 10), e -> e != p && e.isAlive() && !e.isAlliedTo(p) && !(e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())))) {
            Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.4);
            e.hurt(l.damageSources().playerAttack(p), 4 + 2 * level);
            e.push(d.x, .6, d.z);
            e.hurtMarked = true;
        }
        return new int[]{30, 24, 18}[level - 1];
    }
}
