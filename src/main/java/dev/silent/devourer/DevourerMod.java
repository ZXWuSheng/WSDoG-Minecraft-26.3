package dev.silent.devourer;

import dev.silent.devourer.entity.DevourerEntity;
import dev.silent.devourer.entity.DevourerSegment;
import dev.silent.devourer.entity.CosmicHazard;
import dev.silent.devourer.entity.LaserVolleyEntity;
import net.minecraft.world.effect.MobEffect;
import dev.silent.devourer.item.CosmicWormItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(DevourerMod.ID)
public final class DevourerMod {
    public static final String ID = "wsdog";
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<dev.silent.devourer.block.DevourerTrophyBlock> TROPHY_BLOCK = BLOCKS.registerBlock("devourer_trophy",dev.silent.devourer.block.DevourerTrophyBlock::new,p->p.strength(1F).noOcclusion());
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<dev.silent.devourer.menu.DifficultyMenu>> DIFFICULTY_MENU = MENUS.register("difficulty",
            () -> new net.minecraft.world.inventory.MenuType<>(dev.silent.devourer.menu.DifficultyMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    public static final DeferredRegister<TicketType> TICKETS = DeferredRegister.create(Registries.TICKET_TYPE, ID);
    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES,ID);
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<dev.silent.devourer.combat.LargeHitboxes>> LARGE_HITBOXES = ATTACHMENTS.register("large_hitboxes",
            ()->net.neoforged.neoforge.attachment.AttachmentType.builder(dev.silent.devourer.combat.LargeHitboxes::new).build());
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<java.util.Map<String,Integer>>> PENDING_DRAGON_REWARDS = ATTACHMENTS.register("pending_dragon_rewards",
            ()->net.neoforged.neoforge.attachment.AttachmentType.<java.util.Map<String,Integer>>builder(()->new java.util.HashMap<>())
                    .serialize(com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING,com.mojang.serialization.Codec.intRange(1,Integer.MAX_VALUE)).fieldOf("rewards")).build());
    // Expiring, non-persistent tickets never keep a battle alive after restart.
    public static final DeferredHolder<TicketType, TicketType> BATTLE_TICKET = TICKETS.register("battle",
            () -> new TicketType(40, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    public static final DeferredHolder<MobEffect, GodslayerBurn> GODSLAYER_BURN = EFFECTS.register("godslayer_burn", GodslayerBurn::new);

    public static final DeferredItem<CosmicWormItem> COSMIC_WORM = ITEMS.registerItem("cosmic_worm", CosmicWormItem::new,
            p -> p.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    public static final DeferredItem<dev.silent.devourer.item.TrophyItem> TROPHY = ITEMS.registerItem("devourer_trophy",p->new dev.silent.devourer.item.TrophyItem(TROPHY_BLOCK.get(),p),p->p.stacksTo(1).rarity(Rarity.EPIC).component(net.minecraft.core.component.DataComponents.EQUIPPABLE,net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.HEAD).setDamageOnHurt(false).build()));
    // Render-only model carriers. Not added to the creative tab or survival loot.
    public static final DeferredItem<Item> HEAD_MODEL = ITEMS.registerSimpleItem("head_model");
    public static final DeferredItem<Item> JAW_LEFT = ITEMS.registerSimpleItem("jaw_left_model");
    public static final DeferredItem<Item> JAW_RIGHT = ITEMS.registerSimpleItem("jaw_right_model");
    public static final DeferredItem<Item> BODY_MODEL = ITEMS.registerSimpleItem("body_model");
    public static final DeferredItem<Item> TAIL_MODEL = ITEMS.registerSimpleItem("tail_model");

    public static final DeferredHolder<EntityType<?>, EntityType<DevourerEntity>> BOSS = ENTITIES.registerEntityType(
            "devourer", DevourerEntity::new, MobCategory.MONSTER,
            b -> b.sized(BossDimensions.HEAD_WIDTH, 6F).fireImmune().clientTrackingRange(20).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<DevourerSegment>> SEGMENT = ENTITIES.registerEntityType(
            "devourer_segment", DevourerSegment::new, MobCategory.MISC,
            b -> b.sized(BossDimensions.BODY_WIDTH, 6F).fireImmune().clientTrackingRange(20).updateInterval(1).noSummon());
    public static final DeferredHolder<EntityType<?>, EntityType<CosmicHazard>> HAZARD = ENTITIES.registerEntityType(
            "cosmic_hazard", CosmicHazard::new, MobCategory.MISC,
            b -> b.sized(.7F, .7F).fireImmune().clientTrackingRange(16).updateInterval(1).noSummon());
    public static final DeferredHolder<EntityType<?>, EntityType<LaserVolleyEntity>> VOLLEY = ENTITIES.registerEntityType(
            "laser_volley", LaserVolleyEntity::new, MobCategory.MISC,
            b -> b.sized(1, 1).fireImmune().clientTrackingRange(32).updateInterval(1).noSummon());
    public static final DeferredHolder<EntityType<?>,EntityType<dev.silent.devourer.entity.SummoningRitual>> RITUAL=ENTITIES.registerEntityType(
            "summoning_ritual",dev.silent.devourer.entity.SummoningRitual::new,MobCategory.MISC,
            b->b.sized(1,1).fireImmune().clientTrackingRange(32).updateInterval(1).noSummon());

    public DevourerMod(IEventBus bus, ModContainer container) {
        migrateLegacyConfigs();
        ITEMS.register(bus);
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        TICKETS.register(bus);
        ATTACHMENTS.register(bus);
        BossSounds.SOUNDS.register(bus);
        TABS.register(bus);
        MENUS.register(bus);
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(ModNames.tab).withTabFactory(ModCreativeTab::new)
                .icon(() -> COSMIC_WORM.toStack())
                .displayItems((parameters, output) -> {
                    output.accept(COSMIC_WORM);
                    output.accept(TROPHY);
                }).build());
        bus.addListener(this::attributes);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            var health=(dev.silent.devourer.mixin.HealthAttributeAccess)net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH.value();
            // Do not lower a larger limit installed by TEA or another attribute mod.
            if(health.wsdog$maximum()<1_000_000)health.wsdog$maximum(1_000_000);
        }));
        container.registerConfig(ModConfig.Type.SYNCED, BossConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        // Keep existing saves/items resolvable after the explicitly requested namespace change.
        for (DeferredRegister<?> registry : java.util.List.of(ITEMS,BLOCKS,ENTITIES,EFFECTS,TABS,BossSounds.SOUNDS))
            for (var entry : registry.getEntries())
                registry.addAlias(Identifier.fromNamespaceAndPath("devourer_of_gods",entry.getId().getPath()),entry.getId());
        NeoForge.EVENT_BUS.addListener(BossEvents::onEntityLeave);
        NeoForge.EVENT_BUS.addListener(BossEvents::maintainBattles);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, BossEvents::incomingDamage);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, BossEvents::armorWear);
        NeoForge.EVENT_BUS.addListener(DragonRewards::onDamage);
        NeoForge.EVENT_BUS.addListener(DragonRewards::onLogin);
        NeoForge.EVENT_BUS.addListener(DragonRewards::onRespawn);
        NeoForge.EVENT_BUS.addListener(BossCommands::register);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(BOSS.get(), DevourerEntity.attributes().build());
    }
    private static void migrateLegacyConfigs() {
        var directory=net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
        for(String side:java.util.List.of("client","synced")) {
            var old=directory.resolve("devourer_of_gods-"+side+".toml");
            var current=directory.resolve(ID+"-"+side+".toml");
            if(java.nio.file.Files.isRegularFile(old)&&!java.nio.file.Files.exists(current))
                try{java.nio.file.Files.copy(old,current);}catch(java.io.IOException e){org.slf4j.LoggerFactory.getLogger(DevourerMod.class).warn("Could not copy legacy {} config",side,e);}
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
