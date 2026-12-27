package ua.rasy;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.*;

/** Прибирає сувої з расовими закляттями з будь-якої здобичі: скрині, моби, боси. */
public class NoRacialSpellsModifier extends LootModifier {
    public static final MapCodec<NoRacialSpellsModifier> CODEC = RecordCodecBuilder.mapCodec(i ->
            codecStart(i).apply(i, NoRacialSpellsModifier::new));

    public NoRacialSpellsModifier(LootItemCondition[] c) { super(c); }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        loot.removeIf(RacialSpells::holdsRacial);
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() { return CODEC; }
}
