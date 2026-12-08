package io.github.n252g2.beyonder.server;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Under the crimson full moon the monsters are worse: any hostile creature that appears on a crimson
 * night is tougher, hits harder and moves a little quicker, and stays that way. (Wild finds being
 * likelier and crimson spores are in {@link BeyonderLoot}; the look is on the client.)
 */
public final class CrimsonNights {
    static final ResourceLocation HEALTH = Beyonder.id("crimson_night_health");
    static final ResourceLocation DAMAGE = Beyonder.id("crimson_night_damage");
    static final ResourceLocation SPEED = Beyonder.id("crimson_night_speed");
    /** How much tougher, harder-hitting and quicker (as a share of the creature's own). */
    static final double MORE_HEALTH = 0.5;
    static final double MORE_DAMAGE = 0.3;
    static final double MORE_SPEED = 0.1;

    private CrimsonNights() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CrimsonNights::onJoin);
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)
                || !(mob instanceof Enemy) || !BeyonderLoot.isCrimsonNight(level)) {
            return;
        }
        empower(mob);
    }

    /** Makes a creature crimson-touched (once). */
    public static void empower(Mob mob) {
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health == null || health.hasModifier(HEALTH)) {
            return;
        }
        health.addPermanentModifier(new AttributeModifier(HEALTH, MORE_HEALTH, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        add(mob.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE, MORE_DAMAGE);
        add(mob.getAttribute(Attributes.MOVEMENT_SPEED), SPEED, MORE_SPEED);
        mob.setHealth(mob.getMaxHealth());
    }

    /** Whether a creature is crimson-touched. */
    public static boolean empowered(Mob mob) {
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        return health != null && health.hasModifier(HEALTH);
    }

    private static void add(AttributeInstance attribute, ResourceLocation id, double amount) {
        if (attribute != null && !attribute.hasModifier(id)) {
            attribute.addPermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}
