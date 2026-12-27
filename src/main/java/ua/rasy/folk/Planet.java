package ua.rasy.folk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/** Світи космосу: кругла латка землі у світі порожнечі, небо над нею малює клієнт. Сила тяжіння в кожному своя. */
public final class Planet {
    private Planet() {}

    public static final int MOON = 0, MARS = 1, JUPITER = 2, SATURN = 3, URANUS = 4, NEPTUNE = 5, PLUTO = 6, MERCURY = 7, FACET = 8, HIVE = 9, BREATH = 10, FORGE = 11, ASH = 12, MYCELIUM = 13, RIFTS = 14;
    /** a — верх, b — плями, c — глибше; g — частка звичайного тяжіння. */
    private record Skin(Block a, Block b, Block c, double g, boolean rough) {}
    private static final Skin[] SKINS = {
            new Skin(Blocks.END_STONE, Blocks.CALCITE, Blocks.DIORITE, .4, true), new Skin(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.RED_SANDSTONE, .6, true),
            new Skin(Blocks.ORANGE_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.BROWN_TERRACOTTA, 1.15, false), new Skin(Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.YELLOW_TERRACOTTA, .85, false),
            new Skin(Blocks.PACKED_ICE, Blocks.WARPED_WART_BLOCK, Blocks.PRISMARINE, .8, true), new Skin(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.BLUE_ICE, .95, false),
            new Skin(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.DEEPSLATE, .3, true), new Skin(Blocks.BASALT, Blocks.TUFF, Blocks.BLACKSTONE, .5, true),
            new Skin(Blocks.AMETHYST_BLOCK, Blocks.PURPLE_TERRACOTTA, Blocks.OBSIDIAN, .8, false), new Skin(Blocks.HONEYCOMB_BLOCK, Blocks.YELLOW_TERRACOTTA, Blocks.BROWN_TERRACOTTA, 1, false),
            new Skin(Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.QUARTZ_BLOCK, .55, false), new Skin(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE, 1, false),
            new Skin(Blocks.GRAY_CONCRETE_POWDER, Blocks.BASALT, Blocks.DEEPSLATE, 1, true), new Skin(Blocks.MYCELIUM, Blocks.MUSHROOM_STEM, Blocks.DIRT, .9, true),
            new Skin(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.BLACK_CONCRETE, .8, false)};

    /** Місце гравця для цього світу; у кожної раси своє. */
    public static BlockPos hall(Run r, int style) { return new BlockPos(Math.floorMod(r.p.getUUID().hashCode(), 900) * 3000, 100, 20000 + 400 * (style + 20 * (r.kin.index - 16))); }

    /** Чи стоїть гравець саме тут. */
    public static boolean here(Run r, int style) { return r.l().dimension() == Trials.VOID && r.p.position().distanceTo(hall(r, style).getBottomCenter()) < 120; }

    /** Насипає землю й переносить туди гравця. */
    public static BlockPos land(Run r, int style, int radius) {
        BlockPos c = hall(r, style);
        if (here(r, style)) return c;
        ServerLevel l = r.p.server.getLevel(Trials.VOID);
        l.getChunk(c);
        Skin k = SKINS[style];
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            double d = Math.hypot(x, z);
            if (d > radius) continue;
            double n = Math.sin(x * .7 + style) * Math.cos(z * .6 - style * 2) + Math.sin((x + z) * .31);
            int deep = (int) Math.max(2, (radius - d) * .5 + 1.5), h = d > radius - 3 ? (int) Math.max(0, 1 + n) : 0;            // край трохи вищий, середина рівна
            for (int y = -Math.min(deep, 7); y < h; y++) l.setBlock(c.offset(x, y, z), (y < -2 ? k.c : (k.rough ? n > .75 : ((int) d) % 6 == 5) ? k.b : k.a).defaultBlockState(), 2);
        }
        r.leave(l, c.getBottomCenter().add(0, 0, -6));
        return c;
    }

    /** Повертає гравця туди, звідки він полетів. */
    public static void home(Run r) { r.home(); r.m.remove("there"); heavy(r.p); }

    private static final net.minecraft.resources.ResourceLocation LOW = Rasy.id("planet");

    /** Щосекунди: небо й тяжіння. Хто впав із краю, вертається на середину. */
    public static void second(Run r, int style, int radius) {
        if (!here(r, style)) return;
        Look.show(r.p, Look.at(Look.SKY, hall(r, style)).n(style).v(radius / 100.0, 0));
        AttributeInstance a = r.p.getAttribute(Attributes.GRAVITY);
        if (a != null) a.addOrUpdateTransientModifier(new AttributeModifier(LOW, SKINS[style].g - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Чи впав гравець із краю світу; повертає його на середину. */
    public static boolean fell(Run r, int style) {
        BlockPos c = hall(r, style);
        if (r.l().dimension() != Trials.VOID || r.p.getY() > c.getY() - 12) return false;
        r.p.teleportTo(c.getX() + .5, c.getY() + 1, c.getZ() + .5);
        r.p.setDeltaMovement(Vec3.ZERO);
        r.p.resetFallDistance();
        return true;
    }

    /** Звичайне тяжіння. */
    static void heavy(ServerPlayer p) { AttributeInstance a = p.getAttribute(Attributes.GRAVITY); if (a != null && a.hasModifier(LOW)) a.removeModifier(LOW); }

    /** Чи це не Земля: світи квестів і планети з інших модів. */
    public static boolean space(ServerPlayer p) {
        if (p.level().dimension() == Trials.VOID) return true;
        String n = p.level().dimension().location().getPath();
        return !p.level().dimension().location().getNamespace().equals("minecraft") && n.matches(".*(moon|mars|jupiter|saturn|uranus|neptune|pluto|mercury|venus|orbit|space|asteroid|planet).*");
    }
    /** Чи це Земля: звичайний світ. */
    public static boolean earth(ServerPlayer p) { return p.level().dimension() == Level.OVERWORLD; }
}
