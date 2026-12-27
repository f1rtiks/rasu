package ua.rasy.folk;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Ворог із мода й заміна, якщо мода немає. word — як його названо в тексті дерева, else_ — чим це слово замінити.
 * Назва «~слово» означає: будь-який мод, у якого істота так зветься (Unbound не публікує своїх id).
 */
public record Foe(String word, String else_, String... ids) {
    public static Foe of(String word, String else_, String... ids) { return new Foe(word, else_, ids); }

    private static String find(String id) {
        if (!id.startsWith("~")) return BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(id)) ? id : null;
        return BuiltInRegistries.ENTITY_TYPE.keySet().stream().filter(k -> !k.getNamespace().equals("minecraft") && k.getPath().equals(id.substring(1)))
                .map(ResourceLocation::toString).sorted().findFirst().orElse(null);
    }

    /** Перший, хто є на цьому сервері. */
    public String id() {
        for (String i : ids) { String f = find(i); if (f != null) return f; }
        return "minecraft:warden";
    }

    /** Чи замість названого стоїть заміна. */
    public boolean replaced() { return !id().equals(find(ids[0])); }

    /** Пара «слово в races.json → слово на цьому сервері», якщо справжнього боса немає. */
    java.util.List<String> words() { return replaced() && !word.isEmpty() ? java.util.List.of(word, else_) : java.util.List.of(); }
}
