package ua.rasy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

/** Невидимий блок під річчю квесту: його можна торкнути й у нього влучити, а саму річ малює клієнт ({@link Look}). */
public class MarkBlock extends Block {
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

    public MarkBlock(Properties p) { super(p); }

    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos at, CollisionContext c) { return SHAPE; }
}
