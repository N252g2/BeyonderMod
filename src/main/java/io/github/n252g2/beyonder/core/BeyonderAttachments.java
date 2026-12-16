package io.github.n252g2.beyonder.core;

import com.mojang.serialization.Codec;
import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.stats.StatsData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class BeyonderAttachments {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Beyonder.MODID);

    /** The player's pathway, Sequence, Spirituality, digestion and loss of control. Survives death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BeyonderData>> BEYONDER =
            TYPES.register("beyonder", () -> AttachmentType.builder(BeyonderData::new)
                    .serialize(BeyonderData.CODEC)
                    .copyOnDeath()
                    .build());

    /** The player's character: name, background and appearance. Survives death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CharacterData>> CHARACTER =
            TYPES.register("character", () -> AttachmentType.builder(CharacterData::new)
                    .serialize(CharacterData.CODEC)
                    .copyOnDeath()
                    .build());

    /**
     * Clothing, weapon, ammo, accessory, artifact and belt slots. Copied over on death, but death
     * empties it first unless keepInventory is on (see EquipmentRules).
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<EquipmentData>> EQUIPMENT =
            TYPES.register("equipment", () -> AttachmentType.serializable(EquipmentData::new)
                    .copyOnDeath()
                    .build());

    /** Trained stats (Strength, Stamina, Fortitude, Agility) and stamina. Survives death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StatsData>> STATS =
            TYPES.register("stats", () -> AttachmentType.builder(StatsData::new)
                    .serialize(StatsData.CODEC)
                    .copyOnDeath()
                    .build());

    /** The ability bar: nine slots of attack, defence and healing powers. Survives death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AbilityBarData>> ABILITY_BAR =
            TYPES.register("ability_bar", () -> AttachmentType.builder(AbilityBarData::new)
                    .serialize(AbilityBarData.CODEC)
                    .copyOnDeath()
                    .build());

    /** Which tutorial hints a player has had (see combat.CombatHints). Survives death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> HINTS =
            TYPES.register("hints", () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT)
                    .copyOnDeath()
                    .build());

    /** The day this player's cards were last read by a Seer (one reading a day). Survives death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> TAROT_DAY =
            TYPES.register("tarot_day", () -> AttachmentType.builder(() -> -1L)
                    .serialize(Codec.LONG)
                    .copyOnDeath()
                    .build());

    private BeyonderAttachments() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }
}
