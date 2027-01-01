package com.powerbridge;

import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.george_vi.electroenergetics.foundation.base.SimpleElectricalDeviceBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.patryk3211.powergrid.electricity.base.IElectric;
import org.patryk3211.powergrid.electricity.base.ITerminalPlacement;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import java.util.LinkedHashMap;
import java.util.Map;

/** The Electro Energetics input nodes are opposite the Power Grid output terminals. */
public class BridgeBlock extends SimpleElectricalDeviceBlock<BridgeDevice> implements IElectric, IBE<BridgeBlockEntity> {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty MOUNTED = BooleanProperty.create("mounted");
    private static final VoxelShape SHAPE = Shapes.or(
            box(1, 1, 2, 15, 4, 14),
            box(2, 4, 3, 14, 5, 13),
            box(2, 4, 2, 5, 6, 5),
            box(11, 4, 2, 14, 6, 5));

    private static final Component[] TERMINAL_LABELS = {
            Component.literal("+"), Component.literal("-")
    };
    private static final int[][] TERMINAL_BOUNDS = {
            {2, 4, 2, 5, 6, 5},
            {11, 4, 2, 14, 6, 5}
    };

    public final boolean threePhase;

    public BridgeBlock(Properties properties, boolean threePhase) {
        super(properties);
        this.threePhase = threePhase;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(MOUNTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, MOUNTED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        boolean mounted = clickedFace.getAxis().isHorizontal();
        Direction facing = mounted ? clickedFace : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing).setValue(MOUNTED, mounted);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Map<Integer, Vec3> getNodePositions(Level level, BlockPos pos, BlockState state) {
        Map<Integer, Vec3> nodes = new LinkedHashMap<>();
        for (int id = 0; id < (threePhase ? 3 : 2); id++)
            nodes.put(id, getNodePosition(level, pos, state, id));
        return nodes;
    }

    @Override
    public Vec3 getNodePosition(Level level, BlockPos pos, BlockState state, int id) {
        double[] x = threePhase ? new double[]{3, 8, 13} : new double[]{3, 13};
        if (id < 0 || id >= x.length)
            return null;
        Vec3 local = orient(state, x[id], 5, 13);
        return new Vec3(pos.getX() + local.x / 16, pos.getY() + local.y / 16, pos.getZ() + local.z / 16);
    }

    @Override
    public SimulatedDeviceType<BridgeDevice> getDevice() {
        return PowerBridge.BRIDGE_DEVICE.get();
    }

    @Override
    public int terminalCount() {
        return TERMINAL_BOUNDS.length;
    }

    @Override
    public ITerminalPlacement terminal(BlockState state, int index) {
        if (index < 0 || index >= TERMINAL_BOUNDS.length)
            return null;
        double[] bounds = orientBounds(state, TERMINAL_BOUNDS[index]);
        return new TerminalBoundingBox(TERMINAL_LABELS[index],
                (int) bounds[0], (int) bounds[1], (int) bounds[2],
                (int) bounds[3], (int) bounds[4], (int) bounds[5]);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = SHAPE;
        double[] inputX = threePhase ? new double[]{3, 8, 13} : new double[]{3, 13};
        for (double x : inputX)
            shape = Shapes.or(shape, box(x - 1, 4, 12, x + 1, 6, 14));
        VoxelShape oriented = Shapes.empty();
        for (AABB box : shape.toAabbs()) {
            double[] bounds = orientBounds(state, new int[]{
                    (int) (box.minX * 16), (int) (box.minY * 16), (int) (box.minZ * 16),
                    (int) (box.maxX * 16), (int) (box.maxY * 16), (int) (box.maxZ * 16)
            });
            oriented = Shapes.or(oriented, Shapes.box(
                    bounds[0] / 16, bounds[1] / 16, bounds[2] / 16,
                    bounds[3] / 16, bounds[4] / 16, bounds[5] / 16));
        }
        return oriented;
    }

    private static double[] orientBounds(BlockState state, int[] bounds) {
        Vec3 first = orient(state, bounds[0], bounds[1], bounds[2]);
        Vec3 second = orient(state, bounds[3], bounds[4], bounds[5]);
        return new double[]{
                Math.min(first.x, second.x), Math.min(first.y, second.y), Math.min(first.z, second.z),
                Math.max(first.x, second.x), Math.max(first.y, second.y), Math.max(first.z, second.z)
        };
    }

    private static Vec3 orient(BlockState state, double x, double y, double z) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(MOUNTED)) {
            Vec3 point = new Vec3(x, 16 - z, y);
            return switch (facing) {
                case EAST -> new Vec3(16 - point.z, point.y, point.x);
                case NORTH -> new Vec3(16 - point.x, point.y, 16 - point.z);
                case WEST -> new Vec3(point.z, point.y, 16 - point.x);
                default -> point;
            };
        }
        return switch (facing) {
            case EAST -> new Vec3(16 - z, y, x);
            case SOUTH -> new Vec3(16 - x, y, 16 - z);
            case WEST -> new Vec3(z, y, 16 - x);
            default -> new Vec3(x, y, z);
        };
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<BridgeBlockEntity> getBlockEntityClass() {
        return BridgeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BridgeBlockEntity> getBlockEntityType() {
        return PowerBridge.BRIDGE_BE.get();
    }
}
