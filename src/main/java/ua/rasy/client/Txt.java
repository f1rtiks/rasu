package ua.rasy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.network.chat.*;
import net.minecraft.util.Mth;
import ua.rasy.Rasy;

/** Піксельний текст раси. Розмір задається висотою кегля в поточних одиницях полотна. */
final class Txt {
    static final Style BODY = Style.EMPTY.withFont(Rasy.id("body")), HEAD = Style.EMPTY.withFont(Rasy.id("head"));

    private static Font font() { return Minecraft.getInstance().font; }

    static float width(String s, Style st, float size) { return font().width(Component.literal(s).withStyle(st)) * size / 8; }

    static void draw(GuiGraphics g, String s, float x, float y, float size, int color, Style st, float shadow, int shade, float alpha) {
        if (alpha < .04f || s.isEmpty()) return;
        PoseStack p = g.pose();
        Component c = Component.literal(s).withStyle(st);
        float k = size / 8;
        if (st == HEAD) y += k;                  // у цього шрифту літери сидять вище за рядок
        for (int i = shadow > 0 ? 0 : 1; i < 2; i++) {
            p.pushPose();
            p.translate(x + (i == 0 ? shadow : 0), y + (i == 0 ? shadow : 0), 0);
            p.scale(k, k, 1);
            g.drawString(font(), c, 0, 0, fade(i == 0 ? shade : color, alpha), false);
            p.popPose();
        }
    }

    static void body(GuiGraphics g, String s, float x, float y, int color, float alpha) { draw(g, s, x, y, 24, color, BODY, 0, 0, alpha); }

    static void shaded(GuiGraphics g, String s, float x, float y, int color, float alpha) { draw(g, s, x, y, 24, color, BODY, 3, 0xFF000000, alpha); }

    static List<String> wrap(String s, float width) {
        return font().getSplitter().splitLines(s, (int) (width / 3), BODY).stream().map(FormattedText::getString).toList();
    }

    /** Абзац; повертає нижній край. */
    static float para(GuiGraphics g, String s, float x, float y, float width, float line, int color, boolean shadow, float alpha) {
        for (String l : wrap(s, width)) {
            if (shadow) shaded(g, l, x, y, color, alpha); else body(g, l, x, y, color, alpha);
            y += line;
        }
        return y;
    }

    static int fade(int c, float a) { return Mth.clamp((int) ((c >>> 24) * a), 0, 255) << 24 | c & 0xFFFFFF; }

    private Txt() {}
}
