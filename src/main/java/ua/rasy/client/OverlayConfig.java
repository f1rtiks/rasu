package ua.rasy.client;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.*;
import ua.rasy.client.gfx.*;

/** config/rasy-client.toml: які оверлеї показувати, де й якого розміру. Змінюється в меню налаштувань. */
final class OverlayConfig {
    /** Краї, місця обабіч хотбара (H ліворуч, B праворуч), середина, кути й вільне місце XY. */
    enum Place { L, R, T, H, B, C, TL, TR, BL, BR, XY }

    static final int MIN = 50, MAX = 200, STEP = 25;

    private static final Builder BUILDER = new Builder();
    static final BooleanValue SHOW = BUILDER.comment("Чи показувати оверлей навичок і мани").define("overlay.show", true);
    static final IntValue VARIANT = BUILDER.comment("Номер оверлея, 1-10").defineInRange("overlay.variant", 1, 1, Hud.COUNT);
    static final BooleanValue SPELLS = BUILDER.comment("Чи показувати в оверлеї закляття з книги, зброї та спорядження Iron's Spells; його власна панель заклять тоді схована").define("overlay.spells", true);
    static final BooleanValue WHEEL = BUILDER.comment("Де вроджені закляття: true — у колі Iron's Spells, кастуються його клавішею; false — на клавішах навичок NeoOrigins").define("skills.wheel", true);
    static final EnumValue<Place> PLACE = BUILDER.comment("Місце на екрані: краї L R T, біля хотбара H ліворуч і B праворуч, C середина, кути TL TR BL BR, XY довільне")
            .defineEnum("overlay.place", Place.B);
    static final IntValue SIZE = BUILDER.comment("Розмір у відсотках").defineInRange("overlay.size", 100, MIN, MAX);
    static final DoubleValue X = BUILDER.comment("Середина оверлея для місця XY, частка ширини й висоти екрана").defineInRange("overlay.x", .85, 0, 1);
    static final DoubleValue Y = BUILDER.defineInRange("overlay.y", .7, 0, 1);

    static final BooleanValue QUEST_SHOW = BUILDER.comment("Чи показувати оверлей квесту").define("quest.show", true);
    static final IntValue QUEST_VARIANT = BUILDER.comment("Вигляд оверлея квесту: 1 віконце, 2 гілочка, 3 орб").defineInRange("quest.variant", 1, 1, QuestHud.COUNT);
    static final EnumValue<Place> QUEST_PLACE = BUILDER.comment("Місце оверлея квесту: TL TR угорі, L R збоку, XY довільне").defineEnum("quest.place", Place.TR, Place.TL, Place.TR, Place.L, Place.R, Place.XY);
    static final IntValue QUEST_SIZE = BUILDER.comment("Розмір у відсотках").defineInRange("quest.size", 100, MIN, MAX);
    static final DoubleValue QUEST_X = BUILDER.comment("Середина оверлея квесту для місця XY").defineInRange("quest.x", .85, 0, 1);
    static final DoubleValue QUEST_Y = BUILDER.defineInRange("quest.y", .2, 0, 1);

    static final BooleanValue CAST_SHOW = BUILDER.comment("Чи показувати час дії закляття в стилі раси; якщо ні, його показує Iron's Spells").define("cast.show", true);
    static final IntValue CAST_VARIANT = BUILDER.comment("Вигляд часу дії закляття: 1 коріння, 2 дуга, 3 крапля").defineInRange("cast.variant", 2, 1, CastHud.COUNT);
    static final IntValue CAST_SIZE = BUILDER.comment("Розмір у відсотках").defineInRange("cast.size", 100, MIN, MAX);

    static final BooleanValue LINE_SHOW = BUILDER.comment("Чи показувати лінію до мети квесту").define("line.show", true);
    static final IntValue LINE_VARIANT = BUILDER.comment("Вигляд лінії: 1 брусок, 2 повідець, 3 кубики").defineInRange("line.variant", 1, 1, GuideLine.COUNT);
    static final IntValue LINE_SIZE = BUILDER.comment("Товщина у відсотках").defineInRange("line.size", 100, MIN, MAX);
    static final ModConfigSpec SPEC = BUILDER.build();

    /** Чи може варіант стояти в цьому місці. */
    static boolean fits(int variant, Place p) {
        return switch (p) { case H, B -> !Hud.free(variant); case XY -> Hud.free(variant); case C -> Hud.free(variant) || variant == 4; default -> true; };
    }

    /** Місце з налаштувань, а якщо варіант там не стоїть, то найближче дозволене. */
    static Place place(int variant) {
        Place p = PLACE.get();
        if (fits(variant, p)) return p;
        return Hud.free(variant) ? p == Place.H ? Place.BL : Place.BR : Place.B;
    }

    private OverlayConfig() {}
}
