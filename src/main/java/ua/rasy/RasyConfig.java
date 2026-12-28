package ua.rasy;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.*;

/** config/rasy-common.toml: числа балансу, які зручно крутити без перезбирання мода. */
public final class RasyConfig {
    private static final Builder B = new Builder();

    public static final DoubleValue SUN_DAMAGE = B.comment("Шкода від сонця за секунду (2.0 = одне серце)")
            .defineInRange("upyr.sun_damage", 2.0, 0.0, 100.0);
    public static final IntValue[] LEVEL_COST = {
            cost("II", 20), cost("III", 40), cost("IV", 70), cost("V", 100)};
    public static final IntValue VILLAGE_GAP = B.comment("Нічний гість: мінімальна відстань між селами, блоків")
            .defineInRange("upyr.village_gap", 150, 1, 10000);
    public static final IntValue ROAD = B.comment("Дорога без світанку: приблизна довжина шляху, блоків")
            .defineInRange("upyr.road_blocks", 2000, 50, 100000);
    public static final IntValue FEAST_NIGHTS = B.comment("Кривавий бенкет: скільки ночей дається")
            .defineInRange("upyr.feast_nights", 3, 1, 100);

    public static final DoubleValue NETHER_DAMAGE = B.comment("Мавка: шкода Незеру раз на 3 секунди (1.0 = пів серця)")
            .defineInRange("mavka.nether_damage", 1.0, 0.0, 100.0);
    public static final IntValue SPROUT_SECONDS = B.comment("Украдена насінина: скільки секунд росте паросток")
            .defineInRange("mavka.sprout_seconds", 180, 10, 3600);
    public static final IntValue BLOSSOM = B.comment("Украдена насінина: скільки разів зі ста паросток одразу стає рожевим деревом")
            .defineInRange("mavka.blossom_chance", 10, 0, 100);
    public static final IntValue SEARCH = B.comment("Зниклі вогники: як далеко шукати біоми духів, блоків")
            .defineInRange("mavka.spirit_search", 5000, 100, 20000);
    public static final IntValue ESCORT = B.comment("Проводи: довжина дороги, блоків")
            .defineInRange("mavka.escort_length", 1500, 100, 20000);
    public static final IntValue SIEGE_MINUTES = B.comment("Серце пущі: скільки приблизно хвилин триває бій за дерево")
            .defineInRange("mavka.heart_minutes", 6, 2, 60);

    public static final IntValue GUIDE_BOSS = B.comment("Лінія до боса чи села: скільки рівнів досвіду коштує кожна ціль окремо")
            .defineInRange("guide.levels_boss", 5, 1, 1000);
    public static final IntValue GUIDE_MOB = B.comment("Лінія до звичайного моба поруч: скільки рівнів досвіду")
            .defineInRange("guide.levels_mob", 3, 1, 1000);

    private static IntValue cost(String tier, int def) {
        return B.comment("Для всіх рас: скільки рівнів досвіду спалює ступінь " + tier)
                .defineInRange("upyr.levels_for_" + tier, def, 0, 10000);
    }

    public static final ModConfigSpec SPEC = B.build();

    private RasyConfig() {}
}
