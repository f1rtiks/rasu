package ua.rasy.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import ua.rasy.*;
import ua.rasy.client.Overlay.Spot;
import ua.rasy.client.OverlayConfig.Place;
import ua.rasy.client.gfx.*;

/** Оверлей квесту: кроки, відлік і підказка, що робити зараз. Стан надсилає сервер. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
public final class QuestOverlay {
    /** Скільки секунд видно підказку біля орба й за скільки вона висувається. */
    private static final double READ = 8, SLIDE = .35;
    private static final QuestHud.Data DATA = new QuestHud.Data(), DEMO = new QuestHud.Data();
    private static RasyNet.Quest quest = RasyNet.Quest.NONE;
    private static Sheet sheet;
    private static QuestHud hud;
    private static double clock, painted, since;
    private static long last;
    private static String boxKey = "";
    private static int[] box;
    private static Spot spot;

    /** Новий стан квесту з сервера. */
    public static void show(RasyNet.Quest q) {
        boolean same = q.name().equals(quest.name()) && q.steps().size() == DATA.steps.size();
        quest = q;
        DATA.race = Races.ALL[Math.max(0, InventoryButton.race())];
        DATA.name = q.name().getString();
        DATA.time = q.time().getString();
        DATA.left = q.left();
        offer(DATA, q.offer());
        String hint = q.hint().getString();
        if (!same || !hint.equals(DATA.hint)) since = 0;
        DATA.hint = hint;
        if (!same) { DATA.steps.clear(); for (int i = 0; i < q.steps().size(); i++) DATA.steps.add(new QuestHud.Step()); }
        for (int i = 0; i < q.steps().size(); i++) {
            RasyNet.Step n = q.steps().get(i);
            QuestHud.Step s = DATA.steps.get(i);
            if (same && s.have < s.need && n.need() > 0 && n.have() >= n.need()) s.flash = 1;
            s.name = n.name().getString(); s.have = n.have(); s.need = n.need(); s.percent = n.percent();
            if (!same) s.shown = s.have;
        }
    }

    static RasyNet.Quest quest() { return quest; }

    /** Рядок про лінію: для кнопки ще й клавіша та ціна. */
    private static void offer(QuestHud.Data d, RasyNet.Offer o) {
        LocalPlayer p = Minecraft.getInstance().player;
        boolean poor = o.price() > 0 && p != null && p.experienceLevel < o.price();
        d.kind = o.price() > 0 ? poor ? QuestHud.Kind.POOR : QuestHud.Kind.SELL : o.on() ? QuestHud.Kind.ON : QuestHud.Kind.INFO;
        d.offer = o.price() == 0 ? o.text().getString() : poor ? Rasy.t("guide.poor", o.price()).getString()
                : "[" + GuideLine.keyName() + "] " + Rasy.t("guide.levels", o.text(), o.price()).getString();
    }

    /** Чи показано оверлей у грі просто зараз. */
    static boolean shown() {
        Minecraft mc = Minecraft.getInstance();
        return OverlayConfig.QUEST_SHOW.get() && !DATA.name.isEmpty() && InventoryButton.race() >= 0 && mc.player != null
                && !mc.options.hideGui && !mc.player.isSpectator() && !mc.getDebugOverlay().showDebugScreen();
    }

    static Spot spot() { return spot; }

    /** Справжній розмір у відсотках або 0, поки нічого не намальовано. */
    static int size() { return spot == null ? 0 : (int) Math.round(spot.z() * 100); }

    /** Приклад для меню, коли квесту немає. */
    private static QuestHud.Data demo() {
        if (DEMO.steps.isEmpty()) {
            QuestHud.Step s = new QuestHud.Step();
            s.name = Rasy.t("step.guest").getString(); s.have = 1; s.need = 5; s.shown = 1;
            DEMO.steps.add(s);
            DEMO.name = Rasy.t("quest.2").getString();
            DEMO.time = Rasy.t("time.dawn").getString();
            DEMO.left = 324;
            DEMO.hint = Rasy.t("hint.guest").getString();
        }
        return DEMO;
    }

    /** Напрям до мети відносно погляду: 0 прямо, далі за годинниковою стрілкою. */
    private static int arrow(LocalPlayer p) {
        if (!quest.goal() || p == null) return -1;
        double dir = Math.toDegrees(Math.atan2(-(quest.x() - p.getX()), quest.z() - p.getZ()));
        return (int) Math.round((Mth.wrapDegrees(dir - p.getYRot()) + 360) % 360 / 45) % 8;
    }

    /** Відстань до мети, як її бачить гравець: лише по землі, без висоти. */
    static String far(int x, int z, net.minecraft.world.phys.Vec3 at) { return Rasy.t("guide.far", Math.round(Math.hypot(x + .5 - at.x, z + .5 - at.z))).getString(); }

    /** Малює оверлей; menu — з меню налаштувань, тоді він видимий завжди. */
    static void draw(GuiGraphics g, boolean menu) {
        Minecraft mc = Minecraft.getInstance();
        long n = System.nanoTime();
        double dt = Math.min(.05, (n - last) / 1e9);
        last = n;
        clock += dt;
        since += dt;
        QuestHud.Data d = DATA.name.isEmpty() ? demo() : DATA;
        if (sheet == null) {
            sheet = new Sheet(QuestHud.W, QuestHud.H);
            hud = new QuestHud(sheet.px, s -> Txt.width(s, Txt.BODY, 6), Rasy.t("overlay.todo").getString());
        }
        int v = OverlayConfig.QUEST_VARIANT.get(), w = g.guiWidth(), h = g.guiHeight();
        Place p = OverlayConfig.QUEST_PLACE.get();
        boolean right = p == Place.TR || p == Place.R || p == Place.XY && OverlayConfig.QUEST_X.get() > .5;
        for (QuestHud.Step s : d.steps) { s.shown += (s.have - s.shown) * Math.min(1, dt * 6); s.flash = Math.max(0, s.flash - dt); }
        d.arrow = d == DATA ? arrow(mc.player) : -1;
        if (d == DATA) offer(d, quest.offer());
        d.far = "";
        if (d == DATA && quest.goal() && GuideLine.shown()) {
            int up = GuideLine.climb(mc.player);
            d.far = up == 0 ? far(quest.x(), quest.z(), mc.player.position()) : Rasy.t(up > 0 ? "guide.up" : "guide.down", Math.abs(up)).getString();
            // віддаль стоїть у підказці квесту, поруч із назвою купленого шляху
            if (d.kind != QuestHud.Kind.SELL && d.kind != QuestHud.Kind.POOR) { d.offer = (d.offer.isEmpty() ? Rasy.t("guide.goal").getString() : d.offer + ",") + " " + d.far; d.kind = QuestHud.Kind.ON; }
        }
        d.fill = d == DATA ? GuideLine.held() : 0;
        d.busy = d == DATA && GuideLine.waiting();
        if (d.busy) d.offer = Rasy.t("guide.wait").getString();
        double out = Math.min(1, since / SLIDE);
        if (d.fill > 0) since = Math.max(SLIDE, Math.min(since, READ - 1));     // поки тримають клавішу, орб показує кнопку
        if (v == 3) out = menu ? 1 : Math.min(out, Math.max(0, 1 - (since - READ) / SLIDE));
        String key = v + "|" + right + d.name + d.hint + d.steps.size() + (d.left >= 0) + (d.arrow >= 0) + d.far.length() + d.offer.replaceAll("\\d", "0");
        boolean fresh = !key.equals(boxKey);
        if (fresh) {                    // межі міряємо з висунутою підказкою, щоб оверлей не сіпався
            boxKey = key;
            d.open = 1;
            hud.paint(d, v, right, clock);
            box = hud.bounds();
        }
        d.open = 1 - Math.pow(1 - out, 3);
        spot = place(p, box, OverlayConfig.QUEST_SIZE.get() / 100.0, w, h, Overlay.effects(mc.player), menu || Overlay.shown() ? Overlay.spot() : null);
        if (fresh || d.fill > 0 || clock - painted > .03) {       // поки кнопка наповнюється, малюємо кожен кадр
            painted = clock;
            hud.paint(d, v, right, clock);
            sheet.upload();
        }
        blit(g, sheet, hud.labels, spot, QuestHud.W, QuestHud.H);
    }

    /** Полотно й написи поверх нього на знайденому місці. */
    static void blit(GuiGraphics g, Sheet sheet, List<Hud.Label> labels, Spot spot, int w, int h) {
        double s = Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().pushPose();
        g.pose().translate(Math.round(spot.x() * s) / s, Math.round(spot.y() * s) / s, 0);
        g.pose().scale((float) spot.z(), (float) spot.z(), 1);
        sheet.draw(g, 0, 0, w, h);
        Overlay.labels(g, labels);
        g.pose().popPose();
    }

    /** Місце для меж b; other — оверлей навичок, з яким не треба перетинатися. */
    static Spot place(Place p, int[] b, double z, double w, double h, double side, Spot other) {
        int bw = b[2] - b[0], bh = b[3] - b[1];
        while (z > .3 && (bw * z > w - 6 || bh * z > h - 6 - (p == Place.TR ? side : 0))) z -= .05;
        double W = bw * z, H = bh * z, x, y;
        if (p == Place.XY) { x = OverlayConfig.QUEST_X.get() * w - W / 2; y = OverlayConfig.QUEST_Y.get() * h - H / 2; }
        else {
            x = p == Place.TL || p == Place.L ? 3 : w - 3 - W;
            y = p == Place.TL ? 3 : p == Place.TR ? 3 + side : h * .43 - H / 2;
        }
        x = Math.round(Math.max(0, Math.min(w - W, x)));
        y = Math.round(Math.max(0, Math.min(h - H, y)));
        if (p != Place.XY && other != null && x < other.x1() && x + W > other.x0() && y < other.y1() && y + H > other.y0()) {
            double low = Math.ceil(other.y1()) + 3, up = Math.floor(other.y0()) - 3 - H;
            if (p.name().startsWith("T") ? low + H <= h : up < 0 && low + H <= h) y = low;
            else if (up >= 0) y = up;
        }
        return new Spot(x - b[0] * z, y - b[1] * z, z, x, y, x + W, y + H, false);
    }

    /** Смуга боса з нашого квесту зайва, поки те саме показує оверлей. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void bar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        if (!shown() || !(e.getBossEvent().getName().getContents() instanceof TranslatableContents c) || !c.getKey().startsWith("rasy.bar.")) return;
        e.setIncrement(0);
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void quit(ClientPlayerNetworkEvent.LoggingOut e) { show(RasyNet.Quest.NONE); }

    private QuestOverlay() {}
}
