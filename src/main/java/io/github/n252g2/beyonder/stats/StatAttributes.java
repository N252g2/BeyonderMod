package io.github.n252g2.beyonder.stats;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Beyonder's own attributes: the stamina pool's size. */
public final class StatAttributes {
    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, Beyonder.MODID);

    /** How much stamina a player has when rested. 20 to start; each point of the Stamina stat adds 0.5. */
    public static final DeferredHolder<Attribute, Attribute> MAX_STAMINA = ATTRIBUTES.register("max_stamina",
            () -> new RangedAttribute("attribute.beyonder.max_stamina", 20.0, 0.0, 1024.0).setSyncable(true));

    private StatAttributes() {}

    public static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener(StatAttributes::onAttributes);
    }

    private static void onAttributes(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, MAX_STAMINA);
    }
}
