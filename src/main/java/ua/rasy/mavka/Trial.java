package ua.rasy.mavka;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import ua.rasy.Quests;

/** Один квест Мавки. m — стан спроби, зникає разом із нею. */
interface Trial {
    default boolean ready(ServerPlayer p) { return true; }
    /** Текст сповіщення «квест узято» або null, якщо почати не вдалося. */
    Component begin(ServerPlayer p, CompoundTag m);
    void second(ServerPlayer p, CompoundTag m);
    int steps(CompoundTag m);
    void describe(ServerPlayer p, CompoundTag m, Quests.Tale t);
    default void died(ServerPlayer p, CompoundTag m, LivingEntity dead, Entity killer) {}
    /** Прибрати поставлені блоки; істоти зникають самі. */
    default void clear(ServerPlayer p, CompoundTag m) {}
}
