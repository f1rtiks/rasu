package ua.rasy;

import io.redspace.ironsspellbooks.api.events.ModifySpellLevelEvent;
import io.redspace.ironsspellbooks.api.magic.*;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.capabilities.magic.PlayerCooldowns;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.folk.Folk;

/**
 * Вроджені закляття в колі Iron's Spells. Спосіб вибирає гравець у своєму меню; сервер складає список сам і надсилає його клієнтові,
 * бо номери в колі мають збігатися з обох боків. Поки коло ввімкнено, клавіші навичок раси не діють.
 */
@EventBusSubscriber(modid = Rasy.ID)
public final class Wheel {
    /** Iron's Spells впізнає джерело за назвою слота: spellbook… завжди бере ману й перезарядку, решта залежить від налаштувань сервера. */
    static final String SLOT = "spellbook_rasy";

    /** Закляття в колі: skill — номер навички раси, level — прокачаний рівень. */
    public record Entry(int skill, String spell, int level) {}

    private static final Set<UUID> ON = new HashSet<>();
    /** Що востаннє сказано клієнтові; після відродження гравець новий, тож кажемо знову. */
    private static final Map<ServerPlayer, List<Entry>> TOLD = new WeakHashMap<>();
    /** На клієнті: те, що надіслав сервер. */
    private static volatile List<Entry> mine = List.of();

    public static boolean on(ServerPlayer p) { return ON.contains(p.getUUID()); }

    public static void set(ServerPlayer p, boolean on) {
        if (on) ON.add(p.getUUID()); else ON.remove(p.getUUID());
        tell(p);
    }

    /** Список для власного клієнта; порожній — вибрано клавіші раси. */
    public static List<Entry> mine() { return mine; }

    public static void mine(List<Entry> list) { mine = List.copyOf(list); }

    /** Номер навички цього закляття або -1, якщо воно не вроджене. */
    public static int skill(String spell) {
        for (Entry e : mine) if (e.spell.equals(spell)) return e.skill;
        return -1;
    }

    static List<Entry> entries(LivingEntity e) {
        if (!(e instanceof ServerPlayer p)) return e instanceof Player c && c.isLocalPlayer() ? mine : List.of();
        Kin k = on(p) ? Kins.of(p) : null;
        if (k == null) return List.of();
        List<Entry> list = new ArrayList<>();
        for (Skill s : k.skills) if (!s.wheel().isEmpty() && Quests.level(p, s) > 0) list.add(new Entry(s.index, s.wheel(), Quests.level(p, s)));
        return list;
    }

    private static void tell(ServerPlayer p) {
        List<Entry> now = entries(p);
        if (!now.equals(TOLD.getOrDefault(p, List.of()))) PacketDistributor.sendToPlayer(p, new RasyNet.Innate(now));
        TOLD.put(p, now);
    }

    @SubscribeEvent
    static void fill(SpellSelectionManager.SpellSelectionEvent e) {
        for (Entry n : entries(e.getEntity())) {
            SpellData d = new SpellData(SpellRegistry.getSpell(n.spell), n.level);
            boolean there = false;
            // те саме закляття з книги стає вродженим: інакше його рівень залежав би від знайденої книги
            for (var o : e.getManager().getAllSpells()) if (o.spellData.getSpell().getSpellId().equals(n.spell)) { o.spellData = d; there |= o.slot.startsWith("spellbook"); }
            if (!there) e.addSelectionOption(d, SLOT, n.skill);
        }
    }

    /** Рівень вродженого закляття дає лише дерево навичок, як і з клавіш раси. */
    @SubscribeEvent
    static void level(ModifySpellLevelEvent e) {
        for (Entry n : entries(e.getEntity())) if (n.spell.equals(e.getSpell().getSpellId())) e.setLevel(e.getBaseLevel());
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 5 != 0) return;
        tell(p);
        if (on(p) && Kins.of(p) instanceof Folk k) cooldowns(p, k);
    }

    /** Перезарядку форм веде раса; колу Iron's Spells показуємо ту саму. */
    private static void cooldowns(ServerPlayer p, Folk k) {
        MagicData m = MagicData.getPlayerMagicData(p);
        if (m.isCasting()) return;                       // пакет із перезарядками обриває каст на клієнті
        PlayerCooldowns c = m.getPlayerCooldowns();
        boolean changed = false;
        for (Skill s : k.skills) if (k.isActive(s)) {
            var had = c.getSpellCooldowns().get(s.wheel());
            int left = Folk.cooling(p, s), shown = had == null ? 0 : had.getCooldownRemaining();
            if (Math.abs(left - shown) <= 25) continue;
            if (left > 0) c.addCooldown(s.wheel(), Math.max(left, Folk.pause(p, s)), left); else c.removeCooldown(s.wheel());
            changed = true;
        }
        if (changed) c.syncToPlayer(p);
    }

    @SubscribeEvent
    static void quit(PlayerEvent.PlayerLoggedOutEvent e) { ON.remove(e.getEntity().getUUID()); }

    private Wheel() {}
}
