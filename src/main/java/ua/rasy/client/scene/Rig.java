package ua.rasy.client.scene;

import com.google.gson.*;
import java.io.Reader;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Creeper;
import org.joml.Quaternionf;
import ua.rasy.Rasy;

/**
 * Намальована модель істоти: частини на суглобах із власною шкірою, як у самій грі. Дані пише tools/rig.py.
 * Рухи дають назви частин: head, body, arm_r, leg_l, leg_rf, spider_l2; усе на sway_ відстає від тіла й гойдається.
 */
final class Rig {
    private static final String[] SIDES = {"front", "right", "back", "left", "top", "bottom"};
    private record Cube(double x, double y, double z, double w, double h, double d, float[][] uv) {}
    private static final class Part { String name; double[] at, rot; double scale; final List<Cube> cubes = new ArrayList<>(); final List<Part> kids = new ArrayList<>(); }

    private static final Map<String, Rig> ALL = new HashMap<>();
    static Rig of(String name) { return ALL.computeIfAbsent(name, Rig::new); }

    private final List<Part> roots = new ArrayList<>();
    private final RenderType skin, glow;

    private Rig(String name) {
        ResourceLocation tex = Rasy.id("textures/entity/rig/" + name + ".png");
        skin = RenderType.entityCutoutNoCull(tex);
        try (Reader in = Minecraft.getInstance().getResourceManager().openAsReader(Rasy.id("rigs/" + name + ".json"))) {
            JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
            float size = o.get("size").getAsFloat();
            glow = o.get("glow").getAsBoolean() ? RenderType.eyes(Rasy.id("textures/entity/rig/" + name + "_glow.png")) : null;
            Map<String, Part> by = new HashMap<>();
            for (JsonElement e : o.getAsJsonArray("parts")) {
                JsonObject p = e.getAsJsonObject();
                Part a = new Part();
                a.name = p.get("name").getAsString(); a.at = three(p, "at"); a.rot = three(p, "rot"); a.scale = p.has("scale") ? p.get("scale").getAsDouble() : 1;
                for (JsonElement c : p.getAsJsonArray("cubes")) {
                    JsonObject q = c.getAsJsonObject(), uv = q.getAsJsonObject("uv");
                    double[] at = three(q, "o"), s = three(q, "s"); double g = q.get("g").getAsDouble();
                    float[][] f = new float[6][];
                    for (int i = 0; i < 6; i++) if (uv.has(SIDES[i])) { JsonArray u = uv.getAsJsonArray(SIDES[i]); f[i] = new float[u.size()]; for (int j = 0; j < f[i].length; j++) f[i][j] = u.get(j).getAsFloat() / size; }
                    a.cubes.add(new Cube(at[0] + s[0] / 2, at[1] - g, at[2] + s[2] / 2, s[0] + 2 * g, s[1] + 2 * g, s[2] + 2 * g, f));
                }
                by.put(a.name, a);
                if (p.get("parent").isJsonNull()) roots.add(a); else by.get(p.get("parent").getAsString()).kids.add(a);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException("Немає моделі " + name, e); }
    }

    private static double[] three(JsonObject o, String k) { JsonArray a = o.getAsJsonArray(k); return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()}; }

    // ── рух ────────────────────────────────────────────────────────────────

    /** Усе, від чого залежить поза в цю мить. */
    private record Mood(double t, double walk, double go, double hit, double yaw, double pitch, boolean angry, double swell, double hurt) {}

    void draw(LivingEntity m, Pix x, float pt) {
        double body = Mth.rotLerp(pt, m.yBodyRotO, m.yBodyRot), hit = m.getAttackAnim(pt);
        Mood o = new Mood(x.t + m.getId() * .7, m.walkAnimation.position(pt) * .66, Math.min(1, m.walkAnimation.speed(pt)), hit, Math.toRadians(-Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(pt, m.yHeadRotO, m.yHeadRot) - body), -65, 65)), Math.toRadians(m.getViewXRot(pt)),
                m instanceof Mob b && b.isAggressive(), m instanceof Creeper c ? c.getSwelling(pt) : 0, m.hurtTime > 0 ? (m.hurtTime - pt) / 10.0 : 0);
        for (Part p : roots) part(p, x, o, false);
        if (glow != null) for (Part p : roots) part(p, x, o, true);
    }

    private void part(Part p, Pix x, Mood o, boolean bright) {
        double[] a = pose(p, o);
        x.ps.pushPose();
        x.ps.translate(p.at[0], p.at[1] + a[3], p.at[2]);
        x.ps.mulPose(new Quaternionf().rotationZYX((float) (p.rot[2] + a[2]), (float) (p.rot[1] + a[1]), (float) (p.rot[0] + a[0])));
        float s = (float) (p.scale * (p.name.equals("body") ? 1 + o.swell * .25 : 1));
        if (s != 1) x.ps.scale(s, s, s);
        for (Cube c : p.cubes) x.unwrap(bright ? glow : skin, bright, c.uv, c.x, c.y, c.z, c.w, c.h, c.d);
        for (Part k : p.kids) part(k, x, o, bright);
        x.ps.popPose();
    }

    /** Нахил по трьох осях і зсув угору для частини з такою назвою. */
    private static double[] pose(Part p, Mood o) {
        String n = p.name;
        double s = Math.sin(o.walk), g = o.go, swing = Math.sin(Math.sqrt(o.hit) * Math.PI), breath = Math.sin(o.t * 1.6);
        if (n.startsWith("sway_")) {
            double k = n.hashCode() % 7, side = n.endsWith("l") || n.endsWith("1") && !n.endsWith("-1") ? 1 : -1;
            boolean ear = n.contains("ear"), flame = n.contains("flame") || n.contains("fuse");
            if (flame) return new double[]{-g * .35 + Math.sin(o.t * 9) * .06, 0, Math.sin(o.t * 7 + 1) * .08, 0};
            if (ear) return new double[]{0, side * (Math.sin(o.walk * 2) * .16 * g + o.hurt * .5), side * (Math.sin(o.t * 1.3) * .05 + (Math.sin(o.t * .7 + k) > .96 ? .3 * Math.sin(o.t * 18) : 0)), 0};
            boolean fore = n.contains("front") || n.contains("mask") || n.contains("vine");
            return new double[]{(fore ? -1 : 1) * (g * .32 + Math.abs(s) * .16 * g) + Math.sin(o.t * 1.4 + k) * .035, 0, Math.sin(o.walk + k) * .07 * g + Math.sin(o.t * 1.1 + k) * .025, 0};
        }
        if (n.startsWith("spider_")) {
            int i = n.charAt(8) - '0', e = n.charAt(7) == 'l' ? 1 : -1;
            double ph = o.walk * 1.4 + (i % 2 == 0 ? 0 : Math.PI), out = (i == 0 || i == 3 ? .785 : .58), fan = (i == 0 ? .785 : i == 1 ? .39 : i == 2 ? -.39 : -.785);
            return new double[]{0, -e * (fan + Math.cos(ph * 1.33) * .4 * g), -e * (out - Math.abs(Math.sin(ph * .66)) * .4 * g), 0};
        }
        return switch (n) {
            case "head" -> new double[]{o.pitch + breath * .015 + swing * .12, o.yaw, Math.sin(o.t * .9) * .015, 0};
            case "body" -> new double[]{g * .05 + swing * .22 + breath * .008 - o.hurt * .15, -swing * .25, s * .045 * g + (o.swell > 0 ? Math.sin(o.t * 60) * .05 * o.swell : 0), Math.abs(Math.sin(o.walk)) * .7 * g + breath * .12};
            case "arm_r" -> new double[]{s * .75 * g - (o.angry ? 1.35 : .12) + swing * -1.1 + (o.angry ? breath * .06 : 0), o.angry ? .1 : 0, -.05 - breath * .025, 0};
            case "arm_l" -> new double[]{-s * .75 * g - (o.angry ? .75 : 0) + swing * .4, 0, .05 + breath * .025, 0};
            case "leg_r" -> new double[]{-s * .9 * g, 0, 0, 0};
            case "leg_l" -> new double[]{s * .9 * g, 0, 0, 0};
            case "leg_rf", "leg_lb" -> new double[]{-Math.sin(o.walk * 1.2) * 1.1 * g, 0, 0, 0};
            case "leg_lf", "leg_rb" -> new double[]{Math.sin(o.walk * 1.2) * 1.1 * g, 0, 0, 0};
            case "abdomen" -> new double[]{Math.sin(o.t * 1.6) * .03, Math.sin(o.walk * 1.4) * .08 * g, 0, 0};
            case "jaw1", "jaw-1" -> new double[]{Math.sin(o.t * 5) * .08 + swing * -.6, 0, (n.equals("jaw1") ? 1 : -1) * (Math.sin(o.t * 5) * .08 + swing * .3), 0};
            case "lamp" -> new double[]{-g * .3 + Math.sin(o.walk * 2) * .2 * g + breath * .04, 0, Math.sin(o.t * 1.3) * .05, 0};
            default -> new double[]{0, 0, 0, 0};
        };
    }
}
