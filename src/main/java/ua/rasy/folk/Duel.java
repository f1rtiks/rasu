package ua.rasy.folk;

import java.util.function.BiConsumer;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.Quests;

/** Двобій: квест сам виставляє ворога поруч, з ним можуть вийти помічники. Утік чи зник — вертається свіжим. */
public class Duel extends Stage {
    final Foe foe;
    private final double health, damage;
    private final String name;
    private String aide;
    private int aides;
    private BiConsumer<Run, Mob> dress = (r, m) -> {}, second = (r, m) -> {};

    /** name — ключ імені у текстах квесту або null. */
    public Duel(Foe foe, double health, double damage, String name) { this.foe = foe; this.health = health; this.damage = damage; this.name = name; }

    public Duel with(int n, String type) { aides = n; aide = type; return this; }
    /** Що зробити з ворогом, щойно він з'явився. */
    public Duel dress(BiConsumer<Run, Mob> f) { dress = f; return this; }
    /** Що робити щосекунди бою. */
    public Duel each(BiConsumer<Run, Mob> f) { second = f; return this; }

    @Override
    protected void begin(Run r) {
        Mob m = r.foe(foe.id(), 7, 12, health, damage, name == null ? null : r.text(name));
        if (m == null) return;
        r.s().putUUID("foe", m.getUUID());
        m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 200, 0, false, false));
        dress.accept(r, m);
        for (int i = 0; i < aides; i++) r.foe(aide, 8, 14, 0, 0, null);
        r.sound(net.minecraft.sounds.SoundEvents.RAID_HORN.value(), 1);
    }

    protected Mob foe(Run r) { return r.entity("foe") instanceof Mob m ? m : null; }

    @Override
    protected void second(Run r) {
        Mob m = foe(r);
        if (m == null || !m.isAlive() || m.distanceTo(r.p) > 80) {
            int lost = r.s().getInt("lost") + 1;
            r.s().putInt("lost", lost);
            if (lost > 15) r.redo("lost");
            return;
        }
        r.s().remove("lost");
        if (m.getTarget() == null && !r.p.isCreative()) m.setTarget(r.p);
        if (m.distanceTo(r.p) > 40) { Vec3 at = Site.near(r.l(), r.p.blockPosition(), 8, 14, r.p.getRandom()).getBottomCenter(); m.teleportTo(at.x, at.y, at.z); }
        second.accept(r, m);
    }

    @Override protected void died(Run r, LivingEntity dead, Entity killer) { if (r.s().hasUUID("foe") && r.s().getUUID("foe").equals(dead.getUUID())) r.next(); }
    @Override protected void end(Run r) { r.each(64, m -> { if (m.isAlive()) r.vanish(m); }); }
    @Override protected boolean percent() { return true; }
    @Override protected int have(Run r) { return Quests.hurt(foe(r)); }
    @Override protected boolean fresh() { return true; }
    @Override protected int fights(Run r) { return 1; }
}
