package ua.rasy.folk.magic;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import ua.rasy.*;
import ua.rasy.folk.*;

import static ua.rasy.folk.magic.HillTrials.*;

/** Випробування Чорта: юшка й пекельний ярмарок, троє при свічках і Куций, гра в казани, корона піглінів і договір із Писарем пекла. */
final class DealTrials {
    /** Будь-яка юшка: Farmer's Delight або звичайна. */
    private static final TagKey<Item> SOUP = TagKey.create(Registries.ITEM, Rasy.id("soup"));
    /** Ролі для {@link Quests#GUISE}: чотири покупці, за ними троє при свічках. */
    static final int BUYER = 12, MAN = 16;
    /** Жести покупців і трьох. */
    static final int NOD = 1, REFUSE = 2, LAUGH = 3;

    private static int id(Item i) { return BuiltInRegistries.ITEM.getId(i); }

    /** Житель, що стоїть і дивиться на середину. */
    private static Mob stander(Run r, BlockPos at, Vec3 to, int role, String name) {
        Mob v = r.spawn("minecraft:villager", at, 40, 0, r.text(name));
        if (v == null) return null;
        v.getPersistentData().putInt(Quests.GUISE, role);
        v.setNoAi(true); v.setInvulnerable(true); v.setSilent(true);
        face(v, to(v, to));
        Look.show(r.p, Look.on(Look.GUISE, v).n(r.kin.index | role << 8));
        return v;
    }

    /** Стежить поглядом за гравцем, але шиї не викручує. */
    private static void watch(Run r, Mob m) { if (m.isNoAi()) m.setYHeadRot(m.yBodyRot + Mth.clamp(Mth.wrapDegrees((float) yaw(to(m, r.p.position())) - m.yBodyRot), -65, 65)); }

    // ── I. юшка ────────────────────────────────────────────────────────────

    private static BlockPos kettle(Run r) { return BlockPos.of(r.m.getLong("kettle")); }

    /** Казан над згаслим багаттям: його запалює Вогняний заряд. */
    static Marks fire(String spell) {
        return new Marks(1, Marks.How.SPELL, spell, HillTrials::mark, HillTrials::mark).spread(5, 9).glow(null)
                .drawn(r -> { var c = Marks.all(r).get(0); Look.show(r.p, Look.at(Look.KETTLE, BlockPos.of(c.getLong("p"))).v(c.getInt("lit") > 0 ? 1 : 0, 0)); })
                .done((r, i) -> { r.m.putLong("kettle", Marks.all(r).get(0).getLong("p")); Look.show(r.p, Look.at(Look.IGNITED, kettle(r))); r.sound(SoundEvents.FIRECHARGE_USE, .9f); });
    }

    /** Казан просить три речі, тоді юшку треба помішати в такт. Хто вже має готову, тисне нею по казану. */
    static final class Brew extends Stage {
        private static final int PERIOD = 32, NEAR = 6, STIRS = 4;
        private static final Item[] SHOWN = {Items.RED_MUSHROOM, Items.CARROT, Items.BEEF};
        private static final List<Predicate<ItemStack>> WANT = List.of(
                s -> s.is(Tags.Items.MUSHROOMS) || s.is(Items.CRIMSON_FUNGUS) || s.is(Items.WARPED_FUNGUS),
                s -> s.is(Tags.Items.FOODS_VEGETABLE) || s.is(Tags.Items.CROPS_CARROT) || s.is(Tags.Items.CROPS_POTATO) || s.is(Tags.Items.CROPS_BEETROOT),
                s -> s.is(Tags.Items.FOODS_RAW_MEAT) || s.is(Tags.Items.FOODS_COOKED_MEAT) || s.is(Tags.Items.FOODS_RAW_FISH) || s.is(Tags.Items.FOODS_COOKED_FISH));

        @Override protected void begin(Run r) { r.place(kettle(r), mark()); show(r); }

        private static void show(Run r) {
            int n = r.s().getInt("n");
            Look.show(r.p, Look.at(Look.KETTLE, kettle(r)).v(1, .1 + n / 7.0 * .9).n(n < 3 ? id(SHOWN[n]) : 0));
        }
        @Override protected void second(Run r) { show(r); }

        @Override
        protected void tick(Run r) {
            if (r.s().getInt("n") < 3) return;
            int t = r.s().getInt("t") + 1;
            r.s().putInt("t", t);
            if (r.p.distanceToSqr(kettle(r).getCenter()) < 36) { Say.beat(r.p, r.text("stir"), t % PERIOD / (double) PERIOD); if (t % PERIOD == PERIOD / 2) r.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), .8f); }
        }

        @Override
        protected boolean click(Run r, BlockPos at, ItemStack held) {
            if (!at.equals(kettle(r))) return false;
            int n = r.s().getInt("n");
            if (held.is(SOUP)) { done(r, false); return true; }
            if (n < 3) {
                if (!WANT.get(n).test(held)) { r.note("wrong_item"); r.bar(r.text("add" + n)); return true; }
                Look.show(r.p, Look.from(Look.DROPPED, r.p.getEyePosition().add(0, -.4, 0), at.getCenter().add(0, .7, 0)).n(id(held.getItem())));
                if (!r.p.isCreative()) held.shrink(1);
                r.sound(SoundEvents.GENERIC_SPLASH, 1.3f);
            } else {
                int off = Math.abs(r.s().getInt("t") % PERIOD - PERIOD / 2);
                boolean ok = off <= NEAR;
                if (r.s().getInt("last") == r.s().getInt("t") / PERIOD + 1) return true;             // один помах на такт
                r.s().putInt("last", r.s().getInt("t") / PERIOD + 1);
                Look.show(r.p, Look.at(Look.SPLASHED, at).v(ok ? 1 : 0, 0));
                r.sound(ok ? SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE : SoundEvents.FIRE_EXTINGUISH, ok ? 1.2f : 1);
                if (!ok) { r.bar(r.text("spilt")); r.s().putInt("n", Math.max(3, n - 1)); show(r); return true; }
            }
            r.s().putInt("n", n + 1);
            show(r);
            if (n + 1 >= 3 + STIRS) done(r, true);
            return true;
        }

        private static void done(Run r, boolean give) {
            Look.show(r.p, Look.at(Look.SPLASHED, kettle(r)).v(1, 1));
            r.sound(SoundEvents.PLAYER_LEVELUP, 1.4f);
            if (give) r.give(new ItemStack(Items.MUSHROOM_STEW));
            r.next();
        }

        @Override protected BlockPos goal(Run r) { return kettle(r); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3 + STIRS; }
        @Override protected Component hint(Run r) { int n = r.s().getInt("n"); return r.text(n < 3 ? "add" + n : "h1"); }
    }

    /** Ярмарок: юшка → кирка → книга → смарагд. Хитрун бере книгу, підсовує підробку й тікає; наздожени й відбери. */
    static final class Traders extends Stage {
        private static final Item[] GIVES = {Items.STONE_PICKAXE, Items.BOOK, Items.EMERALD};
        private static final int FLEE = 25, HITS = 3;

        @Override
        protected void begin(Run r) {
            List<Integer> who = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(who, new Random(r.p.getRandom().nextLong()));
            Vec3 c = r.p.position();
            double turn = Math.toRadians(r.p.getYRot());
            for (int j = 0; j < 4; j++) {                                    // ятки півколом перед гравцем
                int i = who.get(j);
                double a = turn + (j - 1.5) * .72;
                BlockPos at = Site.near(r.l(), BlockPos.containing(c.add(-Math.sin(a) * 7, 0, Math.cos(a) * 7)), 0, 1.4, r.p.getRandom());
                Mob v = stander(r, at, c, BUYER + i, "want." + Math.min(i, 2));
                if (v == null) continue;
                v.getPersistentData().putInt("rasy_want", i);                // 3 — хитрун: просить те саме, що писар
                r.s().putUUID("who" + i, v.getUUID());
                r.s().putLong("at" + i, at.asLong()); r.s().putFloat("yaw" + i, v.yBodyRot);
            }
            show(r);
        }

        private static void show(Run r) {
            List<Look> all = new ArrayList<>();
            for (int i = 0; i < 4; i++) if (r.s().contains("at" + i)) all.add(Look.at(Look.STALL, BlockPos.of(r.s().getLong("at" + i))).yaw(r.s().getFloat("yaw" + i)).n(i));
            for (Mob m : r.mine(48)) {
                if (!m.getPersistentData().contains("rasy_want") || !m.isNoAi()) continue;
                int i = m.getPersistentData().getInt("rasy_want");
                all.add(Look.on(Look.CLOUD, m).n(i == 0 ? id(Items.MUSHROOM_STEW) : id(GIVES[Math.min(i, 2) - 1])).v(i == 3 ? 1 : 0, 0));
                watch(r, m);
            }
            Look.show(r.p, all);
        }

        @Override
        protected void second(Run r) {
            show(r);
            if (!r.s().contains("flee")) return;
            int left = r.s().getInt("flee") - 1;
            r.s().putInt("flee", left);
            if (left <= 0 || !(r.entity("who3") instanceof Mob m) || m.distanceTo(r.p) > 48) { r.give(new ItemStack(Items.MUSHROOM_STEW)); r.redo("escaped"); }
        }

        /** Хитрун петляє від гравця; мить стоїть і регоче, тоді навтьоки. */
        @Override
        protected void tick(Run r) {
            if (!r.s().contains("flee") || !(r.entity("who3") instanceof Mob m)) return;
            int t = r.s().getInt("t") + 1;
            r.s().putInt("t", t);
            if (t < 34) return;
            if (t == 34) { m.setNoAi(false); m.setInvulnerable(false); Run.bind(m); Run.set(m, Attributes.MOVEMENT_SPEED, .5); r.say("runs"); }
            if (t % 8 == 2) {
                Vec3 away = to(m, r.p.position()).scale(-1), side = new Vec3(-away.z, 0, away.x).scale(Math.sin(t * .05) * .9);
                BlockPos at = Site.near(r.l(), BlockPos.containing(m.position().add(away.add(side).normalize().scale(9))), 0, 3, r.p.getRandom());
                m.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, .72);
            }
            if (t % 14 == 0) { Look.show(r.p, Look.at(Look.COINED, m.position())); noise(r, m.position(), SoundEvents.CHAIN_STEP, 1, 1.6); }
        }

        @Override
        protected void dealt(Run r, LivingEntity to, DamageSource src, float amount) {
            if (!r.s().contains("flee") || r.entity("who3") != to) return;
            to.setHealth(to.getMaxHealth());
            int n = r.s().getInt("hits") + 1;
            r.s().putInt("hits", n);
            Look.show(r.p, Look.at(Look.COINED, to.position()).n(1));
            if (n < HITS) { r.bar(r.text("hit", n, HITS)); return; }
            r.s().remove("flee");
            r.p.getInventory().clearOrCountMatchingItems(Traders::fake, -1, r.p.inventoryMenu.getCraftSlots());
            r.give(new ItemStack(Items.BOOK));
            r.say("caught");
            r.sound(SoundEvents.VILLAGER_YES, .7f);
            r.vanish(to);
        }

        static boolean fake(ItemStack s) { return s.has(DataComponents.LORE) && s.get(DataComponents.LORE).lines().stream().anyMatch(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals("rasy.fake")); }

        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            if (!(e instanceof Mob m) || !e.getPersistentData().contains("rasy_want")) return false;
            if (r.s().contains("flee")) return true;
            int want = e.getPersistentData().getInt("rasy_want"), n = r.s().getInt("n");
            boolean ok = want == 0 ? held.is(SOUP) : held.is(GIVES[Math.min(want, 2) - 1]) && !fake(held);
            ItemStack back = new ItemStack(GIVES[Math.min(want, 2)]);
            if (!ok) {
                r.note(fake(held) ? "fake_item" : "wrong_item");
                Say.talk(r.p, e.getDisplayName(), r.text(want == 3 ? "sly" : "offers", back.getHoverName()));
                r.sound(SoundEvents.VILLAGER_NO, 1);
                act(r, m, REFUSE);
                return true;
            }
            if (want == 3) back.set(DataComponents.LORE, new ItemLore(List.of(Rasy.t("fake"))));
            Look trade = Look.on(Look.TRADE, e).at(r.p.position());
            Look.show(r.p, trade.n(id(held.getItem())), trade.v(1, 0).n(id(back.getItem())));
            held.shrink(1);
            r.sound(SoundEvents.VILLAGER_YES, 1);
            r.give(back);
            act(r, m, want == 3 ? LAUGH : NOD);
            if (want == 2) { r.next(); return true; }
            if (want == 3) { r.s().putInt("flee", FLEE); r.s().putInt("t", 0); r.s().putInt("hits", 0); noise(r, m.position(), SoundEvents.WITCH_CELEBRATE, 1.4, 1.5); return true; }
            r.s().putInt("n", Math.max(n, want + 1));
            return true;
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected BlockPos goal(Run r) { return r.s().contains("flee") && r.entity("who3") != null ? r.entity("who3").blockPosition() : null; }
        @Override protected Component hint(Run r) { return r.text(r.s().contains("flee") ? "chase" : "h2"); }
        @Override protected void end(Run r) { r.each(64, r::vanish); }
    }

    // ── II. троє при свічках ───────────────────────────────────────────────

    /** Кожен із трьох просить дрібницю; після неї каже своє слово про сусіда. */
    static final class Errands extends Stage {
        private static final Item[] WANT = {Items.BREAD, Items.WHITE_WOOL, Items.COAL, Items.APPLE, Items.EGG, Items.STICK, Items.LEATHER, Items.CLAY_BALL};

        @Override
        protected void begin(Run r) {
            r.m.putInt("liar", r.p.getRandom().nextInt(3));
            for (int i = 0; i < 3; i++) { int w; do w = r.p.getRandom().nextInt(WANT.length); while (i > 0 && w == r.s().getInt("w0") || i > 1 && w == r.s().getInt("w1")); r.s().putInt("w" + i, w); }
            r.s().putLong("c", near(r, 5, 7).asLong());
        }

        @Override
        protected void second(Run r) {
            BlockPos c = BlockPos.of(r.s().getLong("c"));
            if (r.p.distanceToSqr(c.getCenter()) > 48 * 48) return;
            for (int i = 0; i < 3; i++) if (r.entity("v" + i) == null) {
                double a = i * 2.094 + .5;
                Mob v = stander(r, Site.near(r.l(), c.offset((int) Math.round(Math.cos(a) * 3.4), 0, (int) Math.round(Math.sin(a) * 3.4)), 0, 1, r.p.getRandom()), c.getBottomCenter(), MAN + i, "man." + i);
                if (v == null) return;
                v.getPersistentData().putInt("rasy_man", i);
                r.s().putUUID("v" + i, v.getUUID());
            }
            talk(r, i -> r.s().getBoolean("ok" + i) ? word(r, i) : id(WANT[r.s().getInt("w" + i)]) << 3, -1);
        }

        /** Слова кожного висять над ним, поки поруч той, хто слухає. */
        static void talk(Run r, IntUnaryOperator say, int aimed) {
            Look.tell(r.p, men(r).map(m -> {
                int i = m.getPersistentData().getInt("rasy_man");
                watch(r, m);
                return Look.on(Look.SAY, m).n(say.applyAsInt(i)).v(i == aimed ? 1 : 0, 0);
            }).toList());
        }
        static java.util.stream.Stream<Mob> men(Run r) { return r.mine(48).stream().filter(m -> m.getPersistentData().contains("rasy_man")); }

        /** Про кого каже і чи звинувачує: два біти на ім'я, третій на брехню. */
        static int word(Run r, int i) {
            int liar = r.m.getInt("liar"), about = (i + 1) % 3;
            return about | ((about == liar) != (i == liar) ? 4 : 0);
        }

        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            if (!(e instanceof Mob m) || !e.getPersistentData().contains("rasy_man")) return false;
            int i = e.getPersistentData().getInt("rasy_man");
            if (r.s().getBoolean("ok" + i)) { clue(r, i); return true; }
            Item w = WANT[r.s().getInt("w" + i)];
            if (!held.is(w)) { Say.talk(r.p, e.getDisplayName(), r.text("wants", new ItemStack(w).getHoverName())); act(r, m, REFUSE); return true; }
            Look.show(r.p, Look.on(Look.TRADE, e).at(r.p.position()).n(id(w)));
            held.shrink(1);
            r.s().putBoolean("ok" + i, true);
            r.sound(SoundEvents.VILLAGER_YES, 1);
            act(r, m, NOD);
            clue(r, i);
            if (have(r) == 3) r.next();
            return true;
        }

        /** Правдомовець каже правду про сусіда, брехун навпаки; брехун один, тож підказок вистачає. */
        static void clue(Run r, int i) { Say.talk(r.p, List.of(voice(r, i))); }
        static Say.Voice voice(Run r, int i) {
            int about = word(r, i) & 3;
            boolean lies = (word(r, i) & 4) != 0;
            return new Say.Voice(r.text("man." + i), r.text(lies ? "cloud_lies" : "cloud_honest", r.text("man." + about)));
        }

        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
        @Override protected int have(Run r) { int n = 0; for (int i = 0; i < 3; i++) if (r.s().getBoolean("ok" + i)) n++; return n; }
        @Override protected int need(Run r) { return 3; }
    }

    static final class Liar extends Stage {
        @Override protected void begin(Run r) { Say.talk(r.p, List.of(Errands.voice(r, 0), Errands.voice(r, 1), Errands.voice(r, 2))); }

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
            Look.show(r.p, Errands.men(r).filter(m -> !right || m.getPersistentData().getInt("rasy_man") == n).map(m -> Look.at(Look.HORNS, m.position()).yaw(m.yBodyRot).n(right ? 1 : 0)).toList());
            if (right) {
                r.s().putInt("won", 4);
                Errands.men(r).forEach(m -> { if (m.getPersistentData().getInt("rasy_man") == n) { r.m.putLong("den", m.blockPosition().asLong()); act(r, m, LAUGH); } });
                return;
            }
            Errands.men(r).forEach(m -> act(r, m, LAUGH));
            r.p.giveExperienceLevels(-5);
            r.note("chort.wrong_man");
            r.sound(SoundEvents.VILLAGER_NO, .8f);
        }
        @Override protected void end(Run r) { r.each(64, r::vanish); }
    }

    /**
     * Брехун скидає людську подобу. Прийоми: жар віялом, удар рогами по прямій (заведи його в стіну, і він сам себе оглушить) і двійники:
     * четверо однакових людей довкола, та лише за справжнім лежить рогата тінь. Удар по двійнику обпікає, по справжньому — оглушує.
     */
    static final class Kutsyi extends Duel {
        static final int FAN = 1, BUTT = 2, VANISH = 3, DAZED = 4;
        private static final int FLY = 16, DAZE = 80, MASKED = 150;

        Kutsyi() {
            super(Foe.of("", "", "minecraft:husk"), 80, 5, "kutsyi");
            dress((r, m) -> {
                m.goalSelector.removeAllGoals(g -> !(g instanceof FloatGoal));
                m.targetSelector.removeAllGoals(g -> true);
                Run.set(m, Attributes.KNOCKBACK_RESISTANCE, .8);
                Run.set(m, Attributes.MOVEMENT_SPEED, .3);
                m.setSilent(true);
                if (r.m.contains("den") && BlockPos.of(r.m.getLong("den")).closerThan(r.p.blockPosition(), 24)) { Vec3 at = BlockPos.of(r.m.getLong("den")).getBottomCenter(); m.teleportTo(at.x, at.y, at.z); }
                Look.show(r.p, Look.at(Look.POOFED, m.position()).n(1));
                r.say("unmasked");
                show(r);
            });
            each((r, m) -> show(r));
        }

        /** n: 0 сам, 1..3 — у подобі одного з трьох; восьмий біт — рогата тінь. */
        private static void show(Run r) {
            int mask = r.s().getInt("mask");
            List<Look> all = new ArrayList<>();
            for (Mob m : r.mine(64)) {
                boolean twin = m.getPersistentData().contains("rasy_twin");
                all.add(Look.on(Look.KUTSYI, m).n(mask == 0 && !twin ? 0 : r.m.getInt("liar") + 1 | (twin ? 0 : 8)).v(r.s().getInt("held") > 0 && !twin ? 1 : 0, 0));
            }
            Look.show(r.p, all);
        }
        private static void rest(CompoundTag s) { s.putInt("move", 0); s.putInt("t", 0); }

        private static void daze(Run r, Mob m) {
            r.s().putInt("held", DAZE);
            rest(r.s());
            m.getNavigation().stop();
            act(r, m, DAZED);
            r.say("dazed");
            noise(r, m.position(), SoundEvents.ANVIL_LAND, .7, 1.5);
            show(r);
        }

        /** Двійники лопають димом. */
        private static void unmask(Run r, Mob m) {
            r.s().putInt("mask", 0);
            m.setNoAi(false);
            for (Mob o : r.mine(64)) if (o.getPersistentData().contains("rasy_twin")) { Look.show(r.p, Look.at(Look.POOFED, o.position())); o.discard(); }
            Look.show(r.p, Look.at(Look.POOFED, m.position()).n(1));
        }

        private static void mask(Run r, Mob m) {
            CompoundTag s = r.s();
            s.putInt("mask", MASKED);
            int real = r.p.getRandom().nextInt(4);
            double turn = r.p.getRandom().nextDouble() * 6.283;
            for (int i = 0; i < 4; i++) {
                double a = turn + i * 1.571;
                Vec3 at = Site.near(r.l(), BlockPos.containing(r.p.getX() + Math.cos(a) * 5, r.p.getY(), r.p.getZ() + Math.sin(a) * 5), 0, 1.2, r.p.getRandom()).getBottomCenter();
                Mob o = i == real ? m : r.spawn("minecraft:husk", BlockPos.containing(at), 100, 0, r.text("man." + r.m.getInt("liar")));
                if (o == null) continue;
                if (i == real) o.teleportTo(at.x, at.y, at.z); else o.getPersistentData().putBoolean("rasy_twin", true);
                o.setNoAi(true); o.setSilent(true);
                face(o, to(o, r.p.position()));
                Look.show(r.p, Look.at(Look.POOFED, at));
            }
            r.say("twins");
            noise(r, r.p.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4, .9);
            show(r);
        }

        /** Жар летить від того, хто кинув, у точку; за FLY тактів падає. */
        private static void coal(Run r, Mob from, Vec3 at) {
            if (!r.s().contains("coals")) r.s().put("coals", new ListTag());
            CompoundTag c = new CompoundTag();
            c.putDouble("x", at.x); c.putDouble("y", at.y); c.putDouble("z", at.z); c.putInt("n", FLY);
            r.s().getList("coals", Tag.TAG_COMPOUND).add(c);
            Look.show(r.p, Look.from(Look.SPEWED, from.position().add(0, 1.5, 0), at).n(FLY | 256));
        }
        private static void coals(Run r, Mob m) {
            ListTag all = r.s().getList("coals", Tag.TAG_COMPOUND);
            for (int i = all.size() - 1; i >= 0; i--) {
                CompoundTag c = all.getCompound(i);
                int n = c.getInt("n") - 1;
                c.putInt("n", n);
                if (n > 0) continue;
                all.remove(i);
                Vec3 at = new Vec3(c.getDouble("x"), c.getDouble("y"), c.getDouble("z"));
                noise(r, at, SoundEvents.FIRECHARGE_USE, .8, 1.2);
                if (r.p.position().distanceTo(at) < 1.8) strike(r, m, 5, .35, .25);
            }
        }

        @Override
        protected void dealt(Run r, LivingEntity to, DamageSource src, float amount) {
            CompoundTag s = r.s();
            if (!(foe(r) instanceof Mob m) || !m.isAlive()) return;
            if (to.getPersistentData().contains("rasy_twin")) {                                 // не той: спалахує в обличчя
                Look.show(r.p, Look.at(Look.POOFED, to.position()).n(2));
                noise(r, to.position(), SoundEvents.GENERIC_EXPLODE.value(), .7, 1.6);
                strike(r, m, 4, .5, .3);
                to.discard();
                r.bar(r.text("twin"));
                return;
            }
            if (to != m) return;
            if (s.getInt("mask") > 0) { unmask(r, m); daze(r, m); return; }
            if (s.getInt("held") <= 0) to.heal(amount * .4f);
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!(foe(r) instanceof Mob m) || !m.isAlive()) return;
            coals(r, m);
            int held = s.getInt("held"), mask = s.getInt("mask");
            if (held > 0) { s.putInt("held", held - 1); m.getNavigation().stop(); m.setDeltaMovement(0, Math.min(0, m.getDeltaMovement().y), 0); if (held == 1) show(r); return; }
            if (mask > 0) {
                s.putInt("mask", mask - 1);
                for (Mob o : r.mine(32)) if (mask % 5 == 0) face(o, to(o, r.p.position()));
                if (mask == 1) {                                                                 // не вгадав: усі разом кидають жар
                    for (Mob o : r.mine(32)) coal(r, o, r.p.position().add((r.p.getRandom().nextDouble() - .5) * 3, 0, (r.p.getRandom().nextDouble() - .5) * 3));
                    unmask(r, m); rest(s); show(r);
                }
                return;
            }
            int t = s.getInt("t") + 1, move = s.getInt("move");
            boolean wild = m.getHealth() < m.getMaxHealth() * .5;
            double far = m.distanceTo(r.p);
            s.putInt("t", t);
            if (move == 0) {
                // крутиться довкола гравця, зблизька дряпає
                if (t % 9 == 1) { double a = Math.atan2(m.getZ() - r.p.getZ(), m.getX() - r.p.getX()) + .8, d = t % 40 > 26 ? 1 : 4.5; m.getNavigation().moveTo(r.p.getX() + Math.cos(a) * d, r.p.getY(), r.p.getZ() + Math.sin(a) * d, 1.15); }
                if (far < 1.9 && Run.since(r.p, s, "claw") > 22) { s.putInt("claw", r.p.tickCount); m.swing(net.minecraft.world.InteractionHand.MAIN_HAND); strike(r, m, 4, .3, .1); }
                if (t < (wild ? 34 : 50)) return;
                int c = s.getInt("count");
                move = c % 3 == 2 ? VANISH : c % 3 == 0 ? FAN : BUTT;
                s.putInt("count", c + 1); s.putInt("move", move); s.putInt("t", 0);
                m.getNavigation().stop();
                act(r, m, move);
                noise(r, m.position(), move == VANISH ? SoundEvents.WITCH_CELEBRATE : SoundEvents.GOAT_SCREAMING_PREPARE_RAM, 1.3, 1.3);
                return;
            }
            m.getNavigation().stop();
            switch (move) {
                case FAN -> {
                    if (t < 14) face(m, to(m, r.p.position()));
                    if (t == 14) {
                        Vec3 way = to(m, r.p.position());
                        double d = Math.max(4, far);
                        for (int i = wild ? -2 : -1; i <= (wild ? 2 : 1); i++) coal(r, m, m.position().add(way.yRot(i * .42f).scale(d)));
                        noise(r, m.position(), SoundEvents.BLAZE_SHOOT, 1, 1.3);
                    }
                    if (t >= 30) rest(s);
                }
                case BUTT -> {
                    if (t < 9) { face(m, to(m, r.p.position())); s.putFloat("aim", m.yBodyRot); }
                    if (t == 9) Look.show(r.p, Look.at(Look.RAMMED, m.position()).yaw(s.getFloat("aim")).v(10, 0).n(7));
                    Vec3 way = Vec3.directionFromRotation(0, s.getFloat("aim"));
                    if (t >= 16 && t < 28) {
                        m.setDeltaMovement(way.x * .85, m.getDeltaMovement().y, way.z * .85); m.hasImpulse = true; m.hurtMarked = true; face(m, way);
                        if (t > 18 && m.horizontalCollision) { r.bar(r.text("wall")); daze(r, m); return; }
                        if (far < 1.7 && !s.getBoolean("rammed")) { s.putBoolean("rammed", true); strike(r, m, 8, 1.1, .45); }
                    }
                    if (t >= 38) { s.remove("rammed"); rest(s); }
                }
                default -> { if (t == 10) { rest(s); mask(r, m); } }
            }
        }

        @Override protected Component hint(Run r) { return r.text(r.s().getInt("mask") > 0 ? "shadow" : r.s().getInt("held") > 0 ? "beat" : "h2"); }
    }

    // ── III. казани ────────────────────────────────────────────────────────

    /** Три казани: дух ховає вогник під одним і міняє їх місцями. Другий раунд додає коло всіх трьох, третій — удавані обміни. */
    static final class Shells extends Stage {
        private static final int SHOW = 40, SWAPS = 7, SHAM = 1, ROUND = 2;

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
            for (int i = 0; i < 3; i++) { BlockPos at = f.relative(d.getClockWise(), (i - 1) * 2); r.s().putLong("p" + i, at.asLong()); r.place(at, mark()); }
            r.s().putFloat("yaw", d.toYRot());
            r.s().putInt("ball", r.p.getRandom().nextInt(3));
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            int t = s.getInt("t") + 1, ball = s.getInt("ball"), win = s.getInt("n"), len = 18 - 4 * win;
            s.putInt("t", t);
            if (t == 1 || t % 10 == 0 && t <= SHOW) look(r, t < SHOW ? ball + 1 : 0, t / (double) SHOW);
            if (t < SHOW) return;
            int k = (t - SHOW) / len, q = (t - SHOW) % len;
            if (k >= SWAPS + 2 * win) return;
            if (q == 0) {
                var rnd = r.p.getRandom();
                int a = rnd.nextInt(3), b = (a + 1 + rnd.nextInt(2)) % 3, trick = win == 2 && rnd.nextInt(4) == 0 ? SHAM : win > 0 && rnd.nextInt(3) == 0 ? ROUND : 0;
                s.putInt("a", a); s.putInt("b", b); s.putInt("trick", trick);
                Look.show(r.p, base(r, Look.SWAP).n(a | b << 2 | trick << 4).v(len / 20.0, 0));
                r.sound(SoundEvents.CHAIN_STEP, 1);
            }
            if (q != len - 1) return;
            int a = s.getInt("a"), b = s.getInt("b");
            if (s.getInt("trick") == ROUND) s.putInt("ball", (ball + 1) % 3);
            else if (s.getInt("trick") == 0) { if (ball == a) s.putInt("ball", b); else if (ball == b) s.putInt("ball", a); }
        }

        private static Look base(Run r, int kind) { return Look.at(kind, BlockPos.of(r.s().getLong("p1"))).yaw(r.s().getFloat("yaw")); }
        private static void look(Run r, int fire, double k) { Look.show(r.p, base(r, Look.POTS).n(fire).v(k, ready(r) ? 1 : 0)); }

        private static boolean ready(Run r) { int win = r.s().getInt("n"); return r.s().getInt("t") >= SHOW + (SWAPS + 2 * win) * (18 - 4 * win); }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            for (int i = 0; i < 3; i++) if (r.s().getLong("p" + i) == b.asLong()) {
                if (!ready(r)) { r.note("wait"); return true; }
                Look open = Look.at(Look.OPEN, b).n(i);
                if (i != r.s().getInt("ball")) {
                    Look.show(r.p, open);
                    ItemStack s = r.p.getMainHandItem();
                    if (s.getItem() instanceof SwordItem) { s.shrink(1); r.sound(SoundEvents.ITEM_BREAK, .8f); }
                    r.fail("soul_lost");
                    return true;
                }
                Look.show(r.p, open.v(1, 0));
                int n = r.s().getInt("n") + 1;
                r.s().putInt("n", n); r.s().putInt("t", -46);                                // дух дметься, тоді починає знову
                r.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1 + .2f * n);
                if (n < 3) r.say("round" + n); else r.next();
                return true;
            }
            return false;
        }

        @Override
        protected void second(Run r) {
            if (r.s().getInt("t") > SHOW || r.s().getInt("t") < 1) look(r, 0, 1);
            // хто сховав меч чи пішов, програв
            if (!(r.p.getMainHandItem().getItem() instanceof SwordItem)) { r.bar(r.text("hold").withStyle(net.minecraft.ChatFormatting.RED)); if (r.s().getInt("away") > 10) r.fail("no_stake"); r.s().putInt("away", r.s().getInt("away") + 1); }
            else r.s().remove("away");
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected Component hint(Run r) { return r.text(ready(r) ? "pick" : "h0"); }
    }

    // ── IV. корона ─────────────────────────────────────────────────────────

    /** П'єдестал із короною. Помітили — її повертають на місце. */
    static Marks crown() {
        return new Marks(1, Marks.How.CLICK, "", HillTrials::mark, HillTrials::mark).spread(6, 30).glow(null)
                .drawn(r -> Marks.all(r).stream().filter(c -> c.getInt("lit") == 0).forEach(c -> Look.show(r.p, Look.at(Look.CROWN, BlockPos.of(c.getLong("p"))))))
                .done((r, i) -> { Look.show(r.p, Look.at(Look.ALARM, BlockPos.of(Marks.all(r).get(i).getLong("p")))); r.say("alarm"); });
    }

    /** Утеча з короною. Вартові женуться пішки; кинуте золото спиняє їх: б'ються за нього, доки не поділять. */
    static final class Heist extends Carry {
        private static final int BUSY = 120;

        Heist() {
            super("crown", 1000);
            each(Heist::chase);
            ambush(150, (r, n) -> { for (int i = 0; i < 1 + n / 2; i++) guard(r); });
        }

        static Mob guard(Run r) {
            Mob m = r.foe("minecraft:vindicator", 10, 16, 30, 6, r.text("guard"));
            if (m != null) { m.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); Run.set(m, Attributes.MOVEMENT_SPEED, .33); }
            return m;
        }
        private static List<Mob> guards(Run r) { return r.mine(60).stream().filter(m -> m.getType() == EntityType.VINDICATOR).toList(); }

        private static void chase(Run r) {
            List<Mob> all = guards(r);
            double far = all.stream().mapToDouble(m -> m.distanceTo(r.p)).min().orElse(32);
            Look.show(r.p, Look.on(Look.CROWNED, r.p).v(Math.max(0, 1 - far / 32), 0));
            for (Mob m : all) if (m.distanceTo(r.p) > 50) r.vanish(m);
            if (!all.isEmpty() && !r.m.getBoolean("told")) { r.m.putBoolean("told", true); r.say("gold"); }
        }

        private static boolean gold(ItemStack s) { return s.is(Tags.Items.INGOTS_GOLD) || s.is(Tags.Items.NUGGETS_GOLD) || s.is(Tags.Items.STORAGE_BLOCKS_GOLD) || s.is(Tags.Items.RAW_MATERIALS_GOLD); }

        @Override
        protected void tick(Run r) {
            if (r.p.tickCount % 4 != 0) return;
            List<Mob> all = guards(r);
            if (all.isEmpty()) return;
            List<ItemEntity> loot = r.l().getEntitiesOfClass(ItemEntity.class, r.p.getBoundingBox().inflate(32), i -> i.isAlive() && gold(i.getItem()));
            for (Mob m : all) {
                CompoundTag d = m.getPersistentData();
                int busy = d.getInt("busy");
                if (busy > 0) {
                    d.putInt("busy", busy - 4);
                    m.getNavigation().stop(); m.setTarget(null);
                    if (busy % 80 == 0) act(r, m, 1);
                    if (busy <= 4 && !r.p.isCreative()) m.setTarget(r.p);
                    continue;
                }
                ItemEntity i = loot.stream().filter(e -> e.isAlive() && e.distanceTo(m) < 11).min(Comparator.comparingDouble(e -> e.distanceToSqr(m))).orElse(null);
                if (i == null) continue;
                m.setTarget(null);
                m.getNavigation().moveTo(i, 1.2);
                if (i.distanceTo(m) > 2) continue;
                i.getItem().shrink(1);
                if (i.getItem().isEmpty()) i.discard();
                Look.show(r.p, Look.at(Look.COINED, m.position()).n(1));
                noise(r, m.position(), SoundEvents.PIGLIN_CELEBRATE, 1.3, .8);
                for (Mob o : all) if (o.distanceTo(m) < 5) {
                    o.getPersistentData().putInt("busy", BUSY); act(r, o, 1); o.getNavigation().stop();
                    Vec3 out = o == m ? Vec3.ZERO : HillTrials.to(m, o.position()).scale(.45);            // обступають золото колом
                    o.setDeltaMovement(out.x, .15, out.z); o.hasImpulse = true; if (o != m) face(o, out.scale(-1));
                }
            }
        }

        @Override protected void end(Run r) { super.end(r); r.each(64, m -> { if (m.isAlive()) r.vanish(m); }); }
    }

    // ── V. договір ─────────────────────────────────────────────────────────

    /** Сувій із п'ятьма печатками: торкнувся печатки — узяв прокляття. Те саме можна обрати на картці договору. */
    static final class Deal extends Quiz {
        @Override protected boolean roams(Run r) { return false; }
        Deal() { super("deal", 3, 5); }

        static int mask(Run r) { int n = 0; for (int i = 0; i < 5; i++) if (r.m.getBoolean("curse" + i)) n |= 1 << i; return n; }
        private static Direction way(Run r) { return Direction.from2DDataValue(r.s().getInt("way")); }
        private static BlockPos slot(Run r, int i) { return BlockPos.of(r.s().getLong("slab")).above().relative(way(r).getCounterClockWise(), 2 - i); }
        static Vec3 sign(Run r, int i) { return slot(r, i).getCenter().add(0, .4, 0).subtract(Vec3.atLowerCornerOf(way(r).getNormal()).scale(.4)); }
        private static void show(Run r) {
            Direction d = way(r);
            BlockPos at = BlockPos.of(r.s().getLong("slab"));
            Look.show(r.p, Look.at(Look.SLAB, at).yaw(d.toYRot()).n(mask(r)), Look.at(Look.CLERK, at.relative(d.getClockWise(), 4).getBottomCenter()).yaw(d.getOpposite().toYRot() + 25).v(Run.since(r.p, r.s(), "sealed") < 40 ? 1 : 0, 0));
        }

        @Override
        protected void begin(Run r) {
            Direction d = r.p.getDirection();
            BlockPos c = r.p.blockPosition().relative(d, 4), f = Site.floor(r.l(), c.getX(), c.getY(), c.getZ(), 6);
            r.s().putInt("way", d.get2DDataValue());
            r.s().putLong("slab", (f == null ? c : f).asLong());
            for (int i = 0; i < 5; i++) if (Site.free(r.l(), slot(r, i))) r.place(slot(r, i), mark());
            r.l().playSound(null, c, SoundEvents.DEEPSLATE_PLACE, SoundSource.BLOCKS, 2, .5f);
            show(r);
            super.begin(r);
        }

        /** Прокляття взято: печатка летить на гравця, Писар занотовує. */
        static void took(Run r, int i) {
            r.m.putBoolean("curse" + i, true);
            r.s().putInt("sealed", r.p.tickCount);
            Look.show(r.p, Look.on(Look.BRAND, r.p).n(i).at(sign(r, i)));
            show(r);
        }

        @Override protected void second(Run r) { super.second(r); show(r); }
        @Override protected boolean click(Run r, BlockPos at, ItemStack held) { for (int i = 0; i < 5; i++) if (at.equals(slot(r, i))) { answer(r, i); return true; } return false; }
        @Override protected void end(Run r) { if (Integer.bitCount(mask(r)) >= 3) Look.show(r.p, Look.at(Look.SIGN, BlockPos.of(r.s().getLong("slab"))).yaw(way(r).toYRot()).n(mask(r))); }
        @Override protected Component hint(Run r) { return r.text("h0"); }
    }

    /** Обидва володарі впали: Писар приходить по душу, та договір виконано, і папір згорає в його руках. */
    static final class Settle extends Stage {
        private static final int SECONDS = 11;
        private static final int[] WHEN = {1, 4, 8};

        @Override protected void begin(Run r) { r.s().putLong("at", near(r, 4, 6).asLong()); show(r); }
        private static void show(Run r) {
            Vec3 at = BlockPos.of(r.s().getLong("at")).getBottomCenter();
            if (!r.s().contains("turn")) r.s().putDouble("turn", yaw(r.p.position().subtract(at)));
            Look.show(r.p, Look.at(Look.CLERK, at).yaw(r.s().getDouble("turn")).n(1).age(r.s().getInt("n") * 20));
        }

        @Override
        protected void second(Run r) {
            int n = r.s().getInt("n") + 1;
            r.s().putInt("n", n);
            for (int i = 0; i < 3; i++) if (n == WHEN[i]) Say.talk(r.p, r.text("clerk"), r.text("settle" + i));
            if (n >= SECONDS) r.next(); else show(r);
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return SECONDS; }
    }

    private DealTrials() {}
}
