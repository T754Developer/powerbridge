package com.powerbridge;

import com.george_vi.electroenergetics.devices.device.DevicesSavedData;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.sim.node.ProvidedVoltageSourceCoupling;

import java.util.List;
import java.util.Locale;

/** Power Grid side: a voltage source limited by the energy in the Electro Energetics buffer. */
public class BridgeBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation {
    private ScrollValueBehaviour voltage;
    private ProvidedVoltageSourceCoupling output;
    private float sourceVoltage;
    private float sourceResistance = 1000;
    private float inputPower;
    private float inputVoltage;
    private float inputCurrent;
    private float outputPower;
    private float outputVoltage;
    private float outputCurrent;

    public BridgeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        voltage = new ScrollValueBehaviour(Component.translatable("powerbridge.output_voltage"), this, new SideSlot());
        voltage.between(1, PowerBridge.CONFIG.isLoaded() ? PowerBridge.MAX_VOLTAGE.get() : 240);
        voltage.value = 24;
        voltage.withFormatter(v -> v + "V");
        behaviours.add(voltage);
    }

    @Override
    public void buildCircuit(CircuitBuilder builder) {
        builder.setTerminalCount(2);
        output = new ProvidedVoltageSourceCoupling(builder.terminalNode(0), builder.terminalNode(1), 1f);
        output.setVoltageProvider(() -> sourceVoltage);
        output.setResistanceProvider(() -> sourceResistance);
        builder.add(output);
    }

    @Override
    public void electricalTick() {
        if (!(level instanceof ServerLevel serverLevel) || output == null)
            return;
        BridgeDevice device = DevicesSavedData.load(serverLevel).getDevice(worldPosition, BridgeDevice.class);
        if (device == null)
            return;

        boolean enabled = !level.hasNeighborSignal(worldPosition);
        device.setEnabled(enabled);

        // Power delivered to the grid during the last solve (source current is negative).
        double current = output.getCurrent();
        double delivered = Math.max(0,
                -current * output.getVoltage() - current * current * output.getResistance());
        double deliveredCurrent = Math.max(0, -current);
        double deliveredVoltage = deliveredCurrent > 1e-6 ? delivered / deliveredCurrent : sourceVoltage;
        double efficiency = PowerBridge.EFFICIENCY.get();
        device.take(delivered / efficiency);

        double available = Math.min(PowerBridge.MAX_POWER.get(), device.stored()) * efficiency;
        if (enabled && available > 1) {
            sourceVoltage = voltage.getValue();
            // A source with resistance V^2 / 4P can deliver at most P, and sags when overloaded.
            sourceResistance = (float) Math.max(0.05, (double) sourceVoltage * sourceVoltage / (4 * available));
        } else {
            sourceVoltage = 0;
            sourceResistance = 1000;
        }

        if (level.getGameTime() % 10 == 0) {
            inputPower = (float) device.inputPower();
            inputVoltage = (float) device.inputVoltage();
            inputCurrent = (float) device.inputCurrent();
            outputPower = (float) delivered;
            outputVoltage = (float) deliveredVoltage;
            outputCurrent = (float) deliveredCurrent;
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.translatable("powerbridge.input",
                format(inputVoltage), Math.round(inputPower), format(inputCurrent)));
        tooltip.add(Component.translatable("powerbridge.output",
                format(outputVoltage), Math.round(outputPower), format(outputCurrent)));
        return true;
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("InputPower", inputPower);
        tag.putFloat("InputVoltage", inputVoltage);
        tag.putFloat("InputCurrent", inputCurrent);
        tag.putFloat("OutputPower", outputPower);
        tag.putFloat("OutputVoltage", outputVoltage);
        tag.putFloat("OutputCurrent", outputCurrent);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inputPower = tag.getFloat("InputPower");
        inputVoltage = tag.getFloat("InputVoltage");
        inputCurrent = tag.getFloat("InputCurrent");
        outputPower = tag.getFloat("OutputPower");
        outputVoltage = tag.getFloat("OutputVoltage");
        outputCurrent = tag.getFloat("OutputCurrent");
    }

    private static class SideSlot extends ValueBoxTransform.Sided {
        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 4, 16);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            return direction.getAxis().isHorizontal();
        }
    }
}
