package ua.rasy.mavka;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;

/** Паросток квестової насінини. Росте не сам, а коли скаже квест. */
public class SproutBlock extends Block {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape[] SHAPE = {box(5, 0, 5, 11, 5, 11), box(4, 0, 4, 12, 9, 12), box(3, 0, 3, 13, 13, 13), box(2, 0, 2, 14, 16, 14)};

    public SproutBlock(Properties p) { super(p); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE); }
    /** Живий паросток малює клієнт. */
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos at, CollisionContext c) { return SHAPE[s.getValue(AGE)]; }
}
