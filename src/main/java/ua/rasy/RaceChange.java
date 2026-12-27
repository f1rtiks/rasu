package ua.rasy;

import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import com.cyberday1.neoorigins.api.origin.SetOriginResult;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Зміна раси Серцем перевтілення. Поступ старої раси зберігається й чекає на повернення. */
@EventBusSubscriber(modid = Rasy.ID)
public final class RaceChange {
    private static final ResourceLocation ORB = ResourceLocation.fromNamespaceAndPath("neoorigins", "orb_of_origin");
    /** Перший ступінь раси або null, якщо вона ще не готова. */
    public static ResourceLocation origin(int race) {
        Kin k = Kins.at(race);
        return k == null ? null : Rasy.id(k.id + "_1");
    }

    /** Гравець підтвердив вибір у барабані. Серце витрачається, лише якщо раса справді змінилася. */
    public static boolean change(ServerPlayer p, int race) {
        Kin to = Kins.at(race), from = Kins.of(p);
        ItemStack heart = held(p);
        if (to == null || heart.isEmpty() || !p.isAlive() || to == from) return false;
        CompoundTag past = p.getData(Rasy.PAST_LIVES), life = past.getCompound(to.id);
        int tier = Math.max(1, life.getInt("tier"));
        if (from != null) past.put(from.id, Quests.save(p));
        ResourceLocation layer = NeoOriginsAPI.getOrigins(p).entrySet().stream()
                .filter(e -> e.getValue().getNamespace().equals(Rasy.ID)).map(Map.Entry::getKey).findFirst().orElse(Quests.LAYER);
        SetOriginResult r = NeoOriginsAPI.setOrigin(p, layer, Rasy.id(to.id + "_" + tier));
        if (r != SetOriginResult.SUCCESS) {
            Rasy.LOG.error("Зміна раси {} на {} не вдалася: {}", p.getScoreboardName(), to.id, r);
            return false;
        }
        heart.consume(1, p);
        Quests.restore(p, life);
        past.remove(to.id);
        ServerLevel l = p.serverLevel();
        l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY(.5), p.getZ(), 80, .5, .8, .5, .05);
        l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(.5), p.getZ(), 40, .4, .8, .4, .08);
        l.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .6f, .8f);
        return true;
    }

    private static ItemStack held(ServerPlayer p) {
        for (InteractionHand h : InteractionHand.values())
            if (p.getItemInHand(h).is(Rasy.HEART)) return p.getItemInHand(h);
        return ItemStack.EMPTY;
    }

    static boolean orb(ItemStack s) { return s.getItemHolder().is(ORB); }

    /** Сфера NeoOrigins міняла б расу майже задарма: рецепта вже немає, а знайдені раніше сфери не діють. */
    @SubscribeEvent
    static void noOrb(PlayerInteractEvent.RightClickItem e) {
        if (!orb(e.getItemStack())) return;
        if (e.getEntity() instanceof ServerPlayer p) p.displayClientMessage(Rasy.t("orb_off"), true);
        e.setCanceled(true);
    }

    private RaceChange() {}
}
