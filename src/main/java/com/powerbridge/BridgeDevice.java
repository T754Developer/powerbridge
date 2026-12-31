package com.powerbridge;

import com.george_vi.electroenergetics.devices.device.DevicesSavedData;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import com.george_vi.electroenergetics.foundation.device.SimpleElectricalDevice;
import com.george_vi.electroenergetics.simulation.BridgeCollector;
import com.george_vi.electroenergetics.simulation.SimulationResults;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

/** Electro Energetics side: a load that draws what the buffer is missing. Units: watts, watt-ticks. */
public class BridgeDevice extends SimpleElectricalDevice {
    private static final double OPEN = 999_999;
    private static final int[][] DC_PAIRS = {{0, 1}};
    private static final int[][] THREE_PHASE_PAIRS = {{0, 1}, {1, 2}, {2, 0}};

    private double stored;
    private double inputPower;
    private double inputVoltage;
    private double inputCurrent;
    private double resistance = OPEN;
    private double appliedResistance = OPEN;
    private boolean enabled = true;

    public BridgeDevice(Level level, BlockPos pos, DevicesSavedData sd, SimulatedDeviceType<?> type) {
        super(level, pos, sd, type);
    }

    private int[][] pairs() {
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof BridgeBlock block && block.threePhase
                ? THREE_PHASE_PAIRS : DC_PAIRS;
    }

    @Override
    public void preTick(BridgeCollector bridges) {
        appliedResistance = enabled && level.isLoaded(pos) ? resistance : OPEN;
        for (int[] pair : pairs())
            bridges.builder(pos).resistor(pair[0], pair[1], appliedResistance);
    }

    @Override
    public void postTick(SimulationResults results) {
        if (!level.isLoaded(pos))
            return;
        int[][] pairs = pairs();
        double sumSquares = 0;
        for (int[] pair : pairs)
            sumSquares += results.getVoltageAtSqr(pos, pair[0], pair[1]);

        inputPower = appliedResistance >= OPEN ? 0 : sumSquares / appliedResistance;
        // For three-phase input, report average line voltage and equivalent balanced line current.
        inputVoltage = Math.sqrt(sumSquares / pairs.length);
        inputCurrent = inputVoltage > 1e-6
                ? inputPower / (inputVoltage * Math.sqrt(pairs.length))
                : 0;
        double max = PowerBridge.MAX_POWER.get();
        double capacity = max * 2;
        stored = Math.min(capacity, stored + inputPower);

        double wanted = Math.min(max, capacity - stored);
        // Each pair has the same resistance, so P = sum(V^2) / R.
        resistance = wanted > 1 && sumSquares > 1 ? Math.max(0.5, sumSquares / wanted) : OPEN;
        // Probe with a light load to find out whether there is any voltage at all.
        if (wanted > 1 && sumSquares <= 1)
            resistance = 10_000;
    }

    public double stored() {
        return stored;
    }

    public double inputPower() {
        return inputPower;
    }

    public double inputVoltage() {
        return inputVoltage;
    }

    public double inputCurrent() {
        return inputCurrent;
    }

    public void take(double energy) {
        stored = Math.max(0, stored - energy);
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public void read(CompoundTag tag) {
        stored = tag.getDouble("Stored");
    }

    @Override
    public void write(CompoundTag tag) {
        tag.putDouble("Stored", stored);
    }
}
