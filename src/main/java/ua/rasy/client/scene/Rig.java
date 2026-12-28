package ua.rasy.client.scene;

import com.google.gson.*;
import java.io.Reader;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import ua.rasy.Rasy;

/**
 * Намальована модель істоти: частини на суглобах із власною шкірою, як у самій грі. Дані пише tools/rig.py.
 * Рухає ними {@link Moves} за назвами частин; частину blink видно лише тоді, коли істота кліпає.
 */
final class Rig {
    private static final String[] SIDES = {"front", "right", "back", "left", "top", "bottom"};
    private record Cube(double x, double y, double z, double w, double h, double d, float[][] uv) {}
    private static final class Part { String name; double[] at, rot; double scale; final List<Cube> cubes = new ArrayList<>(); final List<Part> kids = new ArrayList<>(); }

    private static final Map<String, Rig> ALL = new HashMap<>();
    static Rig of(String name) { return ALL.computeIfAbsent(name, Rig::new); }

    private final List<Part> roots = new ArrayList<>();
    private final RenderType skin, glow;

    private final String name;

    private Rig(String name) {
        this.name = name;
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
                    for (int i = 0; i < 6; i++) if (uv.has(SIDES[i])) { JsonArray u = uv.getAsJsonArray(SIDES[i]); f[i] = new float[u.size()]; for (int j = 0; j < f[i].length; j++) f[i][j] = u.get(j).getAsFloat() / size; inset(f[i], .03f / size); }
                    a.cubes.add(new Cube(at[0] + s[0] / 2, at[1] - g, at[2] + s[2] / 2, s[0] + 2 * g, s[1] + 2 * g, s[2] + 2 * g, f));
                }
                by.put(a.name, a);
                if (p.get("parent").isJsonNull()) roots.add(a); else by.get(p.get("parent").getAsString()).kids.add(a);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException("Немає моделі " + name, e); }
    }

    /** На волосину всередину, щоб на край не потрапляли сусідні пікселі шкіри. */
    private static void inset(float[] f, float k) { for (int i = 0; i < 2; i++) { float s = Math.signum(f[i + 2] - f[i]) * k; f[i] += s; f[i + 2] -= s; } }

    private static double[] three(JsonObject o, String k) { JsonArray a = o.getAsJsonArray(k); return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()}; }

    // ── малюнок ────────────────────────────────────────────────────────────

    private static final Map<LivingEntity, Moves.State> STATES = new WeakHashMap<>();

    /** Річ без пам'яті: домовина, малий кажан. */
    void still(Pix x, Moves.Pose p) {
        for (Part r : roots) part(r, x, p, false, false);
        if (glow != null) for (Part r : roots) part(r, x, p, true, false);
    }

    static Moves.State state(LivingEntity m) { return STATES.computeIfAbsent(m, k -> new Moves.State(k.getId())); }

    /** move — прийом боса, s — скільки секунд він триває. */
    void draw(LivingEntity m, Pix x, float pt, int move, double s) {
        Moves.State o = state(m);
        o.move = move; o.s = s;
        draw(m, x, pt);
    }

    void draw(LivingEntity m, Pix x, float pt) {
        Moves.State o = state(m);
        if (x.melt == null) o.see(m, pt, x.t);                       // розпадається в тій позі, в якій застали
        Moves.Pose p = Moves.of(name, o);
        for (Part r : roots) part(r, x, p, false, o.blink());
        if (glow != null) for (Part r : roots) part(r, x, p, true, false);
    }

    private void part(Part p, Pix x, Moves.Pose all, boolean bright, boolean blink) {
        if (p.name.equals("blink") && !blink) return;
        double[] a = all.get(p.name);
        if (a != null && a[6] == 0) return;
        x.ps.pushPose();
        if (a == null) { x.ps.translate(p.at[0], p.at[1], p.at[2]); x.ps.mulPose(new Quaternionf().rotationZYX((float) p.rot[2], (float) p.rot[1], (float) p.rot[0])); }
        else {
            x.ps.translate(p.at[0] + a[3], p.at[1] + a[4], p.at[2] + a[5]);
            x.ps.mulPose(new Quaternionf().rotationZYX((float) (p.rot[2] + a[2]), (float) (p.rot[1] + a[1]), (float) (p.rot[0] + a[0])));
            if (a[6] != 1 || a[7] != 1 || a[8] != 1) x.ps.scale((float) a[6], (float) a[7], (float) a[8]);
        }
        if (p.scale != 1) x.ps.scale((float) p.scale, (float) p.scale, (float) p.scale);
        for (Cube c : p.cubes) x.unwrap(bright ? glow : skin, bright, c.uv, c.x, c.y, c.z, c.w, c.h, c.d);
        for (Part k : p.kids) part(k, x, all, bright, blink);
        x.ps.popPose();
    }
}
