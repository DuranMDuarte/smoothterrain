package dev.duran.smoothterrain;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LayerBlock extends Block {
    public static final IntegerProperty NW = IntegerProperty.create("nw", 0, 4);
    public static final IntegerProperty NE = IntegerProperty.create("ne", 0, 4);
    public static final IntegerProperty SW = IntegerProperty.create("sw", 0, 4);
    public static final IntegerProperty SE = IntegerProperty.create("se", 0, 4);
    private static final Map<Integer, VoxelShape> SHAPES = new ConcurrentHashMap<>();
    public static final MapCodec<LayerBlock> CODEC = simpleCodec(LayerBlock::new);

    public LayerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NW, 1).setValue(NE, 1).setValue(SW, 1).setValue(SE, 1));
    }

    @Override
    protected MapCodec<LayerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NW, NE, SW, SE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int nw = state.getValue(NW), ne = state.getValue(NE), sw = state.getValue(SW), se = state.getValue(SE);
        return SHAPES.computeIfAbsent(((nw * 5 + ne) * 5 + sw) * 5 + se, key -> {
            VoxelShape shape = Shapes.empty();
            for (LayerGeometry.Box box : LayerGeometry.boxes(nw, ne, sw, se)) {
                shape = Shapes.joinUnoptimized(shape, Block.box(box.x0(), 0, box.z0(), box.x1(), box.height(), box.z1()),
                        BooleanOp.OR);
            }
            return shape.optimize();
        });
    }

    /** Disappears when the ground under it is dug out. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
            LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (direction == Direction.DOWN && !neighbour.isFaceSturdy(level, neighbourPos, Direction.UP)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }
}
