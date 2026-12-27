package ua.rasy;

/** Навичка раси: ступінь, на якому відкривається, кількість рівнів і закляття, якщо вона ним є. index — місце в дереві (races.json). */
public final class Skill {
    /** Ціна рівня навички в рівнях досвіду; індекс — рівень, який купуємо. */
    public static final int[] COST = {0, 0, 5, 10, 15, 25};
    public final Kin kin;
    /** Під цією назвою рівень лежить у збереженні гравця, тож її не міняти. */
    public final String name;
    public final int index, tier, max;
    public final String spell;

    Skill(Kin kin, String name, int index, int tier, int max, String spell) {
        this.kin = kin; this.name = name; this.index = index; this.tier = tier; this.max = max; this.spell = spell;
    }

    /** Під яким id навичка стоїть у колі заклять: справжнє закляття або наше {@link Knack}; порожньо, якщо її не вмикають. */
    public String wheel() { return !spell.isEmpty() ? spell : kin.isActive(this) ? Knack.id(this).toString() : ""; }
}
