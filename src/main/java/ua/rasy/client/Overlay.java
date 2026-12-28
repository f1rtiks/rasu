package ua.rasy.client;

import com.cyberday1.neoorigins.client.*;
import com.mojang.blaze3d.platform.*;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.io.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.*;
import ua.rasy.client.OverlayConfig.Place;
import ua.rasy.client.gfx.*;

/** Оверлей навичок і мани: збирає стан у гравця, шукає місце на екрані й малює вибраний варіант. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
public final class Overlay {
    /** Активна навичка раси: вузол дерева, здібність NeoOrigins і закляття Iron's Spells (або порожньо). */
    private record Active(String node, String power, String spell) {}

    /** Активні навички рас за номером у races.json. */
    private static final Map<Integer, List<Active>> ACTIVE = Map.of(0, List.of(
            new Active("ray", "upyr/ray", "irons_spellbooks:ray_of_siphoning"),
            new Active("step", "upyr/blood_step", "irons_spellbooks:blood_step"),
            new Active("devour", "upyr/devour", "irons_spellbooks:devour"),
            new Active("bat", "upyr/bat_form", "")), 1, List.of(
            new Active("root", "mavka/root", "irons_spellbooks:root"),
            new Active("bless", "mavka/blessing", "irons_spellbooks:blessing_of_life"),
            new Active("oak", "mavka/oakskin", "irons_spellbooks:oakskin")));

    /** Решті рас список складає їхній опис: закляття й активні навички, вузол дерева зветься так само, як здібність. */
    private static List<Active> actives(int race) {
        if (ACTIVE.containsKey(race) || !(Kins.at(race) instanceof ua.rasy.folk.Folk f)) return ACTIVE.getOrDefault(race, List.of());
        return f.skills.stream().filter(s -> !s.spell.isEmpty() || f.isActive(s)).map(s -> { String n = Races.ALL[race].nodes[s.index].id(); return new Active(n, f.id + "/" + n, s.spell); }).toList();
    }

    /** Перезарядки активних навичок без закляття: вузол → {кінець перезарядки, уся перезарядка, кінець дії} у тактах світу. */
    private static final Map<Integer, long[]> COOL = new HashMap<>();

    public static void cool(RasyNet.Cool c) {
        long now = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
        COOL.put(c.node(), new long[]{now + c.left(), c.all(), now + c.on()});
    }

    private static final ResourceLocation MAX_MANA = ResourceLocation.parse("irons_spellbooks:max_mana"), MANA_BAR = ResourceLocation.parse("irons_spellbooks:mana_overlay"),
            SPELL_BAR = ResourceLocation.parse("irons_spellbooks:spell_bar");
    private static final int HOTBAR = 91;
    private static final KeyMapping MENU = new KeyMapping("key.rasy.overlay", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_I, "key.categories.rasy");

    private static final Hud.Data DATA = new Hud.Data(), DEMO = new Hud.Data();
    private static final List<Active> LIST = new ArrayList<>();
    /** Чужі закляття зі значками, які вже прочитано з ресурсів; ключ — id і назва. */
    private static final Map<String, Hud.Spell> SPELLS = new HashMap<>();
    private static int tier, race;
    private static long undyingEnd;
    private static int undyingAll;
    private static boolean bat;
    private static boolean[] held = new boolean[0];
    private static boolean heldCast;
    /** Який спосіб касту сервер уже знає; null — ще жодного. */
    private static Boolean told;

    private static Sheet sheet;
    private static Hud hud;
    private static double clock, painted;
    private static long last;
    private static String boxKey = "";
    private static int[] box;
    private static int boss, bossNow;
    /** Прямокутник оверлея на екрані та його справжній розмір після вписування. */
    private static Spot spot;

    /** Де малювати: зсув полотна, масштаб і межі намальованого на екрані. */
    record Spot(double x, double y, double z, double x0, double y0, double x1, double y1, boolean raised) {
        boolean over(double px, double py) { return px >= x0 - 2 && py >= y0 - 2 && px < x1 + 2 && py < y1 + 2; }
    }

    // ── стан гравця ────────────────────────────────────────────────────────

    /** Невмирущий і форма кажана, як їх бачить сервер. */
    public static void status(RasyNet.Status u) {
        bat = u.bat();
        undyingAll = u.all();
        undyingEnd = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime() + u.left();
    }

    /** Сервер надіслав, що стоїть у колі: Iron's Spells сам його не перечитує, поки не зміниться спорядження. */
    public static void innate(List<Wheel.Entry> list) {
        Wheel.mine(list);
        ClientMagicData.updateSpellSelectionManager();
    }

    /** Клавіша Iron's Spells за коротким id або null. */
    private static KeyMapping iron(String id) {
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) if (k.getName().equals("key.irons_spellbooks." + id)) return k;
        return null;
    }

    static String ironKey(String id) { KeyMapping k = iron(id); return k == null ? "?" : k.getTranslatedKeyMessage().getString(); }

    private static int tierNow() {
        for (ResourceLocation o : ClientOriginState.getOrigins().values()) for (Kin k : Kins.ALL) if (k.tier(o) > 0) return k.tier(o);
        return 0;
    }

    /** Раз на такт: склад навичок, клавіші, ціни й натискання. */
    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        while (MENU.consumeClick()) if (mc.screen == null) mc.setScreen(new OverlayScreen(null));
        if (told == null || told != OverlayConfig.WHEEL.get()) {
            told = OverlayConfig.WHEEL.get();
            PacketDistributor.sendToServer(new RasyNet.Action(RasyNet.WHEEL, told ? 1 : 0));
        }
        int now = tierNow(), kin = Math.max(0, InventoryButton.race());
        if (now != tier || kin != race) {
            tier = now;
            race = kin;
            fill(DATA, LIST, race, tier);
            held = new boolean[LIST.size()];
            sync(0, true);
        }
        if (tier == 0) return;
        DATA.max = mana(mc.player);
        boolean wheel = !Wheel.mine().isEmpty();
        String picked = picked();
        KeyMapping cast = wheel ? iron("spellbook_cast") : null;
        for (int i = 0; i < LIST.size(); i++) {
            Active a = LIST.get(i);
            Hud.Skill s = DATA.skills.get(i);
            int slot = i;
            for (var k : ClientAbilitySlots.get()) if (k.powerId().equals(Rasy.id(a.power))) slot = k.slot();
            s.key = wheel ? "" : brief(AbilitySlotKeys.keyNameOrLabel(slot));
            s.picked = wheel && Wheel.skill(picked) == node(a.node);
            if (!a.spell.isEmpty()) s.cost = SpellRegistry.getSpell(a.spell).getManaCost(EvoScreen.level(DATA.race, a.node));
            KeyMapping key = AbilitySlotKeys.mappingFor(slot);
            boolean down = key != null && key.isDown();
            if (down && !held[i] && !wheel) deny(s);
            if (down && !held[i] && cast != null && !key.getKey().equals(cast.getKey()))
                Speech.line(new RasyNet.Line(Rasy.t("wheel.keys", ironKey("spell_wheel"), ironKey("spellbook_cast")), Say.PLAIN, 0));
            held[i] = down;
            if (s.picked && cast != null && cast.isDown() && !heldCast) deny(s);
        }
        heldCast = cast != null && cast.isDown();
        spells(mc.player);
    }

    /** Каст не вийде: навичка смикається, а якщо бракує мани, блимає й мана. */
    private static void deny(Hud.Skill s) {
        if (s.on) return;
        if (s.left > 0) s.deny = .35;
        else if (ClientMagicData.getPlayerMana() < s.cost) { s.deny = .35; DATA.miss = .5; }
    }

    /** Закляття, вибране в колі Iron's Spells, або порожньо. */
    private static String picked() {
        SpellSelectionManager all = ClientMagicData.getSpellSelectionManager();
        int i = all == null ? -1 : all.getGlobalSelectionIndex();
        return i < 0 || i >= all.getAllSpells().size() ? "" : all.getAllSpells().get(i).spellData.getSpell().getSpellId();
    }

    /** Закляття з книги, зброї та спорядження у тому порядку, у якому їх гортає Iron's Spells. */
    private static void spells(LocalPlayer p) {
        SpellSelectionManager all = OverlayConfig.SPELLS.get() ? ClientMagicData.getSpellSelectionManager() : null;
        // вроджені закляття оверлей уже показує своїми комірками
        var options = all == null ? List.<SpellSelectionManager.SelectionOption>of() : all.getAllSpells().stream().filter(o -> Wheel.skill(o.spellData.getSpell().getSpellId()) < 0).toList();
        int at = all == null ? -1 : all.getGlobalSelectionIndex(), sel = at < 0 || at >= all.getAllSpells().size() ? -1 : options.indexOf(all.getAllSpells().get(at)), from = Math.max(0, Math.min(sel - Hud.SPELLS + 1, options.size() - Hud.SPELLS));      // якщо їх забагато, вибране все одно видно
        List<Hud.Spell> now = new ArrayList<>();
        for (var o : options.subList(from, Math.min(options.size(), from + Hud.SPELLS))) {
            AbstractSpell spell = o.spellData.getSpell();
            var title = spell.getDisplayName(p);
            String name = title.getStyle().isObfuscated() ? "???" : title.getString();
            Hud.Spell s = SPELLS.computeIfAbsent(spell.getSpellId() + "|" + name, k -> new Hud.Spell(spell.getSpellId(), name, pixels(spell.getSpellIconResource())));
            s.cost = o.getCastSource().consumesMana() ? spell.getManaCost(spell.getLevelFor(o.spellData.getLevel(), p)) : 0;
            if (!DATA.spells.contains(s)) cool(s, s.id, false, 0, true);
            now.add(s);
        }
        DATA.spells.clear();
        DATA.spells.addAll(now);
        DATA.picked = sel < 0 ? -1 : sel - from;
    }

    /** Значок закляття 16×16 з ресурсів самого Iron's Spells чи його доповнення. */
    private static int[] pixels(ResourceLocation id) {
        int[] o = new int[256];
        Arrays.fill(o, 0xFF6A5A80);
        var file = Minecraft.getInstance().getResourceManager().getResource(id);
        if (file.isEmpty()) return o;
        try (InputStream in = file.get().open(); NativeImage m = NativeImage.read(in)) {
            int side = Math.min(m.getWidth(), m.getHeight());       // анімований значок — стовпчик кадрів, беремо перший
            for (int i = 0; i < 256; i++) {
                int q = m.getPixelRGBA(i % 16 * side / 16, i / 16 * side / 16);
                o[i] = q & 0xFF00FF00 | (q & 0xFF) << 16 | q >> 16 & 0xFF;
            }
        } catch (IOException e) { Rasy.LOG.warn("Не вдалося прочитати значок {}", id, e); }
        return o;
    }

    private static double mana(LocalPlayer p) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(MAX_MANA).filter(a -> p.getAttribute(a) != null).map(p::getAttributeValue).orElse(100.0);
    }

    /** Назва клавіші, що влазить у куток комірки. */
    private static String brief(String key) { return key.length() > 2 ? key.substring(0, 2) : key; }

    private static void fill(Hud.Data d, List<Active> list, int race, int tier) {
        d.race = Races.ALL[race];
        d.skills.clear();
        list.clear();
        for (Active a : actives(race)) {
            Races.Node n = d.race.node(a.node);
            if (n == null || n.tier() > tier) continue;
            list.add(a);
            d.skills.add(new Hud.Skill(n.icon(), n.name()));
        }
    }

    /** Щокадру: мана, перезарядки, спалахи. fresh — без спалахів, бо стан щойно з'явився. */
    private static void sync(double dt, boolean fresh) {
        DATA.mana = ClientMagicData.getPlayerMana();
        DATA.miss = Math.max(0, DATA.miss - dt);
        DATA.shown = fresh ? DATA.mana : DATA.shown + (DATA.mana - DATA.shown) * Math.min(1, dt * 9);
        String casting = ClientMagicData.isCasting() ? ClientMagicData.getCastingSpellId() : "";
        for (int i = 0; i < LIST.size(); i++) {
            Active a = LIST.get(i);
            Hud.Skill s = DATA.skills.get(i);
            if (a.spell.isEmpty() && race > 1) { cool(s, COOL.get(node(a.node)), dt, fresh); continue; }
            boolean on = a.spell.isEmpty() ? bat : a.spell.equals(casting);
            if (!fresh && a.spell.isEmpty() && on != s.on) s.flash = .3 + dt;
            cool(s, a.spell, on, dt, fresh);
        }
        for (Hud.Spell s : DATA.spells) cool(s, s.id, s.id.equals(casting), dt, fresh);
        var level = Minecraft.getInstance().level;
        DATA.undying = undyingAll == 0 || level == null || tier < 5 ? -1 : Math.max(0, undyingEnd - level.getGameTime()) / 20.0;
        DATA.undyingCd = Math.max(1, undyingAll / 20.0);
    }

    private static int node(String id) { var ns = Races.ALL[race].nodes; for (int i = 0; i < ns.length; i++) if (ns[i].id().equals(id)) return i; return -1; }

    /** Те саме для навички без закляття. */
    private static void cool(Hud.Skill s, long[] c, double dt, boolean fresh) {
        s.flash = fresh ? 0 : Math.max(0, s.flash - dt);
        s.deny = Math.max(0, s.deny - dt);
        long now = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
        double left = c == null ? 0 : Math.max(0, c[0] - now) / 20.0;
        if (!fresh && left > 0 != s.left > 0) s.flash = left > 0 ? .3 : .45;
        s.on = c != null && c[2] > now;
        s.left = left;
        if (c != null) s.cd = Math.max(.05, c[1] / 20.0);
    }

    /** Перезарядка закляття id і спалахи, коли вона починається й закінчується. */
    private static void cool(Hud.Skill s, String id, boolean on, double dt, boolean fresh) {
        s.flash = fresh ? 0 : Math.max(0, s.flash - dt);
        s.deny = Math.max(0, s.deny - dt);
        var c = ClientMagicData.getCooldowns().getSpellCooldowns().get(id);
        double left = c == null ? 0 : c.getCooldownRemaining() / 20.0;
        if (!fresh && left > 0 != s.left > 0) s.flash = left > 0 ? .3 : .45;
        s.on = on;
        s.left = left;
        if (c != null) s.cd = Math.max(.05, c.getSpellCooldown() / 20.0);
    }

    /** Приклад для меню, коли гравець ще без раси. */
    private static Hud.Data demo(double dt) {
        if (DEMO.skills.isEmpty()) {
            fill(DEMO, new ArrayList<>(), 0, 5);
            for (int i = 0; i < DEMO.skills.size(); i++) DEMO.skills.get(i).key = brief(AbilitySlotKeys.keyNameOrLabel(i));
            DEMO.max = 160; DEMO.mana = DEMO.shown = 115;
            DEMO.undyingCd = 900; DEMO.undying = 412;
            DEMO.awake = true;
            DEMO.skills.get(1).cd = 12;
        }
        Hud.Skill s = DEMO.skills.get(1);
        s.left = s.left <= 0 ? 12 : s.left - dt;
        return DEMO;
    }

    // ── місце на екрані ────────────────────────────────────────────────────

    /** Чи показано оверлей у грі просто зараз. */
    static boolean shown() {
        Minecraft mc = Minecraft.getInstance();
        return tier > 0 && OverlayConfig.SHOW.get() && mc.player != null && !mc.options.hideGui && !mc.player.isSpectator();
    }

    /** Місце для розміру z на екрані w×h або null, якщо не вміщається. low і side — смуга боса та значки ефектів, lift — додаткові ряди над серцями. */
    static Spot find(Place p, int[] b, double z, double w, double h, double low, double side, double lift, double cx, double cy) {
        String e = p.name();
        boolean corner = e.length() > 1, bottom = e.charAt(0) == 'B' || p == Place.H, top = e.charAt(0) == 'T',
                left = e.endsWith("L") || p == Place.H, right = e.endsWith("R") || p == Place.B;
        double ax = p == Place.C ? 199.5 : left ? 0 : right ? Hud.W : 200, ay = p == Place.C ? 112.5 : top ? 0 : bottom ? Hud.H : 112,
                rx = p == Place.C ? Math.floor((w - 15) / 2) + 7.5 : left ? 0 : right ? w : Math.floor(w / 2), ry = p == Place.C ? Math.floor((h - 15) / 2) + 7.5 : top ? 0 : bottom ? h : Math.floor(h / 2),
                down = p == Place.T ? low : p == Place.TR ? side : 0;
        double x0 = rx + (b[0] - ax) * z, x1 = rx + (b[2] - ax) * z, y0 = ry + (b[1] - ay) * z, y1 = ry + (b[3] - ay) * z, dx = 0, dy = p == Place.TR ? down : 0;
        if (p == Place.T) y1 += down;
        if (x1 - x0 > w || y1 - y0 + (p == Place.TR ? down : 0) > h) return null;
        if (p == Place.C) return y1 > h - 43 - lift || y0 < 0 || x0 < 0 || x1 > w ? null : new Spot(rx - ax * z, ry - ay * z, z, x0, y0, x1, y1, false);
        double bar0 = Math.floor(w / 2) - HOTBAR, bar1 = Math.floor(w / 2) + HOTBAR;
        if (p == Place.B) dx = bar1 + 3 - x0;
        if (p == Place.H) dx = bar0 - 3 - x1;
        if (x0 + dx < 0) dx = -x0;
        if (x1 + dx > w) dx = w - x1;
        if (y0 + dy < 0) dy = -y0;
        if (y1 + dy > h) dy = h - y1;
        return raise(new Spot(rx - ax * z + dx, ry - ay * z + dy, z, x0 + dx, y0 + dy, x1 + dx, y1 + dy, false),
                bar0 - (z > 1 && p != Place.H ? 25 : 0), bar1 + (z > 1 && corner ? 25 : 0), h, lift);
    }

    /** Місце біля краю для варіантів, які стоять де завгодно: b міряємо від їхньої середини. */
    static Spot loose(Place p, int[] b, double z, double w, double h, double low, double side, double lift, double cx, double cy) {
        double u0 = (b[0] - 200) * z, u1 = (b[2] - 200) * z, v0 = (b[1] - 112) * z, v1 = (b[3] - 112) * z;
        if (u1 - u0 > w || v1 - v0 > h) return null;
        String e = p.name();
        double x = cx * w, y = cy * h;
        if (p != Place.XY) {
            x = e.endsWith("L") ? 3 - u0 : e.endsWith("R") ? w - 3 - u1 : w / 2;
            y = e.charAt(0) == 'T' ? 3 - v0 + (p == Place.T ? low : p == Place.TR ? side : 0) : e.charAt(0) == 'B' ? h - 3 - v1 : h / 2;
        }
        x = Math.round(Math.max(-u0, Math.min(w - u1, x)));
        y = Math.round(Math.max(-v0, Math.min(h - v1, y)));
        Spot s = new Spot(x - 200 * z, y - 112 * z, z, x + u0, y + v0, x + u1, y + v1, false);
        return p == Place.XY ? s : raise(s, Math.floor(w / 2) - HOTBAR - 25, Math.floor(w / 2) + HOTBAR + 25, h, lift);
    }

    /** Над хотбаром, серцями та їжею, якщо поруч місця бракує. */
    private static Spot raise(Spot s, double bar0, double bar1, double h, double lift) {
        if (s.x1 <= bar0 || s.x0 >= bar1 || s.y1 <= h - 42) return s;
        double dy = h - 43 - lift - s.y1;
        return s.y0 + dy < 0 ? null : new Spot(s.x, s.y + dy, s.z, s.x0, s.y0 + dy, s.x1, s.y1 + dy, true);
    }

    /** Найбільший розмір, не більший за вибраний, за якого оверлей вміщається. */
    static Spot fit(int variant, Place p, int[] b, double z, double w, double h, double low, double side, double lift, double cx, double cy) {
        for (double q = z; ; q = Math.round(q * 100 - 5) / 100.0) {
            Spot s = Hud.free(variant) ? loose(p, b, q, w, h, low, side, lift, cx, cy) : find(p, b, q, w, h, low, side, lift, cx, cy);
            if (s != null) return s;
            if (q <= .3) return new Spot(0, 0, q, 0, 0, 1, 1, false);
        }
    }

    /** Справжній розмір у відсотках або 0, поки нічого не намальовано. */
    static int size() { return spot == null ? 0 : (int) Math.round(spot.z * 100); }

    static Spot spot() { return spot; }

    // ── малювання ──────────────────────────────────────────────────────────

    /** Малює оверлей із поточних налаштувань; menu — з меню налаштувань, тоді він видимий завжди. */
    static void draw(GuiGraphics g, boolean menu) {
        Minecraft mc = Minecraft.getInstance();
        long n = System.nanoTime();
        double dt = Math.min(.05, (n - last) / 1e9);
        last = n;
        clock += dt;
        Hud.Data d;
        if (tier > 0 && mc.player != null) { sync(dt, false); d = DATA; } else d = demo(dt);
        d.awake = menu;
        if (sheet == null) {
            sheet = new Sheet(Hud.W, Hud.H);
            hud = new Hud(sheet.px, s -> Txt.width(s, Txt.BODY, 6), Rasy.t("overlay.min").getString(), Rasy.t("overlay.of").getString());
        }
        int v = OverlayConfig.VARIANT.get(), w = g.guiWidth(), h = g.guiHeight();
        Place p = OverlayConfig.place(v);
        boolean right = spot != null && Hud.free(v) && spot.x + 200 * spot.z > w / 2.0;
        StringBuilder k = new StringBuilder().append(v).append(d.race.index).append(p).append(right).append(d.undying >= 0).append(d.undying > 0).append(Math.round(d.max)).append(d == DEMO);
        for (Hud.Skill s : d.skills) k.append(s.key).append('|');
        for (Hud.Spell s : d.spells) k.append(s.name()).append('|');
        boolean fresh = !k.toString().equals(boxKey);
        if (fresh) {        // межі міряємо на повній мані, щоб оверлей не сіпався
            boxKey = k.toString();
            double was = d.shown;
            boolean awake = d.awake;
            d.shown = d.max; d.awake = true;
            hud.wake();
            hud.paint(d, v, p.name(), 0, 0, right);
            box = hud.bounds();
            d.shown = was; d.awake = awake;
        }
        spot = fit(v, p, box, OverlayConfig.SIZE.get() / 100.0, w, h, boss, effects(mc.player), lift(mc), OverlayConfig.X.get(), OverlayConfig.Y.get());
        if (fresh || clock - painted > .03) {
            painted = clock;
            hud.paint(d, v, p.name(), clock, p == Place.T && !Hud.free(v) ? Math.round(boss / spot.z) : 0, right);
            sheet.upload();
        }
        double s = mc.getWindow().getGuiScale();
        g.pose().pushPose();
        g.pose().translate(Math.round(spot.x * s) / s, Math.round(spot.y * s) / s, 0);
        g.pose().scale((float) spot.z, (float) spot.z, 1);
        sheet.draw(g, 0, 0, Hud.W, Hud.H);
        labels(g, hud.labels);
        g.pose().popPose();
    }

    /** Написи поверх полотна в його масштабі. */
    static void labels(GuiGraphics g, List<Hud.Label> list) {
        for (Hud.Label l : list) {
            float x = (float) l.x(), y = (float) (l.y() - l.size() * .875), size = (float) l.size(), a = (float) l.alpha(), o = .75f;
            for (float[] q : new float[][]{{o, 0}, {-o, 0}, {0, o}, {0, -o}, {o, o}}) Txt.draw(g, l.text(), x + q[0], y + q[1], size, 0xFF000000, Txt.BODY, 0, 0, a);
            Txt.draw(g, l.text(), x, y, size, l.color(), Txt.BODY, 0, 0, a);
        }
    }

    /** Висота рядів зі значками ефектів у правому верхньому куті. */
    static int effects(LocalPlayer p) {
        int rows = 0;
        if (p != null) for (var e : p.getActiveEffects()) if (e.showIcon()) rows = Math.max(rows, e.getEffect().value().isBeneficial() ? 27 : 53);
        return rows;
    }

    /** На скільки броня, зайві серця чи повітря вищі за звичайні ряди над хотбаром. */
    static int lift(Minecraft mc) { return mc.player == null ? 0 : Math.max(0, Math.max(mc.gui.leftHeight, mc.gui.rightHeight) - 49); }

    /** Чи сховати слот лівої руки: оверлей стоїть на його місці. */
    public static boolean coversOffhand() {
        if (!shown() || spot == null || spot.raised) return false;
        int v = OverlayConfig.VARIANT.get();
        return OverlayConfig.place(v) == (Minecraft.getInstance().player.getMainArm() == HumanoidArm.RIGHT ? Place.H : Place.B);
    }

    @SubscribeEvent
    static void bar(CustomizeGuiOverlayEvent.BossEventProgress e) { bossNow = Math.max(bossNow, e.getY() + 8); }

    /** Чат відступає над оверлеєм, який стоїть у лівому нижньому куті чи ліворуч від хотбара. */
    @SubscribeEvent
    static void chat(CustomizeGuiOverlayEvent.Chat e) {
        Minecraft mc = Minecraft.getInstance();
        if (spot == null || !shown() || mc.screen instanceof ChatScreen || spot.x1 > mc.getWindow().getGuiScaledWidth() / 2.0 || spot.y1 < e.getPosY()) return;
        if (spot.y0 - 2 < e.getPosY() && spot.y0 > mc.getWindow().getGuiScaledHeight() / 3.0) e.setPosY((int) spot.y0 - 2);
    }

    /** Смуга мани й панель заклять Iron's Spells зайві, поки те саме показує оверлей. */
    @SubscribeEvent
    static void layer(RenderGuiLayerEvent.Pre e) {
        if ((e.getName().equals(MANA_BAR) || e.getName().equals(SPELL_BAR) && OverlayConfig.SPELLS.get()) && shown()) e.setCanceled(true);
    }

    @SubscribeEvent
    static void quit(ClientPlayerNetworkEvent.LoggingOut e) { told = null; Wheel.mine(List.of()); tier = 0; undyingAll = 0; bat = false; DATA.skills.clear(); DATA.spells.clear(); LIST.clear(); spot = null; }

    @EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        @SubscribeEvent static void keys(RegisterKeyMappingsEvent e) { e.register(MENU); e.register(GuideLine.KEY); }

        /** Нові ресурси чи мова: значки й назви заклять треба прочитати заново. */
        @SubscribeEvent static void reload(RegisterClientReloadListenersEvent e) { e.registerReloadListener((ResourceManagerReloadListener) m -> SPELLS.clear()); }

        @SubscribeEvent
        static void layers(RegisterGuiLayersEvent e) {
            e.registerBelow(VanillaGuiLayers.CHAT, Rasy.id("overlay"), (g, delta) -> {
                boss = bossNow;
                bossNow = 0;
                if (Minecraft.getInstance().screen instanceof OverlayScreen) return;
                if (shown()) draw(g, false);
                if (QuestOverlay.shown()) QuestOverlay.draw(g, false);
                if (CastOverlay.shown()) CastOverlay.draw(g, false);
            });
        }
    }

    /** Піктограма навички раси, яка запускає це закляття, або null. */
    static String[] icon(String spell) {
        for (Active a : actives(race)) if (a.spell.equals(spell)) return Races.ALL[race].node(a.node).icon();
        for (Kin k : Kins.ALL) for (Active a : actives(k.index)) if (a.spell.equals(spell)) return Races.ALL[k.index].node(a.node).icon();
        return null;
    }

    static boolean isMenuKey(int key, int scan) { return MENU.matches(key, scan); }

    private Overlay() {}
}
