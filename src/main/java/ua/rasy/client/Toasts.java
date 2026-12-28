package ua.rasy.client;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import ua.rasy.*;
import ua.rasy.client.gfx.*;

/** Черга сповіщень над хотбаром, кожна подія зі своїм звуком. */
@EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class Toasts {
    private static final ArrayDeque<RasyNet.Toast> QUEUE = new ArrayDeque<>();
    private static RasyNet.Toast now;
    private static String head, text;
    private static double start, wide, clock;
    private static long last;
    private static Sheet sheet;
    private static Drop drop;

    public static void add(RasyNet.Toast t) { if (QUEUE.size() < 6) QUEUE.add(t); }

    @SubscribeEvent
    static void layer(RegisterGuiLayersEvent e) {
        e.registerAboveAll(Rasy.id("toasts"), (g, delta) -> { Minecraft mc = Minecraft.getInstance();
            // друге коло сердець, броня чи серця коня піднімають сповіщення над собою
            if (mc.screen == null && !mc.options.hideGui) render(g, Math.max(0, Math.max(mc.gui.leftHeight, mc.gui.rightHeight) - 49));
        });
    }

    /** Чи займає сповіщення місце над хотбаром. */
    static boolean busy() { return now != null; }

    /** Малює поточне сповіщення; дерево навичок викликає це саме, решта екранів ставлять чергу на паузу. */
    static void render(GuiGraphics g, int lift) {
        Minecraft mc = Minecraft.getInstance();
        long n = System.nanoTime();
        double dt = Math.min(.05, (n - last) / 1e9);
        last = n;
        if (now == null) {
            if ((now = QUEUE.poll()) == null) return;
            if (sheet == null) { sheet = new Sheet(Drop.W * 2, Drop.H * 2); drop = new Drop(); }
            head = now.head().getString();
            text = now.text().getString();
            wide = Math.ceil(Math.max(Txt.width(head, Txt.BODY, 6), Txt.width(text, Txt.BODY, 6)) / 2) * 2 + 34;
            start = clock;
            drop.start();
            mc.getSoundManager().play(now.event() == RasyNet.NOTE ? SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), .8f, .3f)
                    : SimpleSoundInstance.forUI(Rasy.SOUNDS.get(now.event()).get(), 1, 1));
        }
        clock += dt;
        double s = clock - start;
        if (s > (QUEUE.isEmpty() ? Drop.LIFE : Drop.LIFE - .7)) { now = null; return; }
        drop.draw(sheet.px, Races.ALL[now.race()], Math.min(now.event(), now.event() == RasyNet.NOTE ? Drop.FAIL : Drop.TIER), now.tier(), s, dt, clock, wide);
        sheet.upload();
        int x = g.guiWidth() / 2, y = g.guiHeight() - lift;
        g.pose().pushPose();
        g.pose().translate(0, 0, 500);
        sheet.draw(g, x - Drop.W / 2, y - Drop.H, Drop.W, Drop.H);
        float a = Drop.text(s), tx = (float) (x - wide / 2 + 24);
        Txt.draw(g, head, tx, y - 65.5f, 6, now.event() == Drop.FAIL ? 0xFFFF9494 : 0xFFFFE08A, Txt.BODY, .75f, 0xFF000000, a);
        Txt.draw(g, text, tx, y - 58.5f, 6, 0xFFFFFFFF, Txt.BODY, .75f, 0xFF000000, a);
        g.pose().popPose();
    }

    @EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
    static final class Hud {
        private static boolean moved(RenderGuiLayerEvent e) { return now != null && e.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE); }
        /** Рядок дії відступає вгору, поки сповіщення займає його місце. */
        @SubscribeEvent(priority = EventPriority.LOWEST) static void before(RenderGuiLayerEvent.Pre e) {
            if (moved(e)) { e.getGuiGraphics().pose().pushPose(); e.getGuiGraphics().pose().translate(0, -28, 0); }
        }
        @SubscribeEvent static void after(RenderGuiLayerEvent.Post e) { if (moved(e)) e.getGuiGraphics().pose().popPose(); }
        /** Назва предмета нікуди не зсувається; у виживанні її місце саме під рамкою, тож там вона чекає, щоб не визирати з-за країв. */
        @SubscribeEvent static void name(RenderGuiLayerEvent.Pre e) {
            var mode = Minecraft.getInstance().gameMode;
            if (now != null && e.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME) && mode != null && mode.canHurtPlayer()) e.setCanceled(true);
        }
        @SubscribeEvent static void quit(ClientPlayerNetworkEvent.LoggingOut e) { QUEUE.clear(); now = null; EvoScreen.forget(); }
    }

    private Toasts() {}
}
