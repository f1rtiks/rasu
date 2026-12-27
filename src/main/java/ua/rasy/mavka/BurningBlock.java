package ua.rasy.mavka;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Гілка священного дерева: 0 тліє, 1 горить, 2 згоріла й ось-ось обламається. */
public class BurningBlock extends Block {
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 2);

    public BurningBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(HEAT, 1)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HEAT); }
}
