package com.huwng.alterna.site;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.site.block.PanelButtonBlock;
import com.huwng.alterna.site.block.SignPlateBlock;
import com.huwng.alterna.site.crate.CrateTurnPayload;
import com.huwng.alterna.site.door.CrowbarItem;
import com.huwng.alterna.site.fan.FanBlock;
import com.huwng.alterna.site.fan.FanBlockEntity;
import com.huwng.alterna.site.frame.CatwalkBlock;
import com.huwng.alterna.site.frame.CatwalkStairsBlock;
import com.huwng.alterna.site.frame.ExtendingItem;
import com.huwng.alterna.site.frame.ScaffoldBlock;
import com.huwng.alterna.site.frame.TrussLadderBlock;
import com.huwng.alterna.site.pipe.PipeBlock;
import com.huwng.alterna.site.pipe.PipeTapBlock;
import com.huwng.alterna.site.pipe.PipeValveBlock;
import com.huwng.alterna.site.pipe.PipeValveBlockEntity;
import com.huwng.alterna.site.wire.CableBlock;
import com.huwng.alterna.site.block.ExitSignBlock;
import com.huwng.alterna.site.block.ExitSignBlockEntity;
import com.huwng.alterna.site.block.ShelfBlock;
import com.huwng.alterna.site.block.TubeLightBlock;
import com.huwng.alterna.site.block.TubeLightBlockEntity;
import com.huwng.alterna.site.crate.CrateActionPayload;
import com.huwng.alterna.site.crate.CrateEntity;
import com.huwng.alterna.site.crate.CrateItem;
import com.huwng.alterna.site.crate.CrateKind;
import com.huwng.alterna.site.crate.CrateMenu;
import com.huwng.alterna.site.door.BigDoorBlock;
import com.huwng.alterna.site.door.BigDoorBlockEntity;
import com.huwng.alterna.site.door.DoorKind;
import com.huwng.alterna.site.glow.GlowCubeEntity;
import com.huwng.alterna.site.glow.GlowCubeItem;
import com.huwng.alterna.site.laser.LaserPointerItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Things to build and work with: concrete, strip lights, big doors, racks and boxes, glow cubes and the laser pointer. */
public final class Site {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Alterna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Alterna.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Alterna.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Alterna.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Alterna.MODID);
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Alterna.MODID);
    /** In the order they appear in the creative tab. */
    private static final List<DeferredItem<?>> SHOWN = new ArrayList<>();

    public static final String[] CONCRETES = {"plaster_concrete", "dark_panel_concrete", "light_panel_concrete", "raw_concrete", "smooth_concrete"};
    private static final MapColor[] CONCRETE_COLORS = {MapColor.QUARTZ, MapColor.COLOR_GRAY, MapColor.COLOR_LIGHT_GRAY, MapColor.STONE, MapColor.COLOR_LIGHT_GRAY};

    static {
        for (int i = 0; i < CONCRETES.length; i++) {
            MapColor color = CONCRETE_COLORS[i];
            DeferredBlock<Block> full = block(CONCRETES[i], Block::new, concrete(color));
            block(CONCRETES[i] + "_stairs", p -> new StairBlock(full.get().defaultBlockState(), p), concrete(color));
            block(CONCRETES[i] + "_slab", SlabBlock::new, concrete(color));
            block(CONCRETES[i] + "_wall", WallBlock::new, concrete(color).forceSolidOn());
        }
    }

    public static final DeferredBlock<TubeLightBlock> TUBE_LIGHT = block("tube_light", TubeLightBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.6F).sound(SoundType.GLASS).noOcclusion().lightLevel(state -> state.getValue(TubeLightBlock.LIT) ? 15 : 0)
                    .isRedstoneConductor((state, level, pos) -> false));

    public static final Map<DoorKind, DeferredBlock<BigDoorBlock>> DOORS = new EnumMap<>(DoorKind.class);

    static {
        for (DoorKind kind : DoorKind.values()) {
            DOORS.put(kind, block(kind.id, p -> new BigDoorBlock(kind, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(55.0F, 1200.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.IRON).noOcclusion().dynamicShape().pushReaction(PushReaction.BLOCK).isValidSpawn(Blocks::never)
                    .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)));
        }
    }

    public static final DeferredBlock<ShelfBlock> SHELF = block("storage_shelf", ShelfBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.IRON).noOcclusion().isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));

    public static final String[] FINISHES = {"steel", "rusty", "yellow"}, PIPES = {"rusty", "steel"};
    public static final String[] CABLES = {"black", "red", "blue", "green", "yellow", "white"};
    public static final String[] SIGNS = {"exit_left", "exit_right", "exit_down", "high_voltage", "radiation", "biohazard", "toxic", "flammable", "caution", "no_entry", "deep_water", "hazard_stripes"};
    private static final List<DeferredBlock<?>> VALVES = new ArrayList<>(), FANS = new ArrayList<>(), EXITS = new ArrayList<>();

    static {
        for (String finish : FINISHES) {
            extending(finish + "_catwalk", CatwalkBlock::new, frame());
            extending(finish + "_catwalk_stairs", CatwalkStairsBlock::new, frame());
        }
        extending("steel_scaffold", ScaffoldBlock::new, frame().dynamicShape());
        extending("truss_ladder", TrussLadderBlock::new, frame());
        for (String pipe : PIPES) {
            block(pipe + "_pipe", PipeBlock::new, frame().sound(SoundType.COPPER));
            VALVES.add(block(pipe + "_pipe_valve", PipeValveBlock::new, frame().sound(SoundType.COPPER)));
            block(pipe + "_pipe_tap", PipeTapBlock::new, frame().sound(SoundType.COPPER));
        }
        for (int i = 1; i <= 3; i++) {
            int size = i;
            FANS.add(block("fan_" + i + "x" + i, p -> new FanBlock(size, p), frame().sound(SoundType.IRON)));
        }
        for (String cable : CABLES) block(cable + "_cable", CableBlock::new, BlockBehaviour.Properties.of().instabreak().sound(SoundType.WOOL).noCollision().noOcclusion().dynamicShape().pushReaction(PushReaction.DESTROY));
        block("steel_button", p -> new PanelButtonBlock(PanelButtonBlock.Kind.PULSE, p), button());
        block("emergency_button", p -> new PanelButtonBlock(PanelButtonBlock.Kind.LATCH, p), button());
        block("control_panel", p -> new PanelButtonBlock(PanelButtonBlock.Kind.PAIR, p), button());
        for (String sign : SIGNS) {
            boolean exit = sign.startsWith("exit");
            int width = exit || sign.equals("hazard_stripes") ? 16 : 14, height = exit ? 10 : sign.equals("hazard_stripes") ? 6 : 14;
            BlockBehaviour.Properties plate = BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.5F).sound(SoundType.IRON).noOcclusion();
            if (exit) EXITS.add(block("sign_" + sign, ExitSignBlock::new, plate.lightLevel(state -> state.getValue(ExitSignBlock.LIT) ? 8 : 0)));
            else block("sign_" + sign, p -> new SignPlateBlock(width, height, 1, p), plate);
        }
    }

    public static final DeferredItem<CrowbarItem> CROWBAR = shown(ITEMS.registerItem("crowbar", CrowbarItem::new, p -> p.sword(net.minecraft.world.item.ToolMaterial.IRON, 3.0F, -2.6F).durability(160)));

    public static final Map<CrateKind, DeferredItem<CrateItem>> CRATES = new EnumMap<>(CrateKind.class);
    public static final Map<DyeColor, DeferredItem<GlowCubeItem>> GLOW_CUBES = new EnumMap<>(DyeColor.class);

    static {
        for (CrateKind kind : CrateKind.values()) CRATES.put(kind, shown(ITEMS.registerItem(kind.id, p -> new CrateItem(kind, p), p -> p.stacksTo(16))));
        for (DyeColor color : DyeColor.values()) GLOW_CUBES.put(color, shown(ITEMS.registerItem(color.getName() + "_glow_cube", p -> new GlowCubeItem(color, p), p -> p.stacksTo(64))));
    }

    public static final DeferredItem<LaserPointerItem> LASER_POINTER = shown(ITEMS.registerItem("laser_pointer", LaserPointerItem::new, p -> p.stacksTo(1)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> LASER_ON =
            COMPONENTS.registerComponentType("laser_on", builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LASER_COLOR =
            COMPONENTS.registerComponentType("laser_color", builder -> builder.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<CrateMenu>> CRATE_MENU = MENUS.register("crate",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((id, inventory, data) -> new CrateMenu(id, inventory, data.readVarInt())));

    public static final DeferredHolder<EntityType<?>, EntityType<CrateEntity>> CRATE = entity("crate", CrateEntity::new, 0.7F, 0.6F);
    public static final DeferredHolder<EntityType<?>, EntityType<GlowCubeEntity>> GLOW_CUBE = entity("glow_cube", GlowCubeEntity::new, 0.375F, 0.375F);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BigDoorBlockEntity>> BIG_DOOR_ENTITY = BLOCK_ENTITIES.register("big_door",
            () -> new BlockEntityType<>(BigDoorBlockEntity::new, DOORS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TubeLightBlockEntity>> TUBE_LIGHT_ENTITY = BLOCK_ENTITIES.register("tube_light",
            () -> new BlockEntityType<>(TubeLightBlockEntity::new, TUBE_LIGHT.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PipeValveBlockEntity>> PIPE_VALVE_ENTITY = BLOCK_ENTITIES.register("pipe_valve",
            () -> new BlockEntityType<>(PipeValveBlockEntity::new, VALVES.stream().map(DeferredBlock::get).toArray(Block[]::new)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FanBlockEntity>> FAN_ENTITY = BLOCK_ENTITIES.register("fan",
            () -> new BlockEntityType<>(FanBlockEntity::new, FANS.stream().map(DeferredBlock::get).toArray(Block[]::new)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExitSignBlockEntity>> EXIT_SIGN_ENTITY = BLOCK_ENTITIES.register("exit_sign",
            () -> new BlockEntityType<>(ExitSignBlockEntity::new, EXITS.stream().map(DeferredBlock::get).toArray(Block[]::new)));

    /** Things of steel that one can see through. */
    private static BlockBehaviour.Properties frame() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.CHAIN).noOcclusion().isValidSpawn(Blocks::never)
                .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties button() {
        return BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.IRON).noCollision().pushReaction(PushReaction.DESTROY);
    }

    private static <T extends Block> void extending(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, factory, () -> properties);
        shown(ITEMS.registerItem(name, p -> new ExtendingItem(block.get(), p), p -> p.useBlockDescriptionPrefix()));
    }

    private static BlockBehaviour.Properties concrete(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE);
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, factory, () -> properties);
        shown(ITEMS.registerSimpleBlockItem(name, block));
        return block;
    }

    private static <T extends net.minecraft.world.item.Item> DeferredItem<T> shown(DeferredItem<T> item) {
        SHOWN.add(item);
        return item;
    }

    private static <T extends net.minecraft.world.entity.Entity> DeferredHolder<EntityType<?>, EntityType<T>> entity(String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).eyeHeight(0.0F).fireImmune().clientTrackingRange(6)
                .updateInterval(1).setShouldReceiveVelocityUpdates(false).build(ResourceKey.create(Registries.ENTITY_TYPE, Alterna.id(name))));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        BLOCK_ENTITIES.register(bus);
        COMPONENTS.register(bus);
        MENUS.register(bus);
        SiteSounds.SOUNDS.register(bus);
        bus.addListener(Site::registerPayloads);
    }

    /** Everything here, in order, for the creative tab of its own ({@link com.huwng.alterna.item.ModTabs}). */
    public static List<DeferredItem<?>> shown() {
        return SHOWN;
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(CrateActionPayload.TYPE, CrateActionPayload.CODEC, (payload, context) -> context.enqueueWork(() -> payload.apply(context.player())))
                .playToServer(CrateTurnPayload.TYPE, CrateTurnPayload.CODEC, (payload, context) -> context.enqueueWork(() -> payload.apply(context.player())));
    }

    private Site() {
    }
}
