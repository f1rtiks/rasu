package ua.rasy.folk.magic;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;
import ua.rasy.folk.*;

import static ua.rasy.folk.magic.HillTrials.*;

/** Випробування Морозника: табір паливод, Сніжинка, хурделиця із завійницями, вогняні джерела з Жароваром і вінець зими. */
final class FrostTrials {
    // ── I. табір паливод ───────────────────────────────────────────────────

    /** П'ять багать мають замерзнути разом. Паливода йде до згаслого й роздмухує його знову; хто стоїть біля вогню, той тане. */
    static final class Fires extends Marks {
        /** Прийом паливоди. */
        static final int FAN = 1;
        /** За скільки тактів багаття оживає, скільки всього паливод і наскільки близько вже пече. */
        private static final int BLOW = 90, KEEPERS = 2, SPARE = 2;
        static final double HEAT = 5.5;

        Fires(String spell) {
            super(5, How.SPELL, spell, HillTrials::mark, HillTrials::mark);
            away(20).spread(4, 10);
            glow(null).drawn(Fires::show);
            done(Moroznyk::freeze);
        }

        private static List<CompoundTag> fires(Run r) { return Marks.all(r); }
        private static BlockPos at(CompoundTag c) { return BlockPos.of(c.getLong("p")); }
        private static boolean frozen(CompoundTag c) { return c.getInt("lit") > 0; }

        private static void show(Run r) {
            List<Look> all = new ArrayList<>(fires(r).stream().map(c -> Look.at(Look.FROST, at(c)).v(frozen(c) ? 1 : 0, 0)).toList());
            for (int i = 0; i < 2; i++) if (r.s().contains("chum" + i)) all.add(Look.at(Look.CHUM, BlockPos.of(r.s().getLong("chum" + i))).yaw(yaw(BlockPos.of(r.s().getLong("mid")).getCenter().subtract(BlockPos.of(r.s().getLong("chum" + i)).getCenter()))));
            Look.show(r.p, all);
        }

        @Override
        protected void begin(Run r) {
            super.begin(r);
            if (!r.s().contains("mid")) return;
            BlockPos mid = BlockPos.of(r.s().getLong("mid"));
            for (int i = 0; i < 2; i++) r.s().putLong("chum" + i, Site.near(r.l(), mid, 9, 13, r.p.getRandom()).asLong());
            for (int i = 0; i < KEEPERS; i++) keeper(r);
            for (int i = 0; i < 2; i++) { Mob m = r.spawn("minecraft:pillager", Site.near(r.l(), mid, 2, 6, r.p.getRandom()), 0, 0, null); if (m != null && !r.p.isCreative()) m.setTarget(r.p); }
            show(r);
        }

        private static void keeper(Run r) {
            Mob m = r.spawn("minecraft:vindicator", Site.near(r.l(), BlockPos.of(r.s().getLong("chum" + r.p.getRandom().nextInt(2))), 1, 3, r.p.getRandom()), 26, 0, r.text("stoker"));
            if (m != null) Run.bind(m);
        }

        @Override
        protected void second(Run r) {
            super.second(r);
            if (!r.s().contains("marks")) return;
            // замість загиблого з чуму виходить ще один, але не без кінця
            int spare = r.s().getInt("spare"), wait = r.s().getInt("wait");
            if (spare < SPARE && keepers(r).size() < KEEPERS) { if (wait >= 15) { r.s().putInt("spare", spare + 1); r.s().putInt("wait", 0); keeper(r); } else r.s().putInt("wait", wait + 1); }
        }

        private static List<Mob> keepers(Run r) { return r.mine(64).stream().filter(m -> m.getType() == EntityType.VINDICATOR).toList(); }

        @Override
        protected void tick(Run r) {
            super.tick(r);
            if (!r.s().contains("marks")) return;
            heat(r);
            if (r.s().contains("marks")) for (Mob m : keepers(r)) work(r, m);
        }

        /** Біля живого вогню Морозник тане; відійшов — холоне. */
        private static void heat(Run r) {
            boolean hot = fires(r).stream().anyMatch(c -> !frozen(c) && at(c).getCenter().distanceTo(r.p.position()) < HEAT);
            double h = Mth.clamp(r.s().getDouble("heat") + (hot ? 1 / 90.0 : -1 / 50.0), 0, 1);
            r.s().putDouble("heat", h);
            if (h > 0 && r.p.tickCount % 3 == 0) r.gauge(r.text("heat"), h);
            if (h >= 1) r.broken("warmed");
        }

        /** Паливода шукає згасле багаття; удар збиває його з ладу. */
        private static void work(Run r, Mob m) {
            CompoundTag d = m.getPersistentData();
            List<CompoundTag> out = fires(r).stream().filter(Fires::frozen).toList();
            CompoundTag to = out.stream().filter(c -> keepers(r).stream().noneMatch(o -> o != m && o.getPersistentData().getLong("to") == c.getLong("p"))).min(Comparator.comparingDouble(c -> at(c).distToCenterSqr(m.position()))).orElse(null);
            int t = d.getInt("fan");
            if (to == null) {                                                    // усе горить: ходить від вогню до вогню
                d.remove("to"); d.remove("fan");
                if (m.tickCount % 90 == m.getId() % 90) { List<CompoundTag> all = fires(r); Vec3 v = Site.near(r.l(), at(all.get(r.p.getRandom().nextInt(all.size()))), 1.5, 2.5, r.p.getRandom()).getBottomCenter(); m.getNavigation().moveTo(v.x, v.y, v.z, .5); }
                return;
            }
            d.putLong("to", to.getLong("p"));
            Vec3 at = at(to).getBottomCenter();
            if (flat(m.position(), at) > 2.4) { d.remove("fan"); if (m.tickCount % 10 == 0) m.getNavigation().moveTo(at.x, at.y, at.z, .85); return; }
            m.getNavigation().stop();
            face(m, to(m, at));
            if (m.hurtTime == m.hurtDuration - 1 && t > 0) t = Math.max(1, t - 30);
            if (t % 60 == 0) act(r, m, FAN);
            if (t % 20 == 10) noise(r, at, SoundEvents.FIRE_AMBIENT, 1, .7 + t * .006);
            d.putInt("fan", t + 1);
            if (t < BLOW) return;
            d.remove("fan"); d.remove("to");
            Marks.dim(r, to, mark());
            Look.show(r.p, Look.at(Look.IGNITED, at(to)));
            noise(r, at, SoundEvents.FIRECHARGE_USE, 1.4, .8);
            r.say("relit");
            show(r);
        }

        @Override protected void end(Run r) { r.each(64, m -> { if (m.isAlive()) r.vanish(m); }); }
    }

    // ── II. Сніжинка ───────────────────────────────────────────────────────

    /** Зустріч із серцем зими: вилазить зі снігу, бачить пустелю або приходить подякувати. */
    static final class Meet extends Stage {
        private static final String[] SAY = {"found", "desert", "thanks"};
        private final int scene, seconds;
        Meet(int scene, int seconds) { this.scene = scene; this.seconds = seconds; }

        @Override protected void begin(Run r) { r.s().putLong("at", near(r, 3, 5).asLong()); r.say(SAY[scene]); show(r); }

        private void show(Run r) {
            BlockPos at = BlockPos.of(r.s().getLong("at"));
            if (!r.s().contains("turn")) r.s().putDouble("turn", yaw(r.p.position().subtract(at.getBottomCenter())));
            Look.show(r.p, Look.at(Look.SNIZHKA, at).n(scene).yaw(r.s().getDouble("turn")).age(r.s().getInt("n") * 20));
        }

        @Override
        protected void second(Run r) {
            int n = r.s().getInt("n") + 1;
            r.s().putInt("n", n);
            if (n >= seconds) r.next(); else show(r);
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return seconds; }
    }

    /** Нести Сніжинку до гарячого джерела. Без холоду вона тане; жаринки, що вискакують дорогою, хочуть її розтопити. */
    static final class Lullaby extends Carry {
        private static final int LIFE = 110, BITE = 9;

        Lullaby(Predicate<ServerPlayer> chill) {
            super("ice", 400);
            land();
            melts(LIFE, r -> chill.test(r.p));
            ambush(80, (r, n) -> { r.say("embers"); for (int i = 0; i < Math.min(4, 2 + n / 2); i++) ember(r); });
            each(r -> {
                int left = left(r), said = r.s().getInt("said");
                Look.show(r.p, Look.on(Look.HEART, r.p).v(left / 100.0, chill.test(r.p) ? 0 : 1));
                if (said < 3 && left < 75 - 25 * said) { r.s().putInt("said", said + 1); r.say("melt" + said); }
                if (left > 80) r.s().putInt("said", 0);
                spring(r);
            });
        }

        /** Гаряче джерело видно здалеку: стовп пари над рівним місцем. */
        private void spring(Run r) {
            BlockPos to = goal(r);
            if (to == null || Run.far(r.p, to) > 110 || !Site.loaded(r.l(), to.getX(), to.getZ())) return;
            BlockPos at = Site.top(r.l(), to.getX(), to.getZ());
            r.m.putLong("spring", at.asLong());
            Look.show(r.p, Look.at(Look.GEYSER, at).n(9));
        }

        static void ember(Run r) {
            Mob m = r.foe("minecraft:husk", 9, 14, 8, 2, r.text("ember"));
            if (m == null) return;
            Run.set(m, Attributes.SCALE, .75);
            Run.set(m, Attributes.MOVEMENT_SPEED, .3);
        }

        /** Жаринка влучила — серцю гарячіше. */
        @Override
        protected void hurt(Run r, DamageSource s, float amount) {
            super.hurt(r, s, amount);
            if (!(s.getEntity() instanceof Mob m) || !Quests.mine(m, r.p)) return;
            r.s().putInt("hp", Math.max(1, r.s().getInt("hp") - BITE));
            Look.show(r.p, Look.on(Look.HEART, r.p).v(left(r) / 100.0, 1));
            r.sound(SoundEvents.FIRE_EXTINGUISH, 1.6f);
        }

        @Override protected void end(Run r) { super.end(r); r.each(64, m -> { if (m.isAlive()) r.vanish(m); }); }
    }

    // ── III. хурделиця ─────────────────────────────────────────────────────

    /** Щохвилини над босом здіймається хурделиця: десять секунд сунеться, п'ятнадцять мете. З неї виходять завійниці й разом із нею зникають. */
    static final class Storm extends Slay {
        Storm(Foe foe) { super(foe); }

        @Override
        protected void second(Run r) {
            var near = r.l().getEntitiesOfClass(LivingEntity.class, r.p.getBoundingBox().inflate(40), e -> bosses().contains(Quests.id(e)));
            int t = r.s().getInt("snow") + 1, at = t % 60;
            r.s().putInt("snow", near.isEmpty() ? 0 : t);
            if (near.isEmpty() || at == 59) r.each(64, r::vanish);
            if (near.isEmpty()) return;
            if (at == 34) { r.s().putFloat("wind", r.p.getRandom().nextFloat() * 360); r.say("storm"); }
            if (at == 44) for (int i = 0; i < 2; i++) wraith(r);
            double k = at < 34 ? 0 : at < 44 ? (at - 34) / 25.0 : 1;
            if (k > 0) Look.tell(r.p, List.of(Look.on(Look.SNOW, r.p).v(k, 0).yaw(r.s().getFloat("wind"))));
            Look.tell(r.p, near.stream().map(e -> Look.on(Look.GLARE, e)).toList());
        }

        static void wraith(Run r) {
            Mob m = r.foe("minecraft:drowned", 8, 12, 20, 4, r.text("wraith"));
            if (m == null) return;
            m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));      // день її не палить
            m.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            Run.set(m, Attributes.MOVEMENT_SPEED, .27);
            m.setSilent(true);
        }

        @Override protected void end(Run r) { r.each(64, r::vanish); }
    }

    // ── IV. джерела й Жаровар ──────────────────────────────────────────────

    /** Джерела: висота стовпа показує чергу, жила в землі тягнеться до наступного. */
    static void springs(Run r) {
        var all = Marks.all(r);
        List<Look> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            BlockPos at = BlockPos.of(all.get(i).getLong("p"));
            Vec3 d = i + 1 < all.size() ? BlockPos.of(all.get(i + 1).getLong("p")).getCenter().subtract(at.getCenter()) : Vec3.ZERO;
            out.add(Look.at(Look.GEYSER, at).n(i).v(all.get(i).getInt("lit") > 0 ? 1 : 0, d.horizontalDistance()).yaw(yaw(d)));
        }
        Look.show(r.p, out);
    }

    /**
     * Господар джерел. Поки в ньому палає горно, шкоди майже не бере. Кожне влучання льодом нарощує кригу; за третім він замерзає
     * на п'ять секунд, і тоді його можна бити. Прийоми: удар об землю з вогняною хвилею, жар дугою, стрибок і подих, що мете півколом.
     */
    static final class Zharovar extends Duel {
        static final int SMASH = 1, SPEW = 2, LEAP = 3, BREATH = 4;
        static final int CHILL = 3, HELD = 6;
        /** Скільки тактів жар летить і скільки триває стрибок. */
        private static final int FLY = 22, JUMP = 18;
        private static final double REACH = 8.5;
        private final BiPredicate<ServerPlayer, DamageSource> icy;

        Zharovar(BiPredicate<ServerPlayer, DamageSource> icy) {
            super(Foe.of("", "", "minecraft:ravager"), 150, 9, "zharovar");
            this.icy = icy;
            dress((r, m) -> {
                m.goalSelector.removeAllGoals(g -> !(g instanceof FloatGoal));
                m.targetSelector.removeAllGoals(g -> true);
                Run.set(m, Attributes.KNOCKBACK_RESISTANCE, 1);
                m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
                r.say("rise");
                show(r, m);
            });
            each((r, m) -> {
                int held = r.s().getInt("held");
                if (held > 0) { r.s().putInt("held", held - 1); if (held == 1) thaw(r, m); }
                show(r, m);
            });
        }

        private static void show(Run r, Mob m) { Look.show(r.p, Look.on(Look.ZHAROVAR, m).n(r.s().getInt("chill")).v(r.s().getInt("held") > 0 ? 1 : 0, 0)); }
        private static void rest(CompoundTag s) { s.putInt("move", 0); s.putInt("t", 0); }

        /** Крига трісла: Жаровар вириває руки, довкола біжить вогняна хвиля. */
        private static void thaw(Run r, Mob m) {
            r.s().putInt("chill", 0);
            Look.show(r.p, Look.on(Look.CHILLED, m));
            burst(r, m);
            rest(r.s());
        }

        private static void burst(Run r, Mob m) {
            CompoundTag s = r.s();
            s.putDouble("wx", m.getX()); s.putDouble("wy", m.getY()); s.putDouble("wz", m.getZ()); s.putInt("wave", 1); s.remove("waved");
            Look.show(r.p, Look.at(Look.SHOCK, m.position()).v(14, 1));
            noise(r, m.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.4, .7);
        }

        /** Лід улучив: крига росте. */
        void chill(Run r, Mob m) {
            CompoundTag s = r.s();
            if (s.getInt("held") > 0 || Run.since(r.p, s, "iced") < 10) return;
            s.putInt("iced", r.p.tickCount);
            int n = s.getInt("chill") + 1;
            s.putInt("chill", n);
            Look.show(r.p, Look.on(Look.CHILLED, m).n(n));
            noise(r, m.position(), SoundEvents.GLASS_PLACE, 1.6, .6 + .2 * n);
            if (n >= CHILL) { s.putInt("held", HELD); m.getNavigation().stop(); r.say("frozen"); noise(r, m.position(), SoundEvents.PLAYER_HURT_FREEZE, 2, .5); }
            show(r, m);
        }

        @Override
        protected void dealt(Run r, LivingEntity to, DamageSource src, float amount) {
            if (to != foe(r) || !to.isAlive()) return;
            boolean held = r.s().getInt("held") > 0;
            if (icy.test(r.p, src)) chill(r, (Mob) to);
            if (!held) to.heal(amount * .67f);
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            Rival.wave(r);
            if (!(foe(r) instanceof Mob m) || !m.isAlive()) return;
            pools(r, m);
            m.clearFire();
            if (s.getInt("held") > 0) { m.getNavigation().stop(); m.setDeltaMovement(0, Math.min(0, m.getDeltaMovement().y), 0); return; }
            int t = s.getInt("t") + 1, move = s.getInt("move");
            boolean wild = m.getHealth() < m.getMaxHealth() * .5;
            s.putInt("t", t);
            double far = m.distanceTo(r.p);
            if (move == 0) {
                if (far > 3.4) { if (t % 8 == 0) m.getNavigation().moveTo(r.p, wild ? 1.05 : .85); } else { m.getNavigation().stop(); face(m, to(m, r.p.position())); }
                if (t < (wild ? 24 : 40)) return;
                int c = s.getInt("count");
                move = far < 7.5 && c % 3 == 2 ? BREATH : far < 5 ? SMASH : far > 9 && c % 2 == 0 ? LEAP : SPEW;
                s.putInt("count", c + 1); s.putInt("move", move); s.putInt("t", 0);
                m.getNavigation().stop();
                act(r, m, move);
                noise(r, m.position(), move == BREATH ? SoundEvents.BLAZE_AMBIENT : SoundEvents.RAVAGER_ROAR, 1.6, .6);
                return;
            }
            m.getNavigation().stop();
            switch (move) {
                case SMASH -> {
                    if (t < 14) face(m, to(m, r.p.position()));
                    if (t == 18) { burst(r, m); if (far < 3.6) strike(r, m, 8, 1, .3); }
                    if (t >= 40) rest(s);
                }
                case SPEW -> {
                    face(m, to(m, r.p.position()));
                    if (t == 14 || t == 24 || t == 34 || wild && t == 44) {
                        Vec3 v = r.p.getDeltaMovement().multiply(1, 0, 1).scale(t == 24 ? 8 : 0), at = r.p.position().add(v);
                        String k = "pool" + (t / 10 - 1);
                        s.putDouble(k + "x", at.x); s.putDouble(k + "y", at.y); s.putDouble(k + "z", at.z); s.putInt(k, FLY);
                        Look.show(r.p, Look.from(Look.SPEWED, m.position().add(to(m, at).scale(1.2)).add(0, 2.4, 0), at).n(FLY));
                        noise(r, m.position(), SoundEvents.FIRECHARGE_USE, 1.4, .6);
                    }
                    if (t >= (wild ? 62 : 54)) rest(s);
                }
                case LEAP -> {
                    if (t < 14) face(m, to(m, r.p.position()));
                    if (t == 14) {
                        Vec3 d = r.p.position().subtract(m.position());
                        s.putDouble("jx", d.x / JUMP); s.putDouble("jz", d.z / JUMP); s.putDouble("jy", d.y / JUMP);
                        Look.show(r.p, Look.at(Look.LANDING, r.p.position()).n(JUMP));
                    }
                    if (t >= 14 && t < 14 + JUMP) { m.setDeltaMovement(s.getDouble("jx"), s.getDouble("jy") + .72 - .08 * (t - 14), s.getDouble("jz")); m.hasImpulse = true; m.hurtMarked = true; m.resetFallDistance(); }
                    if (t == 14 + JUMP) {
                        m.setDeltaMovement(Vec3.ZERO); m.resetFallDistance();
                        Look.show(r.p, Look.at(Look.THUMPED, m.position()));
                        noise(r, m.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.6, .5);
                        if (m.distanceTo(r.p) < 3.4) strike(r, m, 11, 1.1, .5);
                    }
                    if (t >= 56) rest(s);
                }
                default -> {
                    if (t < 18) { face(m, to(m, r.p.position())); s.putFloat("aim", m.yBodyRot); }
                    if (t >= 18 && t <= 58) {
                        float y = s.getFloat("aim") + sweep(t);
                        face(m, Vec3.directionFromRotation(0, y));
                        if (t % 4 == 0) noise(r, m.position(), SoundEvents.BLAZE_SHOOT, .8, .6);
                        Vec3 w = to(m, r.p.position());
                        if (far < REACH && Math.abs(Mth.wrapDegrees(yaw(w) - y)) < 15 && r.p.getY() < m.getY() + 3 && Run.since(r.p, s, "burnt") > 9) { s.putInt("burnt", r.p.tickCount); strike(r, m, 5, .3, .1); }
                    }
                    if (t >= 74) rest(s);
                }
            }
        }

        /** Куди дивиться подих на такті t: справа наліво. */
        static float sweep(int t) { return (float) (Math.cos((t - 18) / 40.0 * Math.PI) * 62); }

        private static void pools(Run r, Mob m) {
            CompoundTag s = r.s();
            for (int i = 0; i < 4; i++) {
                String k = "pool" + i;
                int n = s.getInt(k);
                if (n == 0) continue;
                s.putInt(k, n - 1);
                if (n > 1) continue;
                Vec3 at = new Vec3(s.getDouble(k + "x"), s.getDouble(k + "y"), s.getDouble(k + "z"));
                noise(r, at, SoundEvents.GENERIC_EXPLODE.value(), .9, 1.3);
                if (r.p.position().distanceTo(at) < 2.2) strike(r, m, 7, .5, .3);
            }
        }

        @Override protected Component hint(Run r) { return r.text(r.s().getInt("held") > 0 ? "beat" : "ice"); }
    }

    // ── V. вінець зими ─────────────────────────────────────────────────────

    /** Обидва володарі вогню. На голові вінець із трьома зубцями: кожне загоряння ламає один, без зубців квест провалено. */
    static final class Crown extends Slay {
        static final int TEETH = 3;
        Crown(Foe... foes) { super(foes); }

        @Override
        protected void second(Run r) {
            boolean on = r.p.isOnFire(), was = r.s().getBoolean("on");
            r.s().putBoolean("on", on);
            int n = r.s().getInt("burns");
            if (on && !was) {
                r.s().putInt("burns", ++n);
                Look.show(r.p, Look.on(Look.TOOTH, r.p).n(TEETH - n));
                r.sound(SoundEvents.GLASS_BREAK, .8f);
                if (n >= TEETH) { r.broken("rule.burning"); return; }
                r.note("burns", n);
            }
            Look.show(r.p, Look.on(Look.ICECROWN, r.p).n(TEETH - n));
        }
    }

    private FrostTrials() {}
}
