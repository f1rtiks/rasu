package ua.rasy.client.scene;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import ua.rasy.client.scene.Pix.Mat;
import ua.rasy.client.scene.Props.Prop;

/**
 * Власні моделі помічників і ворогів квестів замість мобів гри. Сервер каже GUISE: n — раса, з восьмого біта роль;
 * вбрання шукають за «роль», «раса:моб», «моб». Немає вбрання — моба малює гра.
 */
final class Guise extends Act {
    /** Людина на суглобах: шкіра, вбрання, рукави, ноги, чоботи, прикраса, очі, що в руках, що на ній, зріст, згорбленість. */
    record Fit(String skin, String coat, String sleeve, String legs, String boots, String trim, String eye, String tool, String wear, double size, double hunch) {}
    interface Body2 { void draw(Prop p, LivingEntity m, Pix x, float pt); }

    private static final Map<String, Body2> ALL = new HashMap<>();
    private static final String[] KIN = {"upyr", "mavka", "molfar", "vovkulaka", "chuhaister", "moroznyk", "chort", "avtomat", "hremlin", "domovyk", "koval", "parovyk", "korsar", "hryfon", "hromovyk", "levitan", "zorianyn", "selenit", "porozhniak", "magmar"};
    /** Ролі, які дає сервер: rasy_guise на істоті. */
    static final String[] ROLE = {"", "cutter", "ember", "chief", "acolyte", "guard", "sleeper"};

    private static void man(String key, String skin, String coat, String sleeve, String legs, String boots, String trim, String eye, String tool, String wear, double size, double hunch) {
        Fit f = new Fit(skin, coat, sleeve, legs, boots, trim, eye, tool, wear, size, hunch);
        ALL.put(key, (p, m, x, pt) -> human(f, p, m, x, pt));
    }

    static {
        // загальні
        man("zombie", "skin#6f8a5c", "#4a5a4a", "#5a6a52", "#3a3230", "dark", "#8a7a58", "#ffd84a", "", "rags roots", 1, .3);
        man("husk", "skin#b8986a", "#8a6a42", "#c4a878", "#6a5236", "#4a3826", "#d8c090", "#ff9a3a", "", "wraps", 1.04, .22);
        man("drowned", "skin#5a9a90", "#2a5a5a", "#3a7a70", "#1e4444", "#18302e", "prismarine_bricks", "#8affea", "spear", "weed", 1, .2);
        man("skeleton", "bone", "#3a3a42", "bone", "bone", "#3a3a42", "iron", "#ff5a4a", "bow", "ribs helm", 1, .05);
        man("stray", "bone", "#5a7a90", "bone", "bone", "#3a5262", "ice", "#8af0ff", "bow", "ribs hood", 1, .1);
        man("wither_skeleton", "#26222a", "#1a171d", "#26222a", "#26222a", "black", "gold", "#ff7a2a", "sword", "ribs helm", 1.18, .08);
        man("pillager", "skin#a8a89a", "#3a4648", "#56423a", "#4a3a3a", "dark", "#b8843a", "#e8f0a0", "crossbow", "hood quiver belt", 1, .06);
        man("vindicator", "skin#a8a89a", "#3a2e34", "#4a3a42", "#2e3a48", "dark", "#8a2a2a", "#ff6a4a", "axe", "mask belt straps", 1.06, .1);
        man("evoker", "skin#a8a89a", "#2a2432", "#2a2432", "#2a2432", "dark", "gold", "#c8a0ff", "staff", "robe hat", 1.04, 0);
        man("piglin_brute", "skin#e09a86", "#2e2830", "skin#e09a86", "#4a3428", "black", "gold", "#ffffff", "axe", "tusks belt straps shoulders", 1.12, .16);
        man("villager", "skin#d8a888", "#7a5a3c", "#7a5a3c", "#5a4432", "dark", "#c8b088", "#3a6a3a", "", "robe cap", 1, .04);
        man("enderman", "#0c0a12", "#0c0a12", "#0c0a12", "#0c0a12", "#0c0a12", "purp", "#d86aff", "", "shards", 1.35, .12);
        ALL.put("endermite", (p, m, x, pt) -> crawler(m, x, pt, "#2a1a3a", "purp", "#d86aff", 1));
        ALL.put("silverfish", (p, m, x, pt) -> crawler(m, x, pt, "#8a9098", "iron", "#c8f0ff", 1));
        ALL.put("spider", (p, m, x, pt) -> spider(m, x, pt, "fur#3a2e28", "#6a4a34", "#ff3a3a", 1));
        ALL.put("cave_spider", (p, m, x, pt) -> spider(m, x, pt, "fur#16303a", "#2a6a7a", "#5affc8", .7));
        ALL.put("magma_cube", (p, m, x, pt) -> cube(m, x, pt));
        ALL.put("blaze", (p, m, x, pt) -> blaze(m, x, pt, "gold", "#ffb03a", "#ff6a1a"));
        ALL.put("phantom", (p, m, x, pt) -> flyer(m, x, pt, "membrane#3a4a7a", "#22305a", "#8aff6a", 1));
        ALL.put("vex", (p, m, x, pt) -> imp(m, x, pt));
        ALL.put("creeper", (p, m, x, pt) -> bomb(m, x, pt));
        // ті самі моби, але свої для кожної раси
        man("chuhaister:zombie", "log", "moss", "log", "log", "dirt", "red_mushroom_block", "#b4ff5a", "", "roots mushroom", 1.05, .34);
        man("chuhaister:husk", "skin#8a5a3a", "#a83a2a", "skin#8a5a3a", "#6a4a2a", "skin#8a5a3a", "hay", "#ffd84a", "spear", "totem straps", .92, .12);
        man("chuhaister:vindicator", "skin#c89878", "#8a2a22", "#8a2a22", "#3a4a6a", "dark", "#e8d8b8", "#3a2a1a", "axe", "beard cap straps", 1.08, .05);
        man("chuhaister:pillager", "skin#c89878", "#4a6a3a", "#4a6a3a", "#5a4432", "dark", "#c8a050", "#3a2a1a", "crossbow", "cap quiver pack", 1, .05);
        man("vovkulaka:pillager", "skin#c8a088", "#3a3a30", "#2c2a26", "#3a2e24", "dark", "iron", "#c8e0ff", "crossbow", "hat cloak quiver belt", 1.02, .04);
        man("vovkulaka:vindicator", "skin#c8a088", "#26242a", "iron", "#2a2622", "dark", "iron", "#c8e0ff", "axe", "hat cloak straps shoulders", 1.12, .05);
        man("vovkulaka:stray", "#1c2028", "#2a3440", "#1c2028", "#1c2028", "#10141a", "bone", "#ff5a3a", "", "ribs horns cloak", 1.08, .28);
        ALL.put("vovkulaka:wolf", (p, m, x, pt) -> Kit.beast(x, new Kit.Fur("#a8c8e8", "#7a9ac8", "#d8f0ff", "#ffffff", 9, 17, 7, 8, 9, .62f, true), Kit.walk(m, pt, 0, .15)));
        man("moroznyk:pillager", "skin#c8b0a8", "#4a5a6a", "wool", "#3a4654", "dark", "wool", "#8ad8ff", "crossbow", "hood cloak pack", 1.02, .1);
        ALL.put("moroznyk:blaze", (p, m, x, pt) -> blaze(m, x, pt, "copper", "#ff8a4a", "#ff4a2a"));
        man("chort:piglin_brute", "skin#8a3a34", "#241c22", "skin#8a3a34", "#3a2420", "black", "gold", "#ffd84a", "axe", "tusks horns belt shoulders", 1.16, .18);
        man("avtomat:husk", "copper", "raw_copper_block", "copper", "verd", "#4a3428", "verd", "#ff8a3a", "claws", "plates tank", 1.02, .2);
        man("avtomat:skeleton", "iron", "copper", "iron", "iron", "anvil", "verd", "#ffd84a", "bow", "plates ribs", 1, .06);
        ALL.put("avtomat:creeper", (p, m, x, pt) -> boiler(m, x, pt));
        man("hremlin:pillager", "skin#c8a088", "#7a6a3a", "#5a4e30", "#3e3a34", "dark", "iron", "#ffffff", "crossbow", "helm plates belt lamp", 1, .02);
        man("domovyk:zombie", "#4a4048", "#3a3238", "#4a4048", "#2e282e", "#201c20", "hay", "#ff8a3a", "claws", "rags horns", .96, .4);
        man("domovyk:pillager", "skin#b89880", "#3a3444", "#2a2632", "#2e2a30", "dark", "#a83a3a", "#ffffff", "crossbow", "hood mask pack", 1, .14);
        man("domovyk:vindicator", "skin#b89880", "#5a2a2a", "#3a1e1e", "#2e2a30", "dark", "gold", "#ffffff", "axe", "hood mask straps", 1.1, .1);
        man("domovyk:villager", "skin#d8a888", "red", "wool", "#3a4a7a", "dark", "gold", "#3a5a8a", "", "robe hat belt", 1, .02);
        man("koval:wither_skeleton", "#2a262c", "nether", "#2a262c", "#2a262c", "black", "magma", "#ff6a1a", "hammer", "ribs plates helm", 1.2, .12);
        man("koval:villager", "skin#c8a080", "#6a5a48", "#6a5a48", "#3e4654", "dark", "#ffd84a", "#3a2a1a", "hammer", "helm lamp belt beard", .94, .1);
        ALL.put("koval:silverfish", (p, m, x, pt) -> crawler(m, x, pt, "raw_copper_block", "iron", "#ff8a2a", 1.5));
        man("parovyk:pillager", "skin#c89a80", "#6a4a32", "#d8c8a8", "#3a3a44", "dark", "red", "#3a2a1a", "crossbow", "hat scarf belt", 1, .04);
        man("parovyk:vindicator", "skin#c89a80", "#3a2a22", "#a83a2a", "#3a3a44", "dark", "red", "#3a2a1a", "axe", "hat scarf straps", 1.08, .06);
        man("parovyk:evoker", "skin#c89a80", "#1e1a22", "#1e1a22", "#26222c", "dark", "gold", "#ffd84a", "staff", "hat cloak scarf belt", 1.14, 0);
        man("parovyk:wither_skeleton", "anvil", "copper", "anvil", "anvil", "black", "copper", "#ff6a1a", "hammer", "plates tank helm", 1.16, .1);
        man("hromovyk:husk", "#4a5a6a", "#2a3444", "#4a5a6a", "#2a3444", "#1c2430", "iron", "#9ad8ff", "", "shards wraps", 1.02, .2);
        man("levitan:husk", "end_stone", "purp", "end_stone", "end_stone_bricks", "purp", "amet", "#e8a0ff", "claws", "shards", 1, .2);
        man("levitan:vindicator", "end_stone_bricks", "obsidian", "purp", "end_stone_bricks", "purp", "amet", "#ffe0ff", "axe", "plates shards shoulders", 1.14, .1);
        man("zorianyn:stray", "#1a1e34", "#2a3258", "#1a1e34", "#1a1e34", "#10142a", "ice", "#fff0a0", "bow", "ribs shards hood", 1.05, .08);
        ALL.put("zorianyn:endermite", (p, m, x, pt) -> crawler(m, x, pt, "#1c2444", "#5a7ac8", "#fff0a0", 1.2));
        ALL.put("selenit:silverfish", (p, m, x, pt) -> crawler(m, x, pt, "moon", "calcite", "#c8dcff", 1.4));
        man("porozhniak:enderman", "#0a0810", "#1a1024", "#0a0810", "#0a0810", "#0a0810", "obsidian", "#ff6af0", "claws", "shards cloak", 1.3, .2);
        // намальовані моделі (tools/rigs)
        rig("chuhaister:zombie", "rotwood"); rig("chuhaister:spider", "moss_spider"); rig("vovkulaka:pillager", "hunter"); rig("vovkulaka:vindicator", "hunter"); rig("parovyk:vindicator", "bandit"); rig("parovyk:pillager", "bandit");
        rig("domovyk:creeper", "keg"); rig("domovyk:zombie", "zlyden"); rig("guard", "crypt_guard"); rig("cutter", "cutter"); rig("ember", "ember"); rig("chief", "chief"); rig("upyr:pillager", "hunter"); rig("upyr:vindicator", "hunter");
        ALL.put("hryfon:phantom", (p, m, x, pt) -> flyer(m, x, pt, "membrane#6a3a3a", "#3a1e22", "#ffb03a", 1.25));
    }

    private static void rig(String key, String name) { ALL.put(key, new Drawn(name)); }
    /** Намальована модель: падає й рухається сама. */
    private record Drawn(String name) implements Body2 { @Override public void draw(Prop p, LivingEntity m, Pix x, float pt) {
        Prop a = Props.act(m);
        double s = a == null ? 0 : a.s(pt);
        Rig.of(name).draw(m, x, pt, a == null ? 0 : a.now.n(), s);
        if (a != null && x.melt == null && name.equals("chief")) Mavka.stoke(x, a.now.n(), s);
    } }

    @Override
    boolean replaces(Prop p) { return p.now.kind() == GUISE && find(p) != null; }

    private static Body2 find(Prop p) {
        LivingEntity m = p.entity() instanceof LivingEntity e ? e : p.was;
        if (m == null) return null;
        int kin = p.now.n() & 255, role = p.now.n() >> 8;
        if (role > 0 && role < ROLE.length) { Body2 b = ALL.get(ROLE[role]); if (b != null) return b; }
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType());
        if (!id.getNamespace().equals("minecraft")) return null;
        Body2 own = kin < KIN.length ? ALL.get(KIN[kin] + ":" + id.getPath()) : null;
        return own != null ? own : ALL.get(id.getPath());
    }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        Body2 b = find(p);
        if (b == null) return;
        x.hurt = m.hurtTime > 0;
        x.in(0, 0, 0).ry(Kit.body(m, pt)).size(m.getScale() * Math.min(1, (p.life + pt) / 8.0 * .3 + .7));
        if (m.deathTime > 0 && !(b instanceof Drawn)) x.rx(-Math.min(1, (m.deathTime + pt) / 12) * 1.5);
        b.draw(p, m, x, pt);
        x.out();
        x.hurt = false;
        if (m.hasCustomName() && m.isAlive() && !x.far) Kit.label(x, m.getCustomName(), m.getBbHeight() * 16 + 9, 1, 0xffffff);
    }

    /** Свої кольори одягу, шкіри й металу; напівпрозорі матеріали лишаються собою. */
    static void human(Fit f, Prop p, LivingEntity m, Pix x, float pt) {
        double walk = m.walkAnimation.position(pt) * .6, go = Math.min(1, m.walkAnimation.speed(pt)), hit = m.getAttackAnim(pt), breath = x.sn(1.8, .03, m.getId());
        double yaw = Math.toRadians(-Mth.wrapDegrees(Mth.rotLerp(pt, m.yHeadRotO, m.yHeadRot) - Mth.rotLerp(pt, m.yBodyRotO, m.yBodyRot))), pitch = Math.toRadians(m.getViewXRot(pt));
        boolean aim = m instanceof net.minecraft.world.entity.Mob b && b.isAggressive(), sit = m.isPassenger(), wild = f.tool.isEmpty() || f.tool.equals("claws"), robe = f.wear.contains("robe");
        x.in(0, 0, 0).size(f.size * .98);
        double bob = Math.abs(Math.sin(walk)) * go * .8, hip = sit ? 3 : 12 - bob;
        for (int e = -1; e <= 1; e += 2) {
            double s = Math.sin(walk) * e, up = sit ? -1.4 : -s * .75 * go, knee = sit ? 1.3 : Math.max(0, Math.cos(walk) * e) * .95 * go + .06;
            x.in(2.1 * e, hip, 0).rx(up);
            x.box(f.legs, 0, -6, 0, 3.9, 6.2, 4.1);
            x.in(0, -6, 0).rx(knee);
            x.box(f.legs, 0, -4, 0, 3.6, 4.2, 3.8); x.box(f.boots, 0, -6, .4, 4.2, 2.6, 5);
            x.out(); x.out();
        }
        x.in(0, hip, 0).rx(f.hunch + go * .06 + hit * .3).ry(Math.sin(walk) * .1 * go - hit * .4);
        x.box(f.coat, 0, 0, 0, 7.6, 6, 4.2); x.box(f.coat, 0, 5.6, .1, 8.4 , 6.6 + breath * 4, 4.8);
        if (robe) for (int i = -1; i <= 1; i += 2) { x.in(0, 1, 1.9 * i).rx(-i * (.1 + .3 * go * Math.max(0, Math.sin(walk) * i))); x.box(f.coat, 0, -9, 0, 8.6, 10, 1.4); x.out(); }
        torso(f, m, x, go);
        for (int e = -1; e <= 1; e += 2) {
            boolean right = e < 0;
            double swing = Math.sin(walk) * e * .7 * go, up = swing, out = .06 + breath, elbow = -.25 - .3 * go;
            if (wild) { up = aim ? -1.35 + x.sn(4, .12, e) : swing - .3; elbow = aim ? -.35 : -.4; }
            else if (aim && (f.tool.equals("bow") || f.tool.equals("crossbow"))) { up = -1.5; elbow = right ? -.1 : -.5; out = right ? .1 : -.45; }
            else if (aim && f.tool.equals("staff")) { up = -2.2 + x.sn(5, .15, e); elbow = -.4; out = .35; }
            else if (aim && right) { up = -1.9 + x.sn(3, .08); elbow = -.5; }
            else if (right && (f.tool.equals("torch") || f.tool.equals("staff") || f.tool.equals("lantern"))) { up = -.9 + swing * .3; elbow = -.5; }
            if (right || wild) { double h = Math.sin(Math.sqrt(hit) * Math.PI); up += (wild ? -.7 : 1.5) * h; }
            x.in(6 * e, 11, 0).rx(up).rz(out * e);
            x.box(f.sleeve, 0, -5, 0, 3.9, 6.6, 4);
            x.in(0, -4.6, 0).rx(elbow);
            x.box(f.skin, 0, -5.6, 0, 3.4, 5.4, 3.5); x.box(f.sleeve, 0, -2.4, 0, 3.8, 2.4, 3.9);
            if (right) { x.in(0, -4.8, .4); tool(f.tool, x, aim); x.out(); }
            if (f.tool.equals("claws")) for (int i = -1; i <= 1; i++) x.box("bone", i * 1.1, -8.6, .8, .7, 3.4, .8);
            x.out(); x.out();
        }
        x.in(0, 12, .2).ry(yaw).rx(pitch - f.hunch);
        head(f, m, x);
        x.out(); x.out(); x.out();
    }

    private static void torso(Fit f, LivingEntity m, Pix x, double go) {
        String w = f.wear, t = f.trim;
        if (w.contains("belt")) { x.box("dark", 0, -.2, 0, 8, 1.8, 4.7); x.box(t, 0, -.3, 2.4, 2.2, 2.1, .6); x.box("dark", -3.4, -3, 1.4, 2, 3, 2); }
        if (w.contains("straps")) for (int e = -1; e <= 1; e += 2) { x.in(0, 6, 2.6 * e).rz(.72 * e); x.box("dark", 0, -6.4, 0, 1.6, 12.8, .6); x.out(); }
        if (w.contains("shoulders")) for (int e = -1; e <= 1; e += 2) { x.in(5.8 * e, 10.6, 0).rz(-.18 * e); x.box(t, 0, 0, 0, 5.4, 2.6, 5.6); x.box(t, .8 * e, 2.4, 0, 2.6, 1.6, 2.6); x.out(); }
        if (w.contains("plates")) { x.box(t, 0, 6, 2.5, 6.4, 4.6, 1); x.box(t, 0, 1.4, 2.3, 4.6, 3.4, .8); for (int e = -1; e <= 1; e += 2) x.box("iron", 2.6 * e, 9.4, 3, .9, .9, .5); }
        if (w.contains("ribs")) for (int i = 0; i < 3; i++) { x.box("bone", 0, 5.6 + i * 2.1, 2.5, 7 - i % 2, 1, .8); x.box(m("#0c0a0e"), 0, 6.7 + i * 2.1, 2.45, 5.6, .9, .4); }
        if (w.contains("quiver")) { x.in(1.4, 3, -3.4).rz(-.35); x.box("dark", 0, 0, 0, 3.6, 8.6, 3); for (int i = 0; i < 3; i++) { x.box("plank", i - 1, 8, 0, .5, 3, .5); x.box("wool", i - 1, 10, 0, .9, 1.6, .9); } x.out(); }
        if (w.contains("pack")) { x.box("#7a5a38", 0, 2, -4, 7, 7.4, 4); x.box(t, 0, 9, -4, 8.4, 2.6, 3.4); }
        if (w.contains("tank")) { for (int e = -1; e <= 1; e += 2) { x.box("copper", 2 * e, 2.4, -3.8, 3.2, 8, 3.2); x.box("iron", 2 * e, 10, -3.8, 2, 1.4, 2); } Kit.smoke(x, "#d8d8e0", 3, 0, 12, -3.8, 5, 12, .8, .3); }
        if (w.contains("lamp")) { x.box("gold", 3, 1, 3, 2, 2.6, 2); x.box(lit("#ffd84a"), 3, 1.5, 3, 2.2, 1.4, 2.2); x.glow("#ffc84a", 3, 2, 4, 22, .4); }
        if (w.contains("scarf")) { x.box(t, 0, 10.4, 0, 6.6, 2.2, 6); x.in(2, 10.6, -2.6).rx(.5 + go * .5 + x.sn(5, .12)); x.box(t, 0, -6, 0, 2, 6, .8); x.out(); }
        if (w.contains("wraps")) for (int i = 0; i < 4; i++) { x.in(0, 1 + i * 2.7, 0).rz(i % 2 == 0 ? .16 : -.12); x.box(t, 0, 0, 0, 8.2 + i * .2, 1, 5.2); x.out(); }
        if (w.contains("rags")) for (int i = -1; i <= 1; i++) { x.in(i * 2.6, .4, 2.3).rx(-.1 + x.sn(3, .1, i)); x.box(t, 0, -3 - (i & 1), 0, 2, 3.6 + (i & 1), .5); x.out(); }
        if (w.contains("weed")) for (int i = 0; i < 4; i++) { x.in(-3 + i * 2, 11, 2.6 - i % 2 * 5).rx(x.sn(2, .16, i)); x.box("green_wool", 0, -7 - i % 2 * 2, 0, 1.1, 8, .6); x.out(); }
        if (w.contains("roots")) for (int i = 0; i < 4; i++) { x.in(-3 + i * 2.2, 9 - i % 2 * 4, 2.4).rz(i * .5 - .7); x.box("log", 0, -4, 0, 1, 5, 1); x.out(); }
        if (w.contains("mushroom")) for (int i = 0; i < 3; i++) { x.in(-3.4 + i * 3.1, 11.4, -1.4 + i % 2 * 2); x.box("mushroom_stem", 0, 0, 0, 1, 1.8, 1); x.box("red_mushroom_block", 0, 1.6, 0, 3 - i % 2, 1.4, 3 - i % 2); x.out(); }
        if (w.contains("totem")) { x.box("bone", 0, 8.4, 2.7, 6, .8, .6); for (int i = -1; i <= 1; i++) x.box(i == 0 ? lit("#ffd84a") : m("bone"), i * 2, 6, 2.8, 1, 2.6, .8); }
        if (w.contains("shards")) for (int i = 0; i < 5; i++) { x.in(-4 + i * 2, 9 + x.sn(1.4, .5, i), -3.2).rx(-.5).rz((i - 2) * .3); x.box(lit(f.eye).fade(.8), 0, 0, 0, 1.2, 4 + i % 2 * 2, 1.2); x.out(); }
        if (w.contains("cloak")) cloak(x, f.coat, go, m);
    }

    /** Плащ із трьох смуг, що відстають від кроку. */
    static void cloak(Pix x, String c, double go, LivingEntity m) {
        for (int i = -1; i <= 1; i++) {
            x.in(i * 3, 11.6, -2.7).rx(.1 + go * .5 + x.sn(2.6, .05, i * .7)).rz(i * .04);
            x.box(c, 0, -8, 0, 3.4, 8.4, .9);
            x.in(0, -8, 0).rx(-go * .16 + x.sn(3.2, .07, i)); x.box(c, 0, -7 - (i & 1), 0, 3.5, 7.2 + (i & 1), .9); x.out(); x.out();
        }
        x.box(c, 0, 10.6, -.2, 9.4, 2, 6);
    }

    private static void head(Fit f, LivingEntity m, Pix x) {
        String w = f.wear, t = f.trim;
        boolean ill = w.contains("robe") && f.skin.contains("d8a888"), blink = (x.t * .4 + m.getId() * .37) % 1 > .96;
        x.box(f.skin, 0, 0, 0, 7.6, 7.8, 7.6);
        if (f.skin.startsWith("skin")) { x.box(f.skin, 0, 2, 4.2, 1.5, 2.4, 1); }
        x.box("#4a2620", 0, .8, 3.8, 2.8, .7, .2);
        for (int e = -1; e <= 1; e += 2) {
            if (!blink) x.box(lit(f.eye), 1.9 * e, 3.8, 3.8, 1.7, 1.2, .4);
            x.in(1.9 * e, 5.4, 3.9).rz(ill ? 0 : -.28 * e); x.box(w.contains("ribs") ? f.skin : "#2a1e1a", 0, 0, 0, 2.6, .8, .6); x.out();
        }
        if (w.contains("hood")) { x.box(f.coat, 0, 6.6, -.4, 9, 2, 9); x.box(f.coat, 0, -.4, -4, 9, 8, 1.4); for (int e = -1; e <= 1; e += 2) x.box(f.coat, 4.2 * e, -.4, -.6, 1.2, 8, 8.4); x.in(0, 7, -4.4).rx(-.6); x.box(f.coat, 0, 0, 0, 5, 4, 3); x.out(); }
        if (w.contains("hat")) { x.box("dark", 0, 6.6, 0, 13, 1, 13); x.box("dark", 0, 7.4, 0, 8, 4, 8); x.box(t, 0, 7.4, 0, 8.4, 1.2, 8.4); }
        if (w.contains("cap")) { x.box(t, 0, 6.4, -.2, 8.6, 2.6, 8.6); x.box(t, 0, 8.6, -.6, 6, 1.4, 6); }
        if (w.contains("helm")) { x.box(t, 0, 5.8, 0, 8.6, 3, 8.6); x.box(t, 0, 8.6, 0, 5, 1.2, 6); x.box(t, 0, 2.4, 4.3, 1.4, 4, .8); for (int e = -1; e <= 1; e += 2) x.box(t, 4.2 * e, 1.4, -.6, 1, 5, 5); }
        if (w.contains("horns")) for (int e = -1; e <= 1; e += 2) { x.in(3.4 * e, 6.6, .6).rz(-.7 * e); x.box("bone", 0, 0, 0, 1.8, 3.6, 1.8); x.in(0, 3.4, 0).rz(.8 * e); x.box("bone", 0, 0, 0, 1.2, 3.4, 1.2); x.out(); x.out(); }
        if (w.contains("mask")) x.box(t, 0, -.4, .3, 8.2, 3.2, 8.2);
        if (w.contains("tusks")) { x.box(f.skin, 0, .4, 4.4, 4.6, 3, 1.8); for (int e = -1; e <= 1; e += 2) { x.box("bone", 2.3 * e, .8, 4.8, .9, 2.4, .9); x.in(4.2 * e, 5, 0).rz(-.5 * e); x.box(f.skin, 0, -4, 0, 1, 4.4, 3); x.out(); } }
        if (w.contains("beard")) { x.box("#6a4428", 0, -2.4, 3.4, 6, 4.2, 1.8); x.box("#6a4428", 0, -4, 3.4, 3.4, 2, 1.4); }
        if (w.contains("mushroom")) { x.box("moss", 0, 7, 0, 8, 1.4, 8); x.box("mushroom_stem", 1.6, 8, 0, 1.4, 2, 1.4); x.box("red_mushroom_block", 1.6, 9.6, 0, 4.6, 1.8, 4.6); }
        if (w.contains("totem")) { x.box("dark", 0, -.6, 4.2, 8.6, 9.6, 1.2); for (int e = -1; e <= 1; e += 2) { x.box(lit(f.eye), 2 * e, 4, 4.9, 1.8, 1.8, .4); x.in(2.4 * e, 9, 4).rz(-.35 * e); x.box("hay", 0, 0, 0, 1.6, 6, .8); x.out(); } x.box("red", 0, 1.4, 4.9, 4.4, 1.2, .4); x.in(0, 9, 4); x.box("red", 0, 0, 0, 1.6, 7, .8); x.out(); }
        if (w.contains("lamp") && w.contains("helm")) { x.box("gold", 0, 7, 4.6, 2.4, 2.4, 1); x.box(lit("#fff0b0"), 0, 7.4, 5, 1.6, 1.6, .6); }
        if (w.contains("rags")) for (int i = 0; i < 5; i++) x.box(i % 2 == 0 ? "#2e2820" : "#3e342a", -3.2 + i * 1.6, 6 + i % 2 * .6, -.6, 1.7, 2.4, 8.4);
    }

    static void tool(String t, Pix x, boolean aim) {
        switch (t) {
            case "axe" -> { x.in(0, 0, 0).rx(1.45); x.box("dark", 0, -4, 0, 1.3, 17, 1.3); x.box("iron", 0, 9, 1.8, 1.4, 4.6, 3); x.box("light_gray_wool", 0, 8, 3.8, .8, 6.6, 1.4); x.box("iron", 0, 10, -1.2, 1.4, 2.4, 1.6); x.out(); }
            case "sword" -> { x.in(0, 0, 0).rx(1.4); x.box("dark", 0, -2.4, 0, 1.2, 4, 1.2); x.box("gold", 0, 1.4, 0, 1.4, 1.2, 5); x.box("iron", 0, 2.6, 0, .9, 13, 2.4); x.box("iron", 0, 15.4, .4, .9, 1.6, 1.2); x.out(); }
            case "hammer" -> { x.in(0, 0, 0).rx(1.45); x.box("dark", 0, -4, 0, 1.4, 16, 1.4); x.box("anvil", 0, 10, 0, 4.4, 4.6, 7.4); x.box("iron", 0, 10.4, 3.9, 4.8, 3.8, 1); x.out(); }
            case "spear" -> { x.in(0, 0, 0).rx(aim ? 1.5 : .25); x.box("plank", 0, -9, 0, 1, 24, 1); x.box("iron", 0, 15, 0, 1.8, 3, .8); x.box("iron", 0, 17.6, 0, .9, 2.2, .7); x.box("red", 0, 13.6, 0, 1.6, 1.4, 1.6); x.out(); }
            case "staff" -> { x.in(0, 0, 0).rx(.5); x.box("dark", 0, -9, 0, 1.2, 22, 1.2); x.box("gold", 0, 12, 0, 3, 1.2, 3); x.in(0, 15.4, 0).ry(x.t * 2).rx(.6); x.box(lit("#c8a0ff"), 0, -1.4, 0, 2.8, 2.8, 2.8); x.out(); x.glow("#a86aff", 0, 15, 0, 34, aim ? .9 : .45); x.out(); }
            case "torch" -> { x.in(0, 0, 0).rx(1.0); x.box("dark", 0, -3, 0, 1.6, 11, 1.6); x.box("coal_block", 0, 7, 0, 2.6, 2.6, 2.6); x.fire(0, 8.6, 0, .5); x.out(); }
            case "lantern" -> { x.in(0, -1, 0).rx(1.4 + x.sn(2, .1)); x.box("chain", 0, -3, 0, .6, 3, .6); x.box("gold", 0, -8, 0, 3.6, .8, 3.6); x.box(lit("#ffd88a"), 0, -7.4, 0, 2.8, 3.6, 2.8); x.box("gold", 0, -3.9, 0, 3.6, 1, 3.6); x.glow("#ffc86a", 0, -5.6, 0, 60, .8); x.out(); }
            case "bow" -> { x.in(0, -1, 0).rx(1.57); for (int e = -1; e <= 1; e += 2) { x.in(0, 0, 1).rx(.35 * e); x.box("dark", 0, e > 0 ? 0 : -8, 0, 1, 8, 1.2); x.out(); } x.box("wool", 0, -7.4, aim ? -2.6 : -1.6, .3, 14.8, .3); if (aim) x.box("plank", 0, 0, 1, .5, .5, 11); x.out(); }
            case "crossbow" -> { x.in(0, -1.4, 0).rx(1.57); x.box("dark", 0, -.6, 2.4, 1.6, 1.8, 11); x.box("iron", 0, .2, 7, 11, 1, 1.2); x.box("wool", 0, .4, aim ? 2.4 : 5.4, 9, .3, .3); if (aim) x.box("plank", 0, 1.2, 5, .6, .6, 8); x.out(); }
            default -> { }
        }
    }

    // ── звірі й потвори ────────────────────────────────────────────────────

    static void crawler(LivingEntity m, Pix x, float pt, String shell, String belly, String eye, double k) {
        double w = m.walkAnimation.position(pt) * 1.4;
        x.in(0, 0, 0).size(k);
        for (int i = 0; i < 5; i++) {
            double s = Math.sin(w - i * .9 + x.t * 3) * .9, r = 1 - Math.abs(i - 1.4) * .16;
            x.in(s, 1.2, 4 - i * 2.8).ry(s * .2);
            x.box(belly, 0, 0, 0, 4 * r, 1.4, 2.6); x.box(shell, 0, 1.2, 0, 5 * r, 2.4 * r, 3); x.box(shell, 0, 3 * r, -.4, 1.2, 1.4, 1.2);
            for (int e = -1; e <= 1; e += 2) { x.in(2.2 * r * e, 1.2, 0).rz(-(.7 + Math.sin(w * 2 + i * 1.4 + e) * .3) * e); x.box(belly, 0, -2.4, 0, .7, 2.6, .7); x.out(); }
            if (i == 0) { for (int e = -1; e <= 1; e += 2) { x.box(lit(eye), 1.2 * e, 1.8, 1.6, 1, 1, .4); x.in(.9 * e, .8, 1.8).ry(-.4 * e + x.sn(8, .2) * e); x.box("bone", 0, 0, 1, .6, .7, 2); x.out(); } x.glow(eye, 0, 2, 2, 12, .5); }
            x.out();
        }
        x.out();
    }

    static void spider(LivingEntity m, Pix x, float pt, String fur, String trim, String eye, double k) {
        double w = m.walkAnimation.position(pt) * .9, go = Math.min(1, m.walkAnimation.speed(pt) * 1.4);
        x.in(0, 8 * k, 0).size(k);
        x.box(fur, 0, -3, 1, 7, 6, 7); x.box(fur, 0, -3.4 + x.sn(2, .3), -8, 10, 8.4, 11); x.box(trim, 0, 4.6, -8, 4, 1, 8); x.box(trim, 0, 1, -14, 3, 3, 1.4);
        x.in(0, 0, 5); x.box(fur, 0, -2.6, 2, 6, 5, 5);
        for (int i = 0; i < 6; i++) x.box(lit(eye), (i % 3 - 1) * 1.8 + (i > 2 ? .4 : 0), i > 2 ? 1.2 : -.4, 4.6, i > 2 ? .8 : 1.2, i > 2 ? .8 : 1.2, .4);
        for (int e = -1; e <= 1; e += 2) { x.in(1.4 * e, -2, 4.4).rx(.3 + x.sn(6, .14, e)); x.box("bone", 0, -3, 0, .9, 3.2, .9); x.out(); }
        x.out();
        for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 4; i++) {
            double s = Math.sin(w + i * 1.57 + (e > 0 ? 3.14 : 0)) * go;
            x.in(3 * e, 0, 3 - i * 2).ry((-(i - 1.5) * .42 + s * .3) * -e).rz((.62 + Math.max(0, s) * .3) * e);
            x.box(fur, 5 * e, -.8, 0, 10, 1.7, 1.7); x.in(9.6 * e, 0, 0).rz(-1.75 * e); x.box(trim, 6.6 * e, -.6, 0, 13.4, 1.2, 1.2); x.out(); x.out();
        }
        x.out();
    }

    static void cube(LivingEntity m, Pix x, float pt) {
        double s = m.getBbHeight() * 16 / m.getScale(), up = m.onGround() ? 0 : Mth.clamp(m.getDeltaMovement().y * 1.6, -.3, .5), n = 5;
        x.in(0, 0, 0).size(1 - up * .3, 1 + up * .6, 1 - up * .3);
        x.box(lit("#ff7a1a"), 0, s * .1, 0, s * .8, s * .78, s * .8);
        for (int i = 0; i < n; i++) { double gap = (up > 0 ? up * 5 : 0) + .4 + x.sn(2, .3, i); x.in(0, i * (s / n + gap * .3), 0).ry(x.sn(1.2, .06, i)); x.box(i == n - 1 ? "blackstone" : i % 2 == 0 ? "basalt" : "magma", 0, 0, 0, s * (1 - Math.abs(i - 1.6) * .05), s / n - .8, s * (1 - Math.abs(i - 1.6) * .05)); x.out(); }
        for (int e = -1; e <= 1; e += 2) { x.in(s * .23 * e, s * .56, s * .5).rz(-.3 * e); x.box(lit("#ffe88a"), 0, 0, 0, s * .2, s * .13, .8); x.out(); }
        for (int i = -1; i <= 1; i++) x.box(lit("#ffb03a"), i * s * .17, s * .26 + (i & 1) * s * .04, s * .5, s * .15, s * .09, .7);
        x.glow("#ff7a1a", 0, s * .5, 0, s * 2.4, .4);
        for (int i = 0; i < 4; i++) { double q = x.loop(i, .7); x.spark("#ffb03a", (rnd(i, 1) - .5) * s, s + q * 14, (rnd(i, 2) - .5) * s, 1.4 * (1 - q)); }
        x.out();
    }

    static void blaze(LivingEntity m, Pix x, float pt, String rod, String hot, String glow) {
        x.in(0, x.sn(2, 1.5, m.getId()), 0);
        x.in(0, 22, 0).rx(Math.toRadians(m.getViewXRot(pt))); x.box(rod, 0, -.6, 0, 7.4, 7.4, 7.4); x.box("coal_block", 0, 1, 3.6, 5.4, 4, .6);
        for (int e = -1; e <= 1; e += 2) { x.in(1.7 * e, 3, 4).rz(-.25 * e); x.box(lit("#fff0a0"), 0, 0, 0, 1.8, 1.2, .5); x.out(); x.in(3 * e, 6.4, 0).rz(-.4 * e); x.box(rod, 0, 0, 0, 1.4, 4, 1.4); x.out(); }
        for (int i = 0; i < 5; i++) { double q = x.loop(i, 1.1); x.box(lit(i % 2 == 0 ? hot : glow).fade(.9 - q * .5), (rnd(i, 1) - .5) * 5, 6 + q * 7, (rnd(i, 2) - .5) * 5, 2.4 * (1 - q) + .6, 3, 2.4 * (1 - q) + .6); }
        x.out();
        x.box(lit(hot), 0, 8, 0, 3.6 + x.sn(6, .5), 13, 3.6 + x.sn(6, .5)); x.box(lit(glow), 0, 4, 0, 2.4, 5, 2.4);
        for (int j = 0; j < 3; j++) for (int i = 0; i < 4; i++) { double a = x.t * (1.6 - j * .5) * (j % 2 == 0 ? 1 : -1) + i * 1.571 + j; x.in(Math.cos(a) * (8 - j * 1.6), 14 - j * 6 + x.sn(3, 1, i + j), Math.sin(a) * (8 - j * 1.6)).ry(-a).rz(.2); x.box(rod, 0, 0, 0, 2, 8, 2); x.box(lit(hot), 0, 7.6, 0, 1.4, 1.2, 1.4); x.out(); }
        x.glow(glow, 0, 14, 0, 74, .6);
        x.out();
    }

    static void flyer(LivingEntity m, Pix x, float pt, String skin, String bone, String eye, double k) {
        double f = Math.sin(x.t * 7 + m.getId()), g = Math.sin(x.t * 7 + m.getId() - .9);
        x.in(0, 6 + f * 1.4, 0).rx(Math.toRadians(m.getViewXRot(pt)) * .7).size(k);
        x.box(bone, 0, -2, 0, 5, 4, 12); x.box(skin, 0, 1.6, -1, 3, 1.4, 11);
        x.in(0, 0, 6).rx(-.1 - f * .06); x.box(bone, 0, -1.6, 2.6, 5, 4, 6); x.box(bone, 0, -2.4, 6, 3, 1.6, 4); for (int e = -1; e <= 1; e += 2) { x.box(lit(eye), 1.7 * e, .6, 5.4, 1.4, 1.2, .8); x.in(1.8 * e, 2, 0).rx(-.7); x.box("bone", 0, 0, 0, 1, 4, 1); x.out(); x.box("bone", .9 * e, -3.4, 7.4, .6, 1.4, .6); } x.out();
        for (int e = -1; e <= 1; e += 2) {
            x.in(2.4 * e, .6, 1).rz(f * .5 * e); x.box(bone, 6 * e, 0, 4, 12, 1.4, 1.6); x.box(skin, 6 * e, .2, -1.6, 12, .5, 10);
            x.in(12 * e, 0, 0).rz(g * .55 * e); x.box(bone, 6 * e, 0, 4, 12, 1.1, 1.3); x.box(skin, 5 * e, .2, -.4, 10, .4, 8); x.box("bone", 12 * e, 0, 5, 1, .8, 2.6); x.out(); x.out();
        }
        for (int i = 0; i < 3; i++) { x.in(0, 0, -6 - i * 4).rx(x.sn(4, .12, i)); x.box(i == 2 ? skin : bone, 0, -.6, -2, i == 2 ? 5 : 2 - i * .4, 1, 4.4); x.out(); }
        x.out();
    }

    static void imp(LivingEntity m, Pix x, float pt) {
        double f = Math.sin(x.t * 22) * .7;
        x.in(0, 5 + x.sn(3, 1, m.getId()), 0).rx(.35).size(.8);
        x.box(lit("#b8c8ff").fade(.86), 0, 0, 0, 3.6, 6, 2.4); x.box(lit("#8a9ae8").fade(.7), 0, -4, 0, 2.4, 4, 1.8); x.box(lit("#6a7ad8").fade(.5), 0, -7, -.6, 1.4, 3.4, 1.2);
        x.in(0, 6, 0).rx(-.3); x.box(lit("#d8e0ff").fade(.95), 0, 0, 0, 5, 4.6, 5); for (int e = -1; e <= 1; e += 2) { x.box(lit("#2a1a5a"), 1.2 * e, 1.6, 2.5, 1.2, 1.4, .4); x.in(2.2 * e, 3.6, 0).rz(-.6 * e); x.box(lit("#8a9ae8"), 0, 0, 0, 1, 3.4, 1); x.out(); } x.out();
        for (int e = -1; e <= 1; e += 2) { x.in(1.2 * e, 4, -1.4).ry(f * e).rz(-.5 * e); x.box(lit("#e8f0ff").fade(.6), 4 * e, -1, 0, 8, 5, .4); x.out(); x.in(2.4 * e, 5, 0).rx(-1.2); x.box(lit("#b8c8ff"), 0, -4, 0, 1.2, 4.2, 1.2); if (e < 0) { x.in(0, -4, 0).rx(1.5); x.box("iron", 0, 0, 0, .7, 7, 1.4); x.out(); } x.out(); }
        x.glow("#8a9aff", 0, 3, 0, 34, .4);
        x.out();
    }

    /** Бочка з порохом на ніжках: що ближче вибух, то дужче тремтить і горить ґніт. */
    static void bomb(LivingEntity m, Pix x, float pt) {
        double swell = m instanceof net.minecraft.world.entity.monster.Creeper c ? c.getSwelling(pt) : 0, w = m.walkAnimation.position(pt) * .8, go = Math.min(1, m.walkAnimation.speed(pt));
        x.in(x.sn(50, swell), 0, 0);
        for (int e = -1; e <= 1; e += 2) { x.in(3 * e, 6, 0).rx(Math.sin(w) * e * .9 * go); x.box("dark", 0, -6, 0, 2.2, 6, 2.2); x.box("iron", 0, -6, 1, 3, 1.6, 4.4); x.out(); }
        x.in(0, 6, 0).rz(Math.sin(w) * .1 * go).size(1 + swell * .3);
        x.box("tnt_side", 0, 0, 0, 11, 14, 11); x.box("barrel_side", 0, 1, 0, 12, 2, 12); x.box("barrel_side", 0, 11, 0, 12, 2, 12); x.box("barrel_top", 0, 14, 0, 9, 1, 9);
        for (int e = -1; e <= 1; e += 2) { x.in(2.6 * e, 7.4, 5.8).rz(-.35 * e); x.box(lit(swell > .1 ? "#ffffff" : "#ffd84a"), 0, 0, 0, 2.6, 2, .5); x.out(); }
        for (int i = -2; i <= 2; i++) x.box("#1a0c0a", i * 1.3, 4.4 + (i & 1) * .8, 5.7, 1.4, 1, .5);
        x.in(1, 15, 0).rz(-.3); x.box("#c8b088", 0, 0, 0, .9, 5 - swell * 3, .9); double y = 5 - swell * 3; x.box(lit("#ffd84a"), 0, y, 0, 1.8, 1.8, 1.8); x.glow("#ffb03a", 0, y + 1, 0, 24 + 40 * swell, .7); for (int i = 0; i < 5; i++) { double q = x.loop(i, 2); x.spark("#ffd84a", (rnd(i, 1) - .5) * 9 * q, y + q * 8, (rnd(i, 2) - .5) * 9 * q, 1.4 * (1 - q)); } x.out();
        x.out(); x.out();
    }

    /** Перегрітий котел на коротких ногах. */
    static void boiler(LivingEntity m, Pix x, float pt) {
        double swell = m instanceof net.minecraft.world.entity.monster.Creeper c ? c.getSwelling(pt) : 0, w = m.walkAnimation.position(pt) * .8, go = Math.min(1, m.walkAnimation.speed(pt));
        x.in(x.sn(46, swell), 0, 0);
        for (int e = -1; e <= 1; e += 2) for (int j = -1; j <= 1; j += 2) { x.in(3.4 * e, 6, 3 * j).rx(Math.sin(w) * e * j * .8 * go); x.box("anvil", 0, -6, 0, 2.4, 6, 2.4); x.box("copper", 0, -6, .4, 3.2, 1.6, 3.6); x.out(); }
        x.in(0, 6, 0).size(1 + swell * .3);
        x.box("copper", 0, 0, 0, 12, 13, 12); x.box("verd", 0, 3, 0, 12.8, 1.4, 12.8); x.box("verd", 0, 10, 0, 12.8, 1.4, 12.8); x.box("copper", 0, 13, 0, 8, 2.4, 8); x.box("iron", 2, 15, -1, 2.4, 5, 2.4);
        x.box("anvil", 0, 4.8, 6.1, 8, 4.6, 1); for (int i = -1; i <= 1; i++) x.box(Kit.hot(.5 + swell * .5), i * 2.2, 5.2, 6.6, 1.4, 3.6, .4);
        for (int e = -1; e <= 1; e += 2) { x.box("iron", 3 * e, 10.4, 6.2, 3.4, 2.4, .8); x.box(lit(swell > .1 ? "#ffffff" : "#ffb03a"), 3 * e, 11, 6.6, 2, 1.2, .4); }
        Kit.smoke(x, "#e8e8f0", 5, 2, 19, -1, 5, 20, .7 + swell, .5); x.glow("#ff7a2a", 0, 7, 7, 40 + swell * 60, .4 + swell * .5);
        x.out(); x.out();
    }
}
