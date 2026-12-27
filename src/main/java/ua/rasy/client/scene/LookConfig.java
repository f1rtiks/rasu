package ua.rasy.client.scene;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.*;

/** config/rasy-look-client.toml: що вимкнути тим, кому заважають тряска, спалахи чи край екрана. */
public final class LookConfig {
    private static final Builder BUILDER = new Builder();
    public static final BooleanValue SHAKE = BUILDER.comment("Чи трясеться камера у сценах квестів").define("look.shake", true);
    public static final BooleanValue FLASH = BUILDER.comment("Чи спалахує екран від блискавок і печаток").define("look.flash", true);
    public static final BooleanValue EDGE = BUILDER.comment("Чи розжарюється край екрана").define("look.edge", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private LookConfig() {}
}
