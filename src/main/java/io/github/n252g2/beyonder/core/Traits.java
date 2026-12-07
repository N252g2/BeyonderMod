package io.github.n252g2.beyonder.core;

import io.github.n252g2.beyonder.Beyonder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * What a potion does to the body: attribute bonuses a pathway gives at a Sequence (a Warrior's
 * strength, a Sailor's swimming). Pathways list them in {@link PathwayPowers#traits}; once a second
 * the shared rules put exactly those in place and take away any that no longer apply, so they
 * follow advancing, resets, deaths and logins without any bookkeeping.
 */
public final class Traits {
    /** One bonus: added to the attribute's value, or as a fraction of its base. */
    public record Trait(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    /** The modifier id every pathway bonus uses (one per attribute). */
    static final ResourceLocation ID = Beyonder.id("pathway");

    /** Every attribute any pathway has touched, so a bonus that no longer applies is found and removed. */
    private static final Set<Holder<Attribute>> TOUCHED = ConcurrentHashMap.newKeySet();

    private Traits() {}

    /** A flat bonus (hearts of health, points of damage, blocks of safe fall). */
    public static Trait add(Holder<Attribute> attribute, double amount) {
        return new Trait(attribute, amount, AttributeModifier.Operation.ADD_VALUE);
    }

    /** A bonus as a fraction of the base value (0.05 = 5% faster). */
    public static Trait percent(Holder<Attribute> attribute, double fraction) {
        return new Trait(attribute, fraction, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** Puts exactly these traits on the player and removes any other pathway bonus. */
    public static void apply(ServerPlayer player, List<Trait> wanted) {
        Map<Holder<Attribute>, Trait> byAttribute = new LinkedHashMap<>();
        for (Trait t : wanted) {
            TOUCHED.add(t.attribute());
            Trait before = byAttribute.get(t.attribute());
            byAttribute.put(t.attribute(), before == null ? t
                    : new Trait(t.attribute(), before.amount() + t.amount(), t.operation()));
        }
        for (Holder<Attribute> attribute : TOUCHED) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            Trait t = byAttribute.get(attribute);
            AttributeModifier current = instance.getModifier(ID);
            if (t == null || t.amount() == 0.0) {
                if (current != null) {
                    instance.removeModifier(ID);
                }
            } else if (current == null || current.amount() != t.amount() || current.operation() != t.operation()) {
                instance.removeModifier(ID);
                instance.addTransientModifier(new AttributeModifier(ID, t.amount(), t.operation()));
            }
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
