package ua.rasy;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.*;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;
import org.slf4j.Logger;
import ua.rasy.mavka.*;

/** Раси, що еволюціонують. Кожна раса живе у власному пакеті; список готових у Kins. */
@Mod(Rasy.ID)
public final class Rasy {
    public static final String ID = "rasy";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID);
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);

    public static final DeferredItem<Item> CHRONICLE = ITEMS.register("blood_chronicle",
            () -> new ChronicleItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> COFFIN = ITEMS.register("ancestor_coffin",
            () -> new CoffinItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<Item> FOREST_CHRONICLE = ITEMS.register("forest_chronicle",
            () -> new ChronicleItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** Насінина Мавки: у першому квесті звичайна, у п'ятому з неї росте Дерево світу. */
    public static final DeferredItem<Item> SEED = ITEMS.register("forest_seed",
            () -> new SeedItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    /** Книги рас, описаних списком ({@link ua.rasy.folk.Folk}): назва раси → книга. */
    public static final Map<String, DeferredItem<Item>> BOOKS = register("chronicle_", () -> new ChronicleItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)),
            "molfar", "vovkulaka", "chuhaister", "moroznyk", "chort", "avtomat", "hremlin", "domovyk", "koval", "parovyk", "korsar", "hryfon", "hromovyk", "levitan", "zorianyn", "selenit", "porozhniak", "magmar");
    /** Речі, які треба донести у квестах цих рас. */
    public static final Map<String, DeferredItem<Item>> RELICS = register("relic_", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()),
            "bell", "ice", "crown", "stone", "loot");
    /** Предмети, які живуть лише в межах квесту: їх не викинути, після спроби вони зникають. */
    public static final List<DeferredItem<Item>> QUEST_ITEMS = Stream.concat(Stream.of(COFFIN, SEED), RELICS.values().stream()).toList();

    private static Map<String, DeferredItem<Item>> register(String prefix, java.util.function.Supplier<Item> make, String... names) {
        Map<String, DeferredItem<Item>> m = new LinkedHashMap<>();
        for (String n : names) m.put(n, ITEMS.register(prefix + n, make));
        return m;
    }

    /** Паросток: вік 0..3, рукою не зламати. */
    public static final DeferredBlock<SproutBlock> SPROUT = BLOCKS.register("sprout", () -> new SproutBlock(quest().noCollission().sound(SoundType.GRASS).lightLevel(s -> 7)));
    /** Гілка священного дерева, що горить. Вогонь несправжній: ліс навколо від нього не займається. */
    public static final DeferredBlock<BurningBlock> BURNING = BLOCKS.register("burning_leaves", () -> new BurningBlock(quest().sound(SoundType.AZALEA_LEAVES).lightLevel(s -> new int[]{6, 13, 0}[s.getValue(BurningBlock.HEAT)])));

    /** Невидима основа речей, які малює клієнт: громовідводів, вівтарів. */
    public static final DeferredBlock<MarkBlock> MARK = BLOCKS.register("mark", () -> new MarkBlock(quest().lightLevel(s -> 7)));

    public static final DeferredItem<Item> HEART = ITEMS.register("heart_of_rebirth",
            () -> new HeartItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** Прогрес раси. Зберігається у файлі гравця й переживає смерть. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> PROGRESS =
            ATTACHMENTS.register("progress", () -> AttachmentType.builder(() -> new CompoundTag())
                    .serialize(CompoundTag.CODEC).copyOnDeath().build());

    /** Поступ рас, які гравець залишив: назва раси → копія її прогресу. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> PAST_LIVES =
            ATTACHMENTS.register("past_lives", () -> AttachmentType.builder(() -> new CompoundTag())
                    .serialize(CompoundTag.CODEC).copyOnDeath().build());

    private static final DeferredRegister<SoundEvent> SOUND = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    /** Звуки сповіщень у порядку RasyNet.TAKEN … TIER. */
    public static final List<DeferredHolder<SoundEvent, SoundEvent>> SOUNDS = Stream.of("taken", "step", "done", "fail", "tier")
            .map(n -> SOUND.register(n, SoundEvent::createVariableRangeEvent)).toList();

    private static final DeferredRegister<MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, ID);

    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    /** Розхитана броня: −2 броні за щабель; решту шкоди додає {@link ua.rasy.folk.Folks}. */
    public static final DeferredHolder<MobEffect, MobEffect> LOOSE = EFFECTS.register("loose_armor", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xc98a4a) {}
            .addAttributeModifier(Attributes.ARMOR, id("loose_armor"), -2, AttributeModifier.Operation.ADD_VALUE));

    static {
        GENERATORS.register("trials", () -> ua.rasy.folk.Trials.CODEC);
        LOOT.register("no_racial_spells", () -> NoRacialSpellsModifier.CODEC);
    }

    public static final ResourceKey<DamageType> SUNLIGHT = ResourceKey.create(Registries.DAMAGE_TYPE, id("sunlight")), WITHERING = ResourceKey.create(Registries.DAMAGE_TYPE, id("withering"));

    private static BlockBehaviour.Properties quest() { return BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK); }

    public Rasy(IEventBus bus, ModContainer container) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ATTACHMENTS.register(bus);
        LOOT.register(bus);
        SOUND.register(bus);
        GENERATORS.register(bus);
        EFFECTS.register(bus);
        Knack.register(bus);
        RacialSpells.registerCast();
        container.registerConfig(ModConfig.Type.COMMON, RasyConfig.SPEC);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) { e.accept(CHRONICLE); e.accept(FOREST_CHRONICLE); BOOKS.values().forEach(e::accept); e.accept(HEART); }
        });
        bus.addListener(EventPriority.LOWEST, (BuildCreativeModeTabContentsEvent e) -> {   // сферу NeoOrigins замінило Серце
            for (ItemStack i : List.copyOf(e.getParentEntries())) if (RaceChange.orb(i)) e.remove(i, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public static MutableComponent t(String key, Object... args) {
        return Component.translatable("rasy." + key, args);
    }

}
