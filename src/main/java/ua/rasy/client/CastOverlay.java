package ua.rasy.client;

import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import ua.rasy.Rasy;
import ua.rasy.client.Overlay.Spot;
import ua.rasy.client.gfx.*;

/** Час дії закляття під прицілом у стилі раси, замість смуги Iron's Spells. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
public final class CastOverlay {
    private static final ResourceLocation CAST_BAR = ResourceLocation.parse("irons_spellbooks:cast_bar");
    /** Нижній край кожного варіанта від прицілу. */
    private static final int[] LOW = {44, 40, 60};
    /** Тривалість прикладу в меню, секунди. */
    private static final double DEMO = 5;

    private static Sheet sheet;
    private static CastHud hud;
    private static double clock, alpha, full, left;
    private static long last;
    private static String spell = "";
    private static Spot spot;

    static boolean shown() {
        Minecraft mc = Minecraft.getInstance();
        return OverlayConfig.CAST_SHOW.get() && InventoryButton.race() >= 0 && mc.player != null && !mc.options.hideGui && !mc.player.isSpectator();
    }

    static Spot spot() { return spot; }

    /** Справжній розмір у відсотках або 0, поки нічого не намальовано. */
    static int size() { return spot == null ? 0 : (int) Math.round(spot.z() * 100); }

    /** Малює час дії, якщо закляття триває; menu — приклад для меню налаштувань. */
    static void draw(GuiGraphics g, boolean menu) {
        long n = System.nanoTime();
        double dt = Math.min(.05, (n - last) / 1e9);
        last = n;
        clock += dt;
        CastType type = ClientMagicData.isCasting() ? ClientMagicData.getCastType() : CastType.NONE;
        if (menu) {
            alpha = 1;
            full = 1 - clock % DEMO / DEMO;
            left = DEMO * full;
            spell = InventoryButton.race() == 1 ? "irons_spellbooks:root" : "irons_spellbooks:ray_of_siphoning";
        } else if (type == CastType.LONG || type == CastType.CONTINUOUS) {
            double done = Math.max(0, Math.min(1, ClientMagicData.getCastCompletionPercent())), to = type == CastType.LONG ? done : 1 - done;
            String now = ClientMagicData.getCastingSpellId();
            boolean fresh = alpha <= 0 || !now.equals(spell) || Math.abs(to - full) > .5;
            spell = now;
            full = fresh ? to : full + (to - full) * Math.min(1, dt * 20);      // сервер рахує тактами, а смужка тече плавно
            left = ClientMagicData.getCastDuration() / 20.0 * (1 - done);
            alpha = Math.min(1, alpha + dt / .12);
        } else alpha = Math.max(0, alpha - dt / .25);
        if (alpha <= 0) return;
        if (sheet == null) {
            sheet = new Sheet(CastHud.W, CastHud.H);
            hud = new CastHud(sheet.px, s -> Txt.width(s, Txt.BODY, 6), Rasy.t("overlay.seconds").getString());
        }
        int v = OverlayConfig.CAST_VARIANT.get(), w = g.guiWidth(), h = g.guiHeight();
        double cx = Math.floor((w - 15) / 2.0) + 7.5, cy = Math.floor((h - 15) / 2.0) + 7.5, top = cy;
        Spot o = Overlay.shown() ? Overlay.spot() : null;
        if (o != null && o.over(cx, cy)) top = o.y1();                          // дуга навичок стоїть навколо прицілу
        double z = Math.max(.4, Math.min(OverlayConfig.CAST_SIZE.get() / 100.0, (h - 43 - Overlay.lift(Minecraft.getInstance()) - top) / LOW[v - 1]));
        double x = cx - CastHud.AX * z - .5 * z, y = top - CastHud.AY * z;
        spot = new Spot(x, y, z, cx - 42 * z, top, cx + 42 * z, top + LOW[v - 1] * z, false);
        hud.paint(Races.ALL[Math.max(0, InventoryButton.race())], v, full, left, Overlay.icon(spell), clock, alpha);
        sheet.upload();
        QuestOverlay.blit(g, sheet, hud.labels, spot, CastHud.W, CastHud.H);
    }

    /** Смуга Iron's Spells зайва, поки час дії показуємо ми. */
    @SubscribeEvent
    static void layer(RenderGuiLayerEvent.Pre e) { if (e.getName().equals(CAST_BAR) && shown()) e.setCanceled(true); }

    private CastOverlay() {}
}
