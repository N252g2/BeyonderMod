package io.github.n252g2.beyonder.npc;

import io.github.n252g2.beyonder.core.Appearance;
import io.github.n252g2.beyonder.core.Appearance.Slot;
import io.github.n252g2.beyonder.server.city.CityBuilder;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A passer-by in Tingen: someone going about their day to make the streets feel lived in. Each has a
 * look and a bearing of their own (drawn and animated just like a player's character, faces and all),
 * strolls the streets, now and then stops to chat with another passer-by, carries a lantern after
 * dark and hurries off from monsters. Nobody can hurt them, and they are never saved: {@link
 * TownsfolkSpawner} brings them in around players in the city, and they slip away once nobody's near.
 */
public class Townsfolk extends PathfinderMob implements Lookalike {
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(Townsfolk.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> SPEAKING = SynchedEntityData.defineId(Townsfolk.class, EntityDataSerializers.BOOLEAN);

    /** Lines said to a player who stops someone (day and night). */
    static final int DAY_LINES = 16, NIGHT_LINES = 8;

    private String lookKey = "";
    private int[] look = Appearance.defaults();
    private Townsfolk partner;
    private int chatLeft, chatCooldown, turnLeft, sayLeft;

    public Townsfolk(EntityType<? extends Townsfolk> type, Level level) {
        super(type, level);
        setCanPickUpLoot(false);
        chatCooldown = 200 + level.random.nextInt(400);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LOOK, "");
        builder.define(SPEAKING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, LivingEntity.class, 12.0F, 1.3, 1.7, e -> e instanceof Enemy));
        goalSelector.addGoal(3, new ChatGoal(this));
        goalSelector.addGoal(4, new StrollGoal(this));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F, 0.04F));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Townsfolk.class, 5.0F, 0.02F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ looks

    /** What they look like (an {@link Appearance} array; its bearing is how they walk). */
    @Override
    public int[] look() {
        String key = entityData.get(LOOK);
        if (!key.equals(lookKey)) {
            lookKey = key;
            look = parse(key);
        }
        return look;
    }

    public void setLook(int[] appearance) {
        int[] a = Appearance.sanitize(appearance);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            b.append(i == 0 ? "" : ",").append(a[i]);
        }
        entityData.set(LOOK, b.toString());
    }

    public int bearing() {
        return Appearance.bearing(look());
    }

    /** Whether they're talking right now (to a player who stopped them, or their turn in a chat). */
    public boolean speaking() {
        return entityData.get(SPEAKING);
    }

    private static int[] parse(String key) {
        if (key.isEmpty()) {
            return Appearance.defaults();
        }
        String[] parts = key.split(",");
        int[] a = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                a[i] = Integer.parseInt(parts[i].trim());
            } catch (NumberFormatException e) {
                a[i] = 0;
            }
        }
        return Appearance.sanitize(a);
    }

    /**
     * Someone you might pass in the street: the bearing first, then a look that suits it (no beards
     * with a lady's carriage, dockhands mostly broad, a few grey heads, rarely an uncanny eye colour).
     */
    public static int[] randomLook(RandomSource r) {
        int[] a = Appearance.random(r);
        int roll = r.nextInt(100);
        int bearing = roll < 34 ? 0 : roll < 50 ? 1 : roll < 72 ? 2 : roll < 88 ? 3 : 4;
        boolean lady = bearing == 2 || (bearing == 0 || bearing == 4) && r.nextBoolean();
        set(a, Slot.BEARING, bearing);
        if (lady) {
            set(a, Slot.FACIAL_HAIR, 0);
            set(a, Slot.HAIR, pick(r, 5, 6, 7, 6, 7, 4));
            set(a, Slot.BUILD, r.nextInt(5) == 0 ? 0 : 1);
            set(a, Slot.EYE_SHAPE, pick(r, 0, 1, 2, 2, 3));
        } else {
            set(a, Slot.HAIR, pick(r, 0, 1, 2, 3, 4, 8, 0, 1));
            set(a, Slot.FACIAL_HAIR, r.nextInt(5) < 2 ? 0 : r.nextInt(5));
            set(a, Slot.BUILD, bearing == 3 ? (r.nextInt(5) == 0 ? 1 : 0) : r.nextInt(3) == 0 ? 1 : 0);
            set(a, Slot.EYE_SHAPE, pick(r, 0, 0, 1, 3, 4));
        }
        if (bearing == 3) {
            set(a, Slot.CLOTHES, pick(r, 0, 2, 2, 1));
        }
        if (r.nextInt(7) == 0) {
            set(a, Slot.HAIR_COLOR, 8 + r.nextInt(2)); // grey or white with age
        } else if (Appearance.get(a, Slot.HAIR_COLOR) >= 7) {
            set(a, Slot.HAIR_COLOR, r.nextInt(7));
        }
        if (r.nextInt(12) != 0) {
            set(a, Slot.EYES, r.nextInt(6)); // amber and violet are rare
        }
        if (Appearance.get(a, Slot.BROWS) == 3 && r.nextInt(4) != 0) {
            set(a, Slot.BROWS, r.nextInt(3));
        }
        return Appearance.sanitize(a);
    }

    private static void set(int[] a, Slot slot, int value) {
        a[slot.ordinal()] = value;
    }

    private static int pick(RandomSource r, int... options) {
        return options[r.nextInt(options.length)];
    }

    /** A new look, and a lantern in hand on the way home after dark. */
    public void dress(RandomSource r, boolean night) {
        setLook(randomLook(r));
        setItemSlot(EquipmentSlot.MAINHAND, night && r.nextInt(5) < 3 ? new ItemStack(Items.LANTERN) : ItemStack.EMPTY);
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            SpawnGroupData data) {
        if (entityData.get(LOOK).isEmpty()) {
            dress(level.getRandom(), TownsfolkSpawner.isNight(level.getLevel()));
        }
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    // ------------------------------------------------------------------ nobody hurts them, and they never stay

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount); // /kill and the void still work
        }
        if (!level().isClientSide && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            setLastHurtByMob(attacker); // no harm done, but they run
            breakOffChat();
        }
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false; // passers-by: brought in around players, never kept
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return true;
    }

    @Override
    public void checkDespawn() {
        Player nearest = level().getNearestPlayer(this, -1.0);
        double d = nearest == null ? Double.MAX_VALUE : nearest.distanceToSqr(this);
        int far = TownsfolkSpawner.FAR;
        if (d > far * far || TownsfolkSpawner.crimson(level()) && d > 20 * 20) {
            discard(); // home for the night, or simply out of sight and gone
        }
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    // ------------------------------------------------------------------ a word with a player

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            boolean night = TownsfolkSpawner.isNight(level());
            String key = night ? "townsfolk.beyonder.night." + random.nextInt(NIGHT_LINES)
                    : "townsfolk.beyonder.day." + random.nextInt(DAY_LINES);
            player.displayClientMessage(Component.translatable("townsfolk.beyonder.says", Component.translatable(key)), true);
            getNavigation().stop();
            getLookControl().setLookAt(player, 30.0F, 30.0F);
            setYRot(yHeadRot);
            sayLeft = 40;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        if (sayLeft > 0) {
            sayLeft--;
        }
        if (chatCooldown > 0) {
            chatCooldown--;
        }
        boolean turn = partner != null && chatLeft > 0 && turnLeft > 0 && isTalkingFirst();
        entityData.set(SPEAKING, sayLeft > 0 || turn);
    }

    // ------------------------------------------------------------------ chatting with each other

    private boolean isTalkingFirst() {
        return (turnLeft / 50) % 2 == (getId() < partner.getId() ? 0 : 1);
    }

    private boolean free() {
        return partner == null && chatCooldown <= 0 && sayLeft <= 0 && getLastHurtByMob() == null;
    }

    private void breakOffChat() {
        if (partner != null) {
            Townsfolk p = partner;
            partner = null;
            chatLeft = 0;
            chatCooldown = 400;
            if (p.partner == this) {
                p.breakOffChat();
            }
        }
    }

    /** Two passers-by meet, face each other and talk a while, taking turns; then go their ways. */
    static final class ChatGoal extends Goal {
        private final Townsfolk self;

        ChatGoal(Townsfolk self) {
            this.self = self;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (self.partner != null) {
                return self.chatLeft > 0 && self.partner.isAlive();
            }
            if (!self.free() || self.random.nextInt(120) != 0) {
                return false;
            }
            List<Townsfolk> near = self.level().getEntitiesOfClass(Townsfolk.class, self.getBoundingBox().inflate(7.0),
                    o -> o != self && o.free());
            if (near.isEmpty()) {
                return false;
            }
            Townsfolk other = near.get(self.random.nextInt(near.size()));
            int length = 200 + self.random.nextInt(260);
            self.partner = other;
            other.partner = self;
            self.chatLeft = other.chatLeft = length;
            self.turnLeft = other.turnLeft = length;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return self.partner != null && self.partner.isAlive() && self.chatLeft > 0 && self.getLastHurtByMob() == null;
        }

        @Override
        public void tick() {
            Townsfolk other = self.partner;
            if (other == null) {
                return;
            }
            self.chatLeft--;
            self.turnLeft--;
            self.getLookControl().setLookAt(other, 30.0F, 30.0F);
            double d = self.distanceToSqr(other);
            if (d > 2.6 * 2.6) {
                self.getNavigation().moveTo(other, 0.8);
            } else {
                self.getNavigation().stop();
                self.setYRot(self.yHeadRot);
            }
            if (d > 12 * 12) {
                self.breakOffChat();
            }
        }

        @Override
        public void stop() {
            if (self.partner != null) {
                self.breakOffChat();
            }
            self.chatCooldown = 500 + self.random.nextInt(700);
        }
    }

    /**
     * Walking somewhere: mostly on along the way they were already going (as people walk a street),
     * now and then a new direction. In the city they keep to open streets and squares, not houses.
     */
    static final class StrollGoal extends Goal {
        private final Townsfolk self;
        private Vec3 heading;
        private int pause;

        StrollGoal(Townsfolk self) {
            this.self = self;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (self.partner != null || self.sayLeft > 0) {
                return false;
            }
            if (pause > 0) {
                pause--;
                return false;
            }
            Vec3 target = next();
            if (target == null) {
                heading = null;
                pause = 20;
                return false;
            }
            return self.getNavigation().moveTo(target.x, target.y, target.z, 0.85);
        }

        @Override
        public boolean canContinueToUse() {
            return !self.getNavigation().isDone() && self.partner == null && self.sayLeft <= 0;
        }

        @Override
        public void stop() {
            pause = self.random.nextInt(6) == 0 ? 40 + self.random.nextInt(80) : self.random.nextInt(10); // a pause to look about, sometimes
        }

        private Vec3 next() {
            if (heading == null || self.random.nextInt(6) == 0) {
                double a = self.random.nextDouble() * Math.PI * 2;
                heading = new Vec3(Math.cos(a), 0, Math.sin(a));
            }
            boolean city = CityBuilder.inCity(self.level(), self.getX(), self.getY(), self.getZ());
            for (int tries = 0; tries < 8; tries++) {
                Vec3 aim = self.position().add(heading.scale(14.0));
                Vec3 p = LandRandomPos.getPosTowards(self, 14, 3, aim);
                if (p == null) {
                    double a = self.random.nextDouble() * Math.PI * 2;
                    heading = new Vec3(Math.cos(a), 0, Math.sin(a));
                    continue;
                }
                BlockPos at = BlockPos.containing(p);
                if (!city || (self.level().canSeeSky(at.above()) && CityBuilder.inCity(self.level(), p.x, p.y, p.z))) {
                    return p;
                }
            }
            return null;
        }
    }

    /** For tests and tours: a passer-by with a given look, at a spot. */
    public static Townsfolk spawn(ServerLevel level, Vec3 at, int[] look, float yaw) {
        Townsfolk t = TownsfolkSpawner.TYPE.get().create(level);
        if (t == null) {
            return null;
        }
        t.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        t.setYHeadRot(yaw);
        t.setYBodyRot(yaw);
        t.setLook(look);
        t.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.COMMAND, null);
        level.addFreshEntity(t);
        return t;
    }
}
