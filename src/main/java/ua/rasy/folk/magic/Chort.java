package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Чорт: хитрун із Незеру. */
public final class Chort extends Folk {
    public static final Chort KIN = new Chort();
    public final Skill BOLT = spell("BOLT", 1, "firebolt"), TONGUE = skill("TONGUE", 2, 3), OWN = skill("OWN", 2, 1), DASH = spell("DASH", 3, "burning_dash"), PROOF = skill("PROOF", 3, 1),
            SLOW = spell("SLOW", 4, "slow"), USURER = skill("USURER", 4, 3), DEAL = action("DEAL", 5, 3), GATE = action("GATE", 5, 3);
    /** Будь-яка юшка: Farmer's Delight або звичайна. */
    static final TagKey<Item> SOUP = TagKey.create(Registries.ITEM, Rasy.id("soup"));

    private static BlockState fire(boolean lit) { return Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit); }

    private Chort() {
        super(6, "chort");
        flaw("deal", "generic.max_health", ADD, p -> on(p, DEAL), -10);
        flaw("curse", "generic.max_health", AttributeCurse.OP, p -> curse(p, 0), -.5);

        trail(1)
                .add(0, new Marks(1, Marks.How.SPELL, BOLT.spell, () -> fire(false), () -> fire(true)).spread(5, 9).glow(ParticleTypes.FLAME))
                .add(1, new Need(1, r -> r.p.getInventory().contains(SOUP)))
                .add(2, new Traders());
        trail(2).from(Level.OVERWORLD).add(0, new Errands()).add(1, new Liar());
        trail(3).add(0, new Shells());
        trail(4).from(Level.NETHER)
                .add(0, new Reach(48, 150, "@minecraft:bastion_remnant").peaceful())
                .add(1, new Marks(1, Marks.How.CLICK, "", () -> Blocks.GOLD_BLOCK.defaultBlockState(), () -> Blocks.AIR.defaultBlockState()).spread(6, 30).glow(ParticleTypes.WAX_ON)
                        .drawn(r -> Marks.all(r).stream().filter(c -> c.getInt("lit") == 0).forEach(c -> Look.show(r.p, Look.at(Look.CROWN, BlockPos.of(c.getLong("p")).above()))))
                        .done((r, i) -> Look.show(r.p, Look.at(Look.ALARM, BlockPos.of(Marks.all(r).get(i).getLong("p"))))).second(Chort::alarm).soft().peaceful())
                .add(2, new Carry("crown", 1000).each(Chort::chase).ambush(150, (r, n) -> Hold.foes(r, 1 + n / 2, "minecraft:piglin_brute")).peaceful().deadly());
        trail(5).add(0, new Deal().any((r, i) -> { r.m.putBoolean("curse" + i, true); Look.show(r.p, Look.on(Look.BRAND, r.p).n(i).at(Deal.sign(r, i))); }))
                .add(1, new Slay(Foe.of("Ігніса", "Візера", "cataclysm:ignis", "minecraft:wither"), Foe.of("Тироса", "Вардена", "irons_spellbooks:fire_boss", "minecraft:warden")) {
                    @Override protected void second(Run r) {
                        Look.show(r.p, Look.on(Look.BRANDS, r.p).n(Deal.mask(r)));
                        if (curse(r.p, 1)) for (EquipmentSlot s : EquipmentSlot.values()) if (s.isArmor() && r.p.getItemBySlot(s).getItem() instanceof ArmorItem) { ItemStack a = r.p.getItemBySlot(s); r.p.setItemSlot(s, ItemStack.EMPTY); r.give(a); }
                        if (curse(r.p, 3)) r.effect(MobEffects.DARKNESS, 4, 0);
                        if (curse(r.p, 4)) r.effect(MobEffects.MOVEMENT_SLOWDOWN, 3, 1);
                    }
                    @Override protected boolean heals(Run r) { return !curse(r.p, 2); }
                }.deadly());
    }

    private static final class AttributeCurse { static final net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation OP = net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL; }

    /** Чи діє прокляття з «Договору»: 0 пів здоров'я, 1 без броні, 2 без лікування, 3 темрява, 4 повільність. */
    private static boolean curse(ServerPlayer p, int i) { var t = Quests.data(p).getCompound("t"); return Quests.data(p).getBoolean("active") && t.getInt("q") == 5 && t.getInt("at") == 1 && t.getBoolean("curse" + i); }

    // ── навички й вади ─────────────────────────────────────────────────────

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive() || p.isSpectator()) return;
        if (p.isInWaterRainOrBubble() && !p.isCreative()) {
            if (tier < MAX_TIER) { p.hurt(p.damageSources().source(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR), 1); p.displayClientMessage(Rasy.t("chort.water").withStyle(net.minecraft.ChatFormatting.RED), true); }
            else p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false, true));
        }
        int tongue = Quests.level(p, TONGUE);
        if (tongue > 0 && !p.level().getEntitiesOfClass(AbstractVillager.class, p.getBoundingBox().inflate(8)).isEmpty())
            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 100, tongue - 1, false, false, true));
        if (Quests.level(p, PROOF) > 0 && p.isOnFire()) p.clearFire();
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        boolean water = e.getSource().is(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR) && p.isInWaterRainOrBubble();
        if (e.getSource().is(DamageTypeTags.IS_FIRE) && !water && Quests.level(p, PROOF) > 0) e.setCanceled(true);
        else if (Rule.school(e.getSource(), "holy")) e.setAmount(e.getAmount() * 2);
    }

    @Override public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) { if (on(p, DEAL)) e.setAmount(e.getAmount() * 2); }

    @Override public boolean spared(ServerPlayer p, int tier, LivingEntity by) { return by instanceof AbstractPiglin && Quests.level(p, OWN) > 0; }

    @Override
    public void drops(ServerPlayer p, int tier, LivingDropsEvent e) {
        int l = Quests.level(p, USURER);
        if (l == 0 || e.getEntity() instanceof net.minecraft.world.entity.player.Player) return;
        for (ItemEntity i : List.copyOf(e.getDrops())) if (i.getItem().getMaxStackSize() > 1 && p.getRandom().nextFloat() < .1f + .1f * l) e.getDrops().add(new ItemEntity(i.level(), i.getX(), i.getY(), i.getZ(), i.getItem().copyWithCount(1)));
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == DEAL) {
            run(p, DEAL, 60);
            l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY(.5), p.getZ(), 80, .5, .9, .5, .05);
            l.playSound(null, p.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, .7f, 1.4f);
            return new int[]{300, 240, 180}[level - 1];
        }
        if (flame(l, p.blockPosition(), 3) == null) { Quests.note(p, "chort.no_fire"); return 0; }
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        for (int d = 6; d <= 32 + 32 * level; d += 2) {
            BlockPos c = BlockPos.containing(eye.add(look.scale(d)));
            BlockPos f = l.isLoaded(c) ? flame(l, c, 3) : null;
            BlockPos to = f == null ? null : Site.floor(l, f.getX(), f.getY(), f.getZ(), 0) != null ? f : Site.near(l, f, 1, 3, p.getRandom());
            if (to == null || to.closerToCenterThan(p.position(), 5)) continue;
            l.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY(.5), p.getZ(), 60, .4, .8, .4, .05);
            p.teleportTo(to.getX() + .5, to.getY() + .1, to.getZ() + .5);
            l.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY(.5), p.getZ(), 60, .4, .8, .4, .05);
            l.playSound(null, to, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1, .8f);
            return 26 - 6 * level;
        }
        Quests.note(p, "chort.no_target");
        return 0;
    }

    /** Вогонь, лава, багаття, свічка чи смолоскип неподалік. */
    private static BlockPos flame(ServerLevel l, BlockPos c, int r) {
        for (BlockPos at : BlockPos.withinManhattan(c, r, r, r)) {
            BlockState b = l.getBlockState(at);
            if (b.is(BlockTags.FIRE) || b.is(Blocks.LAVA) || b.is(BlockTags.CAMPFIRES) && b.getValue(CampfireBlock.LIT) || b.is(Blocks.TORCH) || b.is(Blocks.MAGMA_BLOCK)) return at.immutable();
        }
        return null;
    }

    // ── квести ─────────────────────────────────────────────────────────────

    private static void alarm(Run r) {
        for (Mob m : r.l().getEntitiesOfClass(Mob.class, r.p.getBoundingBox().inflate(24), m -> m instanceof AbstractPiglin && m.getTarget() == r.p)) { Look.show(r.p, Look.at(Look.ALARM, m.position())); m.setTarget(null); r.broken("alarm"); return; }
        eyes(r);
    }

    /** Око над кожним пігліном поблизу: спить, шукає, бачить. Показуємо лише тому, хто краде. */
    private static void eyes(Run r) {
        Look.tell(r.p, r.l().getEntitiesOfClass(Mob.class, r.p.getBoundingBox().inflate(32), m -> m instanceof AbstractPiglin).stream()
                .map(m -> Look.on(Look.GAZER, m).n(m.getTarget() == r.p ? 2 : m.distanceTo(r.p) < 12 && m.hasLineOfSight(r.p) ? 1 : 0)).toList());
    }

    private static void chase(Run r) {
        double far = r.mine(32).stream().mapToDouble(m -> m.distanceTo(r.p)).min().orElse(32);
        Look.show(r.p, Look.on(Look.CROWNED, r.p).v(1 - far / 32, 0));
        eyes(r);
    }

    /** V. Кам'яна плита з п'ятьма знаками: торкнувся знака — узяв прокляття. Написи в чаті лишаються як підказка. */
    private static final class Deal extends Quiz {
        Deal() { super("deal", 3, 5); }

        static int mask(Run r) { int n = 0; for (int i = 0; i < 5; i++) if (r.m.getBoolean("curse" + i)) n |= 1 << i; return n; }
        private static Direction way(Run r) { return Direction.from2DDataValue(r.s().getInt("way")); }
        private static BlockPos slot(Run r, int i) { return BlockPos.of(r.s().getLong("slab")).above().relative(way(r).getCounterClockWise(), 2 - i); }
        static Vec3 sign(Run r, int i) { return slot(r, i).getCenter().subtract(Vec3.atLowerCornerOf(way(r).getNormal()).scale(.4)); }
        private static Look look(Run r, int kind) { return Look.at(kind, BlockPos.of(r.s().getLong("slab"))).yaw(way(r).toYRot()).n(mask(r)); }

        @Override
        protected void begin(Run r) {
            Direction d = r.p.getDirection();
            BlockPos c = r.p.blockPosition().relative(d, 4), f = Site.floor(r.l(), c.getX(), c.getY(), c.getZ(), 6);
            r.s().putInt("way", d.get2DDataValue());
            r.s().putLong("slab", (f == null ? c : f).asLong());
            for (int i = 0; i < 5; i++) if (Site.free(r.l(), slot(r, i))) r.place(slot(r, i), Rasy.MARK.get().defaultBlockState());
            r.l().playSound(null, c, SoundEvents.DEEPSLATE_PLACE, SoundSource.BLOCKS, 2, .5f);
            Look.show(r.p, look(r, Look.SLAB));
            super.begin(r);
        }

        @Override protected void second(Run r) { super.second(r); Look.show(r.p, look(r, Look.SLAB)); }
        @Override protected boolean click(Run r, BlockPos at, ItemStack held) { for (int i = 0; i < 5; i++) if (at.equals(slot(r, i))) { answer(r, i); return true; } return false; }
        @Override protected void end(Run r) { if (Integer.bitCount(mask(r)) >= 3) Look.show(r.p, look(r, Look.SIGN)); }
        @Override protected Component hint(Run r) { return r.text("h0"); }
    }

    private static Mob villager(Run r, BlockPos at, String name) {
        Mob v = r.spawn("minecraft:villager", at, 0, 0, name == null ? null : r.text(name));
        if (v != null) { v.setNoAi(true); v.setInvulnerable(true); }
        return v;
    }

    /** I. Ланцюжок обмінів: юшка → кирка → книга → смарагд. Один із покупців дає підробку. */
    private static final class Traders extends Stage {
        private static final Item[] GIVES = {Items.STONE_PICKAXE, Items.BOOK, Items.EMERALD};

        @Override
        protected void begin(Run r) {
            List<Integer> who = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(who, new Random(r.p.getRandom().nextLong()));
            for (int i : who) {
                Mob v = villager(r, Site.near(r.l(), r.p.blockPosition(), 3, 7, r.p.getRandom()), "want." + Math.min(i, 2));
                if (v == null) continue;
                v.getPersistentData().putInt("rasy_want", i);        // 3 — той, хто підсовує підробку: просить те саме, що третій
            }
        }

        @Override
        protected void second(Run r) {
            Look.tell(r.p, r.mine(48).stream().filter(m -> m.getPersistentData().contains("rasy_want")).map(m -> {
                int i = m.getPersistentData().getInt("rasy_want");
                return Look.on(Look.CLOUD, m).n(net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(i == 0 ? Items.MUSHROOM_STEW : GIVES[Math.min(i, 2) - 1])).v(i == 3 ? 1 : 0, 0);
            }).toList());
        }

        private static boolean fake(ItemStack s) { return s.has(DataComponents.LORE) && s.get(DataComponents.LORE).lines().stream().anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals("rasy.fake")); }

        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            int want = e.getPersistentData().getInt("rasy_want"), n = r.s().getInt("n");
            boolean ok = want == 0 ? held.is(SOUP) : held.is(GIVES[Math.min(want, 2) - 1]) && !fake(held);
            ItemStack back = new ItemStack(GIVES[Math.min(want, 2)]);
            if (want == 3) back.set(DataComponents.LORE, new ItemLore(List.of(Rasy.t("fake"))));
            if (!ok) {          // показує, що дасть натомість: підробку видно з опису
                r.note(fake(held) ? "fake_item" : "wrong_item");
                r.p.sendSystemMessage(r.text("offers", e.getDisplayName(), back.getDisplayName()).withStyle(net.minecraft.ChatFormatting.AQUA));
                r.sound(SoundEvents.VILLAGER_NO, 1);
                return true;
            }
            Look trade = Look.on(Look.TRADE, e).at(r.p.position());
            Look.show(r.p, trade.n(net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(held.getItem())), trade.v(1, 0).n(net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(back.getItem())));
            held.shrink(1);
            r.sound(SoundEvents.VILLAGER_YES, 1);
            r.give(back);
            if (want == 2) { r.next(); return true; }
            r.s().putInt("n", want == 3 ? 0 : Math.max(n, want + 1));
            if (want == 3) r.note("fake_item");          // книги вже немає: міняй від юшки
            return true;
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected void end(Run r) { r.each(64, Entity::discard); }
    }

    /** II. Кожен із трьох просить дрібницю; після неї каже свою підказку. */
    private static final class Errands extends Stage {
        private static final Item[] WANT = {Items.BREAD, Items.WHITE_WOOL, Items.COAL, Items.APPLE, Items.EGG, Items.STICK, Items.LEATHER, Items.CLAY_BALL};

        @Override
        protected void begin(Run r) {
            r.m.putInt("liar", r.p.getRandom().nextInt(3));
            BlockPos c = r.p.blockPosition();
            for (int i = 0; i < 3; i++) { int w; do w = r.p.getRandom().nextInt(WANT.length); while (i > 0 && w == r.s().getInt("w0") || i > 1 && w == r.s().getInt("w1")); r.s().putInt("w" + i, w); }
            r.s().putLong("c", c.asLong());
        }

        @Override
        protected void second(Run r) {
            if (r.p.distanceToSqr(BlockPos.of(r.s().getLong("c")).getCenter()) > 48 * 48) return;
            for (int i = 0; i < 3; i++) if (r.entity("v" + i) == null) {
                Mob v = villager(r, Site.near(r.l(), BlockPos.of(r.s().getLong("c")), 3, 6, r.p.getRandom()), "man." + i);
                if (v == null) return;
                v.getPersistentData().putInt("rasy_man", i);
                r.s().putUUID("v" + i, v.getUUID());
            }
            talk(r, i -> r.s().getBoolean("ok" + i) ? word(r, i) : net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(WANT[r.s().getInt("w" + i)]) << 3, -1);
        }

        /** Слова кожного висять над ним, поки поруч той, хто слухає. */
        static void talk(Run r, java.util.function.IntUnaryOperator say, int aimed) {
            Look.tell(r.p, r.mine(48).stream().filter(m -> m.getPersistentData().contains("rasy_man")).map(m -> {
                int i = m.getPersistentData().getInt("rasy_man");
                return Look.on(Look.SAY, m).n(say.applyAsInt(i)).v(i == aimed ? 1 : 0, 0);
            }).toList());
        }

        /** Про кого каже і чи звинувачує: два біти на ім'я, третій на брехню. */
        static int word(Run r, int i) {
            int liar = r.m.getInt("liar"), about = (i + 1) % 3;
            return about | ((about == liar) != (i == liar) ? 4 : 0);
        }

        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            int i = e.getPersistentData().getInt("rasy_man");
            if (r.s().getBoolean("ok" + i)) { clue(r, i); return true; }
            Item w = WANT[r.s().getInt("w" + i)];
            if (!held.is(w)) { r.p.sendSystemMessage(r.text("asks", e.getDisplayName(), new ItemStack(w).getHoverName()).withStyle(net.minecraft.ChatFormatting.AQUA)); return true; }
            held.shrink(1);
            r.s().putBoolean("ok" + i, true);
            r.sound(SoundEvents.VILLAGER_YES, 1);
            clue(r, i);
            if (have(r) == 3) r.next();
            return true;
        }

        /** Правдомовець каже правду про сусіда, брехун навпаки; брехун один, тож підказок вистачає. */
        static void clue(Run r, int i) {
            int about = word(r, i) & 3;
            boolean lies = (word(r, i) & 4) != 0;
            r.p.sendSystemMessage(r.text(lies ? "says_lies" : "says_honest", r.text("man." + i), r.text("man." + about)).withStyle(net.minecraft.ChatFormatting.GOLD));
        }

        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
        @Override protected int have(Run r) { int n = 0; for (int i = 0; i < 3; i++) if (r.s().getBoolean("ok" + i)) n++; return n; }
        @Override protected int need(Run r) { return 3; }
    }

    private static final class Liar extends Stage {
        @Override
        protected void begin(Run r) {
            for (int i = 0; i < 3; i++) {
                int n = i;
                Errands.clue(r, i);
                r.p.sendSystemMessage(Component.literal("  ▶ ").append(r.text("accuse", r.text("man." + i))).withStyle(s -> s.withColor(net.minecraft.ChatFormatting.RED)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/rasa answer " + n))));
            }
        }

        @Override protected void second(Run r) {
            if (r.s().contains("won")) { r.s().putInt("won", r.s().getInt("won") - 1); if (r.s().getInt("won") <= 0) r.next(); return; }
            if (r.p.tickCount / 20 % 60 == 0) begin(r);
            Errands.talk(r, i -> Errands.word(r, i), r.s().contains("aim") ? r.s().getInt("aim") : -1);
        }

        /** Перший дотик нахиляє свічку до того, на кого думаєш; другий звинувачує. */
        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            if (!e.getPersistentData().contains("rasy_man")) return false;
            int i = e.getPersistentData().getInt("rasy_man");
            if (r.s().contains("aim") && r.s().getInt("aim") == i) { answer(r, i); return true; }
            r.s().putInt("aim", i);
            r.sound(SoundEvents.FLINTANDSTEEL_USE, 1.4f);
            Errands.talk(r, n -> Errands.word(r, n), i);
            r.bar(r.text("sure", r.text("man." + i)).withStyle(net.minecraft.ChatFormatting.GOLD));
            return true;
        }

        @Override
        protected void answer(Run r, int n) {
            if (n > 2 || r.s().contains("won")) return;
            boolean right = n == r.m.getInt("liar");
            r.s().remove("aim");
            Look.show(r.p, r.mine(48).stream().filter(m -> m.getPersistentData().contains("rasy_man") && (!right || m.getPersistentData().getInt("rasy_man") == n))
                    .map(m -> Look.at(Look.HORNS, m.position()).yaw(((LivingEntity) m).yBodyRot).n(right ? 1 : 0)).toList());
            if (right) { r.s().putInt("won", 4); return; }
            r.p.giveExperienceLevels(-5);
            r.note("chort.wrong_man");
            r.sound(SoundEvents.VILLAGER_NO, .8f);
        }
        @Override protected void end(Run r) { r.each(64, Entity::discard); }
    }

    /** III. Три казани: дух ховає вогник під одним і міняє їх місцями. */
    private static final class Shells extends Stage {
        private static final int SHOW = 40, SWAPS = 7;

        @Override
        protected void begin(Run r) {
            ItemStack s = r.p.getMainHandItem();
            var e = r.l().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            if (!(s.getItem() instanceof SwordItem) || s.getEnchantmentLevel(e.getHolderOrThrow(Enchantments.SHARPNESS)) < 5 || s.getEnchantmentLevel(e.getHolderOrThrow(Enchantments.LOOTING)) < 3
                    || s.getEnchantmentLevel(e.getHolderOrThrow(Enchantments.FIRE_ASPECT)) < 2) { r.fail("no_stake"); return; }
            Direction d = r.p.getDirection();
            BlockPos c = r.p.blockPosition().relative(d, 4);
            BlockPos f = Site.floor(r.l(), c.getX(), c.getY(), c.getZ(), 6);
            if (f == null) f = c;
            for (int i = 0; i < 3; i++) { BlockPos at = f.relative(d.getClockWise(), (i - 1) * 2); r.s().putLong("p" + i, at.asLong()); r.place(at, Rasy.MARK.get().defaultBlockState()); }
            r.s().putFloat("yaw", d.toYRot());
            r.s().putInt("ball", r.p.getRandom().nextInt(3));
        }

        private static Vec3 at(Run r, int i) { return BlockPos.of(r.s().getLong("p" + i)).getCenter().add(0, .7, 0); }

        @Override
        protected void tick(Run r) {
            int t = r.s().getInt("t") + 1, ball = r.s().getInt("ball"), win = r.s().getInt("n"), len = 18 - 4 * win;
            r.s().putInt("t", t);
            if (t == 1 || t % 10 == 0 && t <= SHOW) look(r, t < SHOW ? ball + 1 : 0, t / (double) SHOW);
            if (t < SHOW) return;
            int k = (t - SHOW) / len, q = (t - SHOW) % len;
            if (k >= SWAPS + 2 * win) return;
            if (q == 0) { int a = r.p.getRandom().nextInt(3), b = (a + 1 + r.p.getRandom().nextInt(2)) % 3; r.s().putInt("a", a); r.s().putInt("b", b); r.s().putBoolean("sham", win == 2 && r.p.getRandom().nextInt(4) == 0);
                Look.show(r.p, base(r, Look.SWAP).n(a | b << 2 | (r.s().getBoolean("sham") ? 16 : 0)).v(len / 20.0, 0)); r.sound(SoundEvents.CHAIN_STEP, 1); }
            int a = r.s().getInt("a"), b = r.s().getInt("b");
            if (q == len - 1 && !r.s().getBoolean("sham")) { if (ball == a) r.s().putInt("ball", b); else if (ball == b) r.s().putInt("ball", a); }
        }

        private static Look base(Run r, int kind) { return Look.at(kind, BlockPos.of(r.s().getLong("p1"))).yaw(r.s().getFloat("yaw")); }
        private static void look(Run r, int fire, double k) { Look.show(r.p, base(r, Look.POTS).n(fire).v(k, 0)); }

        private static boolean ready(Run r) { int win = r.s().getInt("n"); return r.s().getInt("t") >= SHOW + (SWAPS + 2 * win) * (18 - 4 * win); }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            for (int i = 0; i < 3; i++) if (r.s().getLong("p" + i) == b.asLong()) {
                if (!ready(r)) { r.note("wait"); return true; }
                if (i != r.s().getInt("ball")) {
                    Look.show(r.p, Look.at(Look.OPEN, b));
                    ItemStack s = r.p.getMainHandItem();
                    if (s.getItem() instanceof SwordItem) { s.shrink(1); r.sound(SoundEvents.ITEM_BREAK, .8f); }
                    r.fail("soul_lost");
                    return true;
                }
                Look.show(r.p, Look.at(Look.OPEN, b).v(1, 0));
                int n = r.s().getInt("n") + 1;
                r.s().putInt("n", n); r.s().putInt("t", 0);
                r.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1 + .2f * n);
                if (n >= 3) r.next();
                return true;
            }
            return false;
        }

        @Override
        protected void second(Run r) {
            if (r.s().getInt("t") > SHOW) look(r, 0, 1);
            // хто сховав меч чи пішов, програв
            if (!(r.p.getMainHandItem().getItem() instanceof SwordItem)) { r.bar(r.text("hold").withStyle(net.minecraft.ChatFormatting.RED)); if (r.s().getInt("away") > 10) r.fail("no_stake"); r.s().putInt("away", r.s().getInt("away") + 1); }
            else r.s().remove("away");
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected Component hint(Run r) { return r.text(ready(r) ? "pick" : "h0"); }
    }
}
