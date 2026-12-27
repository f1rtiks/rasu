package ua.rasy.client.scene;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import ua.rasy.client.scene.Pix.Mat;
import ua.rasy.client.scene.Props.Prop;

/** Як зникає те, що квест поставив у світ: блоки розсипаються на шматки, істоти згасають, річ у руці стає іскрами. */
final class Ends extends Act {
    @Override int lasts(int k) { return switch (k) { case LIFTED -> 38; case PUFFED -> 26; case SPENT -> 24; default -> 0; }; }

    @Override
    void cue(Prop p) {
        switch (p.now.kind()) {
            case PUFFED -> { if (p.entity() instanceof LivingEntity m) p.was = m; Kit.sound(p.now.at(), SoundEvents.SOUL_ESCAPE.value(), .7, 1.2); }
            case LIFTED -> { p.melt = new Melt(p.now.a() > 0 ? Melt.WON : Melt.LOST, (int) p.now.b(), p.owner); if (p.owner % 3 == 0) Kit.sound(p.now.at(), SoundEvents.AMETHYST_CLUSTER_BREAK, .25, .8 + rnd((int) p.now.at().x, 1) * .5); }
            case SPENT -> Kit.sound(p.now.at(), SoundEvents.ITEM_BREAK, .5, 1.4);
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double t = p.age + pt;
        switch (p.now.kind()) {
            case LIFTED -> block(p, x, pt);
            case PUFFED -> {
                double q = cl(t / 24), h = p.now.a() * 16; String[] c = Melt.hue(p.now.n());
                if (p.was != null && Props.ownBody(p.was)) return;         // наша модель розпадається сама
                if (p.was != null && p.entity() == null && q < .9) {
                    x.ps.pushPose(); x.ps.scale(16, 16, 16);
                    float k = (float) (1 - q); x.ps.translate(0, q * p.now.a() * .5, 0); x.ps.scale(k, k, k);
                    Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p.was).render(p.was, 0, 1, x.ps, x.buf, x.light);
                    x.ps.popPose();
                }
                for (int i = 0; i < 18; i++) { double e = cl(q * 1.5 - rnd(i, 1) * .5), a = rnd(i, 2) * 6.283 + e * 4, r = h * .28 * (1 + e); if (e <= 0 || e >= 1) continue; x.in(Math.cos(a) * r, rnd(i, 3) * h + e * 14, Math.sin(a) * r).ry(a).rx(e * 5); double s = 3 * (1 - e); x.box(lit(c[i & 1]), 0, 0, 0, s, s, s); x.out(); }
            }
            case SPENT -> { String[] c = Melt.hue(p.now.n()); x.in(0, 17, 0); Kit.burst(x, c[0], 16, 26, cl(t / 22), 0, 2.6); Kit.burst(x, c[1], 10, 16, cl(t / 18), 4, 2); x.out(); }
            default -> { }
        }
    }

    private static void block(Prop p, Pix x, float pt) {
        BlockState s = Block.stateById(p.now.n());
        var l = Minecraft.getInstance().level;
        BlockPos at = BlockPos.containing(p.now.at());
        VoxelShape v = s.getShape(l, at);
        if (v.isEmpty()) return;
        AABB b = v.bounds();
        var tex = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(s).contents().name();
        int c = Minecraft.getInstance().getBlockColors().getColor(s, l, at, 0);
        Mat m = c == -1 ? new Mat(tex, 255, 255, 255, false, 1) : new Mat(tex, c >> 16 & 255, c >> 8 & 255, c & 255, false, 1);
        p.melt.start(x.ps, p.now.at(), pt, p.age);
        x.melt = p.melt;
        x.box(m, (b.minX + b.maxX - 1) * 8, b.minY * 16, (b.minZ + b.maxZ - 1) * 8, b.getXsize() * 16, b.getYsize() * 16, b.getZsize() * 16);
        x.melt = null;
    }
}
