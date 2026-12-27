package ua.rasy.folk;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/** Вартові з конусом світла: повертають голову й підіймають тривогу, коли бачать гравця. Шкала спільна й тане в тіні. */
public final class Watch {
    /** Ставить вартового типу type; ходити він не вміє. */
    public static void post(Run r, String type, BlockPos at) {
        Mob m = r.spawn(type, at, 0, 0, null);
        if (m == null) return;
        m.setNoAi(true);
        m.setInvulnerable(true);
        m.getPersistentData().putInt("rasy_watch", r.p.getRandom().nextInt(360));
    }

    /** Раз на секунду; true — тривога повна. */
    public static boolean look(Run r) {
        int alarm = r.s().getInt("alarm"), was = alarm;
        List<Look> all = new ArrayList<>();
        for (Mob m : r.mine(48)) if (m.getPersistentData().contains("rasy_watch")) {
            int base = m.getPersistentData().getInt("rasy_watch");
            float yaw = base + 80 * (float) Math.sin((r.p.tickCount / 20 + base) * .45);
            m.setYRot(yaw); m.setYBodyRot(yaw); m.setYHeadRot(yaw);
            Vec3 to = r.p.position().subtract(m.position());
            double off = Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-to.x, to.z)) - yaw));
            boolean sees = to.length() < 10 && off < 28 && !r.p.isInvisible() && m.hasLineOfSight(r.p);
            if (sees) alarm += r.p.isShiftKeyDown() ? 12 : 26;
            all.add(Look.on(Look.CONE, m).yaw(yaw).v(sees ? 1 : 0, alarm / 100.0));
        }
        alarm = Mth.clamp(alarm == was ? alarm - 5 : alarm, 0, 100);
        r.s().putInt("alarm", alarm);
        Look.tell(r.p, all);
        if (alarm > was) r.sound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BIT.value(), .8f + alarm / 100f);
        return alarm >= 100;
    }

    private Watch() {}
}
