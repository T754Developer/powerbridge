package com.powerbridge;

import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.george_vi.electroenergetics.foundation.base.SimpleElectricalDeviceBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.patryk3211.powergrid.electricity.base.IElectric;
import org.patryk3211.powergrid.electricity.base.ITerminalPlacement;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;

import java.util.LinkedHashMap;
import java.util.Map;

/** North side: Electro Energetics nodes. South side: Power Grid terminals (+ west, - east). */
public class BridgeBlock extends SimpleElectricalDeviceBlock<BridgeDevice> implements IElectric, IBE<BridgeBlockEntity> {
    private static final VoxelShape SHAPE = Shapes.or(
            box(0, 0, 0, 16, 8, 16),
            box(2, 8, 11, 5, 11, 14),
            box(11, 8, 11, 14, 11, 14));

    private static final ITerminalPlacement[] TERMINALS = {
            new TerminalBoundingBox(Component.literal("+"), 2, 8, 11, 5, 11, 14),
            new TerminalBoundingBox(Component.literal("-"), 11, 8, 11, 14, 11, 14)
    };

    public final boolean threePhase;

    public BridgeBlock(Properties properties, boolean threePhase) {
        super(properties);
        this.threePhase = threePhase;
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
        return id >= 0 && id < x.length ? new Vec3(x[id] / 16, 10 / 16d, 3 / 16d) : null;
    }

    @Override
    public SimulatedDeviceType<BridgeDevice> getDevice() {
        return PowerBridge.BRIDGE_DEVICE.get();
    }

    @Override
    public int terminalCount() {
        return TERMINALS.length;
    }

    @Override
    public ITerminalPlacement terminal(BlockState state, int index) {
        return index >= 0 && index < TERMINALS.length ? TERMINALS[index] : null;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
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
