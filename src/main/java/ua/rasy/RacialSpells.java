package ua.rasy;

import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import io.redspace.ironsspellbooks.api.config.*;
import io.redspace.ironsspellbooks.api.events.*;
import io.redspace.ironsspellbooks.api.spells.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;

/** Расові закляття: не крафтяться, не випадають, не вписуються в книгу й не читаються з сувою. */
@EventBusSubscriber(modid = Rasy.ID)
public final class RacialSpells {
    /** Закляття, які належать хоч одній расі. */
    private static final Set<String> SPELLS = new HashSet<>();
    static { for (Kin k : Kins.ALL) for (Skill s : k.skills) if (!s.wheel().isEmpty()) SPELLS.add(s.wheel()); }

    /** Закляття, які з рівнями дорожчали понад увесь запас мани раси (100, у Чугайстра 50): з цим множником вистачає й на п'ятий рівень. */
    private static final Map<String, Double> CHEAPER = Map.of("irons_spellbooks:black_hole", .14, "irons_spellbooks:portal", .4, "irons_spellbooks:charge", .66,
            "irons_spellbooks:stomp", .55, "irons_spellbooks:earthquake", .55, "irons_spellbooks:oakskin", .76);

    /** Навичка гравця, що є цим закляттям; те саме закляття може бути в кількох рас. */
    private static Skill skill(ServerPlayer p, String spell) {
        Kin k = Kins.of(p);
        if (k != null) for (Skill s : k.skills) if (s.wheel().equals(spell)) return s;
        return null;
    }
    /** Закляття, яке саме зараз запускає расова здібність; усе інше — чужі джерела. */
    private static String own;

    /** Дія rasy:cast для JSON здібностей: чари раси рівня, до якого гравець їх прокачав. */
    static void registerCast() {
        Map<String, Consumer<ServerPlayer>> ready = new HashMap<>();
        NeoOriginsAPI.registerEntityAction(Rasy.id("cast"), Codec.STRING.fieldOf("spell").codec(), (p, spell) -> {
            Skill s = skill(p, spell);
            if (s == null || Wheel.on(p)) return;
            int level = Quests.level(p, s);
            if (level == 0 || Kins.of(p) instanceof ua.rasy.folk.Folk f && !f.allowed(p, s)) return;
            own = spell;
            try {
                ready.computeIfAbsent(spell + level, k -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("type", "neoorigins:cast_iron_spell");
                    o.addProperty("spell", spell);
                    o.addProperty("level", level);
                    o.addProperty("consume_mana", true);
                    o.addProperty("trigger_cooldown", true);
                    o.addProperty("mode", "channel");
                    return NeoOriginsAPI.parseAction(o, "rasy:cast");
                }).accept(p);
            } finally { own = null; }
        });
        NeoOriginsAPI.registerEntityAction(Rasy.id("use"), Codec.STRING.fieldOf("skill").codec(), (p, skill) -> { Kin k = Kins.of(p); if (k != null && !Wheel.on(p)) k.use(p, skill); });
    }

    public static boolean isRacial(String spell) { return SPELLS.contains(spell); }

    public static boolean holdsRacial(ItemStack stack) {
        return ISpellContainer.isSpellContainer(stack) && ISpellContainer.get(stack).getActiveSpells().stream()
                .anyMatch(s -> isRacial(s.getSpell().getSpellId()));
    }

    @SubscribeEvent
    static void noCrafting(ModifyDefaultConfigValuesEvent e) {
        String id = e.getSpell().getSpellId();
        if (isRacial(id)) e.setDefaultValue(SpellConfigParameter.ALLOW_CRAFTING, false);
        if (CHEAPER.containsKey(id)) e.setDefaultValue(SpellConfigParameter.MANA_MULTIPLIER, CHEAPER.get(id));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void noForeignCast(SpellPreCastEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !isRacial(e.getSpellId())
                || e.getCastSource() == CastSource.COMMAND) return;
        Skill s = skill(p, e.getSpellId());
        // коло завжди кастує з джерелом SPELLBOOK; сувої та речі з тим самим закляттям мають інше
        boolean from = Wheel.on(p) ? e.getCastSource() == CastSource.SPELLBOOK : e.getSpellId().equals(own);
        if (s != null && Quests.level(p, s) > 0 && from) {
            if (Wheel.on(p) && s.kin instanceof ua.rasy.folk.Folk f && !f.allowed(p, s)) e.setCanceled(true);     // раса сама каже чому
        } else {
            e.setCanceled(true);
            p.displayClientMessage(Rasy.t("spell.locked").withStyle(ChatFormatting.RED), true);
        }
    }

    @SubscribeEvent
    static void noInscribe(InscribeSpellEvent e) {
        if (isRacial(e.getSpellData().getSpell().getSpellId())) {
            e.setCanceled(true);
            e.getEntity().displayClientMessage(Rasy.t("spell.locked").withStyle(ChatFormatting.RED), true);
        }
    }

    private RacialSpells() {}
}
