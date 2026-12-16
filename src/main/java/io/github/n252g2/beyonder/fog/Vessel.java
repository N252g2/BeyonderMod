package io.github.n252g2.beyonder.fog;

import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.CharacterData;
import io.github.n252g2.beyonder.core.Characters;
import io.github.n252g2.beyonder.npc.Lookalike;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A body left behind while its mind is above the gray fog: the character standing where they were,
 * eyes closed, breathing slowly, head a little bowed. It can't be hurt or moved, but a blow to it tears
 * the mind back down and the blow lands on them. It goes once its owner is back in it.
 */
public class Vessel extends Mob implements Lookalike {
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(Vessel.class, EntityDataSerializers.STRING);

    private UUID owner;
    private String lookKey = "";
    private int[] look = Appearance.defaults();

    public Vessel(EntityType<? extends Vessel> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, "");
    }

    @Override
    public int[] look() {
        String key = entityData.get(LOOK);
        if (!key.equals(lookKey)) {
            lookKey = key;
            look = Lookalike.parse(key);
        }
        return look;
    }

    public UUID owner() {
        return owner;
    }

    /** Leaves this player's body standing where they are. */
    static Vessel leaveBehind(ServerLevel level, ServerPlayer player) {
        Vessel v = GrayFog.VESSEL.get().create(level);
        if (v == null) {
            return null;
        }
        CharacterData c = Characters.get(player);
        v.owner = player.getUUID();
        v.entityData.set(LOOK, Lookalike.key(c.created() ? c.appearance() : Appearance.defaults()));
        v.setCustomName(Characters.displayName(player, player.getName()));
        v.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 18.0F);
        v.setYHeadRot(player.getYRot());
        v.setYBodyRot(player.getYRot());
        level.addFreshEntity(v);
        return v;
    }

    /** For tours: a body with a given look and name and nobody behind it. */
    public static Vessel standIn(ServerLevel level, double x, double y, double z, float yaw, int[] look, Component name) {
        Vessel v = GrayFog.VESSEL.get().create(level);
        if (v == null) {
            return null;
        }
        v.entityData.set(LOOK, Lookalike.key(look));
        v.setCustomName(name);
        v.moveTo(x, y, z, yaw, 18.0F);
        v.setYHeadRot(yaw);
        v.setYBodyRot(yaw);
        level.addFreshEntity(v);
        return v;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) {
            return false;
        }
        GrayFog.bodyStruck(this, source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            discard();
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        setXRot(18.0F); // head a little bowed
        setYHeadRot(yBodyRot);
        if (!level().isClientSide && tickCount % 20 == 0 && owner != null && level().getServer() != null) {
            ServerPlayer p = level().getServer().getPlayerList().getPlayer(owner);
            if (p != null && !p.getData(GrayFog.TRIP).away()) {
                discard(); // its mind came home
            }
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void registerGoals() {
        // it doesn't move: no goals at all
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putString("Look", entityData.get(LOOK));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        entityData.set(LOOK, tag.getString("Look"));
    }
}
