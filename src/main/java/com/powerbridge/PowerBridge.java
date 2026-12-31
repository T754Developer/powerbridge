package com.powerbridge;

import com.george_vi.electroenergetics.CEERegistries;
import com.george_vi.electroenergetics.devices.device.SimulatedDeviceType;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(PowerBridge.ID)
public class PowerBridge {
    public static final String ID = "powerbridge";

    public static final ModConfigSpec CONFIG;
    public static final ModConfigSpec.DoubleValue MAX_POWER;
    public static final ModConfigSpec.DoubleValue EFFICIENCY;
    public static final ModConfigSpec.IntValue MAX_VOLTAGE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MAX_POWER = b.comment("Maximum input power in watts").defineInRange("maxPower", 2000d, 1d, 1_000_000d);
        EFFICIENCY = b.comment("Output power / input power").defineInRange("efficiency", 0.9d, 0.1d, 1d);
        MAX_VOLTAGE = b.comment("Highest selectable output voltage").defineInRange("maxVoltage", 240, 1, 10_000);
        CONFIG = b.build();
    }

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private static final DeferredRegister<SimulatedDeviceType<?>> DEVICES =
            DeferredRegister.create(CEERegistries.SIMULATED_DEVICE_TYPE, ID);

    public static final DeferredBlock<BridgeBlock> DC_BRIDGE = BLOCKS.register("dc_bridge",
            () -> new BridgeBlock(BlockBehaviour.Properties.of().strength(2f).noOcclusion(), false));
    public static final DeferredBlock<BridgeBlock> THREE_PHASE_BRIDGE = BLOCKS.register("three_phase_bridge",
            () -> new BridgeBlock(BlockBehaviour.Properties.of().strength(2f).noOcclusion(), true));

    public static final DeferredItem<BlockItem> DC_ITEM = ITEMS.registerSimpleBlockItem(DC_BRIDGE);
    public static final DeferredItem<BlockItem> THREE_PHASE_ITEM = ITEMS.registerSimpleBlockItem(THREE_PHASE_BRIDGE);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> POWERBRIDGE_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.powerbridge"))
                    .icon(() -> DC_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(DC_ITEM.get());
                        output.accept(THREE_PHASE_ITEM.get());
                    })
                    .build());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BridgeBlockEntity>> BRIDGE_BE =
            BLOCK_ENTITIES.register("bridge", () -> BlockEntityType.Builder
                    .of(PowerBridge::createBlockEntity, DC_BRIDGE.get(), THREE_PHASE_BRIDGE.get())
                    .build(null));

    public static final DeferredHolder<SimulatedDeviceType<?>, SimulatedDeviceType<BridgeDevice>> BRIDGE_DEVICE =
            DEVICES.register("bridge", () -> new SimulatedDeviceType<>(
                    ResourceLocation.fromNamespaceAndPath(ID, "bridge"),
                    (type, level, pos, sd) -> new BridgeDevice(level, pos, sd, type)));

    private static BridgeBlockEntity createBlockEntity(net.minecraft.core.BlockPos pos,
                                                       net.minecraft.world.level.block.state.BlockState state) {
        return new BridgeBlockEntity(BRIDGE_BE.get(), pos, state);
    }

    public PowerBridge(IEventBus bus, ModContainer container) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        CREATIVE_TABS.register(bus);
        DEVICES.register(bus);
        container.registerConfig(ModConfig.Type.SERVER, CONFIG);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
                event.accept(DC_ITEM.get());
                event.accept(THREE_PHASE_ITEM.get());
            }
        });
    }
}
