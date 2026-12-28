package ua.rasy.client;

import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

/** Піктограми характеристик 8×8, намальовані кодом: рядок — байт, старший біт ліворуч. */
final class Icons {
    private record Icon(int color, long rows) {}
    private static final Map<String, Icon> ALL = Map.ofEntries(
            Map.entry("dmg", new Icon(0xFFCFD6E6, 0x03078EDC7830588CL)), Map.entry("heal", new Icon(0xFF8DFA8D, 0x0018187E7E181800L)),
            Map.entry("mana", new Icon(0xFF6FB4FF, 0x10183C7E7E7E3C00L)), Map.entry("cd", new Icon(0xFFFFD84A, 0x7E3C1818245A7E00L)),
            Map.entry("time", new Icon(0xFFFFE9A0, 0x3C4291919D81423CL)), Map.entry("cast", new Icon(0xFFD9A6FF, 0x10125438FE385410L)),
            Map.entry("far", new Icon(0xFFFFB070, 0x004281FF81420000L)), Map.entry("ring", new Icon(0xFFFFB070, 0x3C4281999981423CL)),
            Map.entry("heart", new Icon(0xFFFF4A5E, 0x0066FFFF7E3C1800L)), Map.entry("shield", new Icon(0xFFB9C6D6, 0xFFFFFF7E7E3C1800L)),
            Map.entry("run", new Icon(0xFF9FE8FF, 0x3838383C3F3F0000L)), Map.entry("eye", new Icon(0xFFE6DCFF, 0x003C429999423C00L)),
            Map.entry("food", new Icon(0xFFE0A060, 0x0E1F1F1E3860C080L)), Map.entry("leaf", new Icon(0xFF7FE06A, 0x071E3E7C78608000L)),
            Map.entry("ppl", new Icon(0xFFFFC0C8, 0x30307A7E7A323500L)), Map.entry("star", new Icon(0xFFFFE08A, 0x1818FF7E3C664200L)),
            Map.entry("arrow", new Icon(0xFF8DFA8D, 0x001018FEFE181000L)));

    /** k — скільки одиниць полотна в одному пікселі. */
    static void draw(GuiGraphics g, String name, float x, float y, int k, float a) {
        Icon i = ALL.get(name);
        if (i == null || a < .04f) return;
        int c = Txt.fade(i.color, a), x0 = Math.round(x), y0 = Math.round(y);
        for (int r = 0; r < 8; r++) {
            int row = (int) (i.rows >>> 56 - r * 8) & 255;
            for (int q = 0; q < 8; q++) if ((row >> 7 - q & 1) != 0) {
                int from = q;
                while (q < 7 && (row >> 6 - q & 1) != 0) q++;
                g.fill(x0 + from * k, y0 + r * k, x0 + (q + 1) * k, y0 + (r + 1) * k, c);
            }
        }
    }

    private Icons() {}
}
