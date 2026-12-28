package ua.rasy.client;

import com.google.gson.*;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.IntToDoubleFunction;
import java.util.regex.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;
import ua.rasy.Skill;

/**
 * Характеристики навички з assets/rasy/ui/skills.json: опис, рядки чисел і умови. Рядок — [піктограма, назва, значення, одиниця, префікс];
 * значення — стале, масив на кожен рівень або «@0/2»: число з підказки Iron's Spells за номером, поділене чи помножене.
 * «@mana», «@cast» і «@cd» замість рядка беруть ціну, каст і перезарядку заклинання. Тож числа заклять збігаються з сервером і спорядженням гравця.
 */
record SkillCard(String text, List<Row> rows, List<String> notes) {
    /** Значення на кожен рівень; cost — більше тут гірше. */
    record Row(String icon, String name, String[] value, String unit, boolean cost) {
        String at(int level) { return value[Math.min(level, value.length) - 1]; }
    }

    private static final JsonObject ALL;
    private static final Pattern LIVE = Pattern.compile("@(\\d)(?:([*/])([\\d.]+))?"), NUMBER = Pattern.compile("-?\\d+(?:\\.\\d+)?");

    static {
        try (Reader in = new InputStreamReader(Objects.requireNonNull(SkillCard.class.getResourceAsStream("/assets/rasy/ui/skills.json")), StandardCharsets.UTF_8)) {
            ALL = JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    /** Картка навички або null, якщо характеристик для неї ще не записано. */
    static SkillCard of(Skill s, String node, Player p) {
        JsonObject race = ALL.getAsJsonObject(s.kin.id), o = race == null ? null : race.getAsJsonObject(node);
        if (o == null) return null;
        AbstractSpell spell = s.spell.isEmpty() ? null : SpellRegistry.getSpell(s.spell);
        List<Row> rows = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("s")) {
            Row r = e.isJsonArray() ? row(e.getAsJsonArray(), s, spell, p) : spell == null ? null : cast(e.getAsString(), s, spell, p);
            if (r != null) rows.add(r);
        }
        return new SkillCard(o.get("d").getAsString(), rows, o.getAsJsonArray("c").asList().stream().map(JsonElement::getAsString).toList());
    }

    private static Row row(JsonArray a, Skill s, AbstractSpell spell, Player p) {
        JsonElement v = a.get(2);
        String unit = a.size() > 3 ? a.get(3).getAsString() : "", pre = a.size() > 4 ? a.get(4).getAsString() : "";
        String[] out;
        if (v.isJsonArray()) out = v.getAsJsonArray().asList().stream().map(e -> e.getAsJsonPrimitive().isNumber() ? pre + number(e.getAsDouble()) : e.getAsString()).toArray(String[]::new);
        else {
            Matcher m = LIVE.matcher(v.getAsString());
            if (!m.matches()) out = new String[]{v.getAsString()};
            else {
                if (spell == null) return null;
                double by = m.group(2) == null ? 1 : Double.parseDouble(m.group(3)), k = "/".equals(m.group(2)) ? 1 / by : by;
                out = new String[s.max];
                for (int l = 1; l <= s.max; l++) {
                    double x = info(spell, l, p, m.group(1).charAt(0) - '0');
                    if (Double.isNaN(x)) return null;
                    out[l - 1] = pre + number(x * k);
                }
            }
        }
        return new Row(a.get(0).getAsString(), a.get(1).getAsString(), out, unit, false);
    }

    /** Ціна, каст і перезарядка. Закляття, яке тримають, бере ману двічі на секунду. */
    private static Row cast(String what, Skill s, AbstractSpell spell, Player p) {
        boolean held = spell.getCastType() == CastType.CONTINUOUS;
        switch (what) {
            case "@mana": return each("mana", "Мана", s, l -> spell.getManaCost(l) * (held ? 2 : 1), held ? "за с" : "", true);
            case "@cast":
                if (spell.getCastType() == CastType.INSTANT) return new Row("cast", "Каст", new String[]{"миттєво"}, "", false);
                return each("cast", held ? "Тримати до" : "Каст", s, l -> spell.getEffectiveCastTime(l, p) / 20.0, "с", false);
            default:
                double sec = MagicManager.getEffectiveSpellCooldown(spell, p, CastSource.SPELLBOOK) / 20.0;
                return new Row("cd", "Перезарядка", new String[]{number(sec < 120 ? sec : sec / 60)}, sec < 120 ? "с" : "хв", false);
        }
    }

    private static Row each(String icon, String name, Skill s, IntToDoubleFunction f, String unit, boolean cost) {
        String[] v = new String[s.max];
        for (int l = 1; l <= s.max; l++) v[l - 1] = number(f.applyAsDouble(l));
        return new Row(icon, name, v, unit, cost);
    }

    /** Перше число n-го рядка підказки закляття; час («1m 10s») у секундах. */
    private static double info(AbstractSpell spell, int level, Player p, int n) {
        List<? extends Component> all = spell.getUniqueInfo(level, p);
        if (n >= all.size() || !(all.get(n).getContents() instanceof TranslatableContents t) || t.getArgs().length == 0) return Double.NaN;
        String s = t.getArgs()[0] instanceof Component c ? c.getString() : String.valueOf(t.getArgs()[0]);
        Matcher m = NUMBER.matcher(s);
        double sum = Double.NaN;
        while (m.find()) sum = (Double.isNaN(sum) ? 0 : sum) + Double.parseDouble(m.group()) * (s.startsWith("m", m.end()) ? 60 : 1);
        return sum;
    }

    /** Не більше двох знаків після коми, без зайвих нулів, зі справжнім мінусом. */
    private static String number(double v) {
        return new java.math.BigDecimal(v).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',').replace('-', '−');
    }
}
