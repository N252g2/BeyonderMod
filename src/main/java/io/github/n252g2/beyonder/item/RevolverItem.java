package io.github.n252g2.beyonder.item;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Equipment;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A six-shot revolver that handles like a modern gun mod: left click fires, hold right click to aim
 * down the sights (tighter shots, slower walk), and the reload key (R) loads the cylinder from your
 * inventory: rounds in your off hand first, then ordinary, then silver. Silver sears the undead.
 *
 * <p>The client sends fire and reload requests ({@code GunActionPayload}); everything is decided here.</p>
 */
public class RevolverItem extends Item {
    /** How a gun handles. Every gun shares the revolver's controls and animations. */
    public record Stats(float damage, int fireTicks, int reloadTicks, int capacity, float hipSpread, float adsSpread, float kick,
            double range) {
        /** A handgun's stats: it reaches {@link #RANGE} blocks. */
        public Stats(float damage, int fireTicks, int reloadTicks, int capacity, float hipSpread, float adsSpread, float kick) {
            this(damage, fireTicks, reloadTicks, capacity, hipSpread, adsSpread, kick, RANGE);
        }
    }

    public static final Stats REVOLVER = new Stats(9.0F, 9, 40, 6, 3.0F, 0.35F, 2.6F);
    public static final int CAPACITY = 6;
    public static final int RELOAD_TICKS = 40;
    static final double RANGE = 64.0;
    private static final String KEY = "Cylinder";

    private final Stats stats;

    public RevolverItem(Properties properties) {
        this(properties, REVOLVER);
    }

    public RevolverItem(Properties properties, Stats stats) {
        super(properties);
        this.stats = stats;
    }

    public Stats stats() {
        return stats;
    }

    public static Stats stats(ItemStack stack) {
        return stack.getItem() instanceof RevolverItem gun ? gun.stats : REVOLVER;
    }

    /** Hook: a gun that always finds the target's weak point (Death Knell). */
    protected boolean findsWeakness() {
        return false;
    }

    /** Hook: runs after every shot (a Sealed Artifact's price). */
    protected void afterShot(ServerPlayer player, ItemStack stack) {}

    /** Hook: extra sound layered on the shot. */
    protected void shotSound(ServerLevel level, ServerPlayer player) {}

    /** Hook: what a round loads as in this gun: 'L' ordinary, 'S' silver, or 0 if it doesn't take that stack. */
    protected char load(ItemStack round) {
        return round.is(BeyonderItems.SILVER_ROUND.get()) ? 'S' : round.is(BeyonderItems.REVOLVER_ROUND.get()) ? 'L' : 0;
    }

    /** Hook: how hard a hit shoves its target back. */
    protected double knockback() {
        return 0.25;
    }

    /** Hook: the tooltip line saying how many rounds are in it ("_silver" added when some are silver). */
    protected String loadedKey() {
        return "tooltip.beyonder.revolver.cylinder";
    }

    /** Hook: the tooltip line saying what it's loaded with. */
    protected String roundsKey() {
        return "tooltip.beyonder.revolver.rounds";
    }

    // ------------------------------------------------------------------ aiming (hold use)

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    public static boolean isAiming(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof RevolverItem;
    }

    // ------------------------------------------------------------------ firing

    public static void fire(ServerPlayer player, ItemStack stack) {
        RevolverItem item = (RevolverItem) stack.getItem();
        if (player.getCooldowns().isOnCooldown(item)) {
            return;
        }
        String cylinder = cylinder(stack);
        ServerLevel level = player.serverLevel();
        if (cylinder.isEmpty()) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.DISPENSER_FAIL,
                    SoundSource.PLAYERS, 0.5F, 1.8F);
            return;
        }
        boolean silver = cylinder.charAt(0) == 'S';
        setCylinder(stack, cylinder.substring(1));
        Stats st = item.stats;
        player.getCooldowns().addCooldown(item, st.fireTicks());
        EquipmentRules.anim(player, PlayerAnim.RECOIL, 0, false);

        // Hip fire scatters; aimed shots go nearly where the sights are.
        float spread = isAiming(player) ? st.adsSpread() : st.hipSpread();
        if (player.isSprinting() || !player.onGround()) {
            spread += 2.5F;
        }
        float pitch = player.getXRot() + (float) player.getRandom().triangle(0.0, spread);
        float yaw = player.getYRot() + (float) player.getRandom().triangle(0.0, spread);
        Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
        Vec3 eye = player.getEyePosition();

        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST,
                SoundSource.PLAYERS, 1.6F, 0.5F + player.getRandom().nextFloat() * 0.08F);
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.PLAYERS, 0.4F, 1.9F);
        Vec3 muzzle = eye.add(dir.scale(1.1)).add(0, -0.12, 0);
        Vfx.play(level, Vfx.Kind.MUZZLE, muzzle, dir, 0xFFE2A0, 1.0F);
        item.shotSound(level, player);

        double range = st.range();
        BlockHitResult block = level.clip(new ClipContext(eye, eye.add(dir.scale(range)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? eye.add(dir.scale(range)) : block.getLocation();
        AABB box = player.getBoundingBox().expandTowards(dir.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, limit, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != player);
        Vec3 stop = hit != null ? hit.getLocation() : limit;

        // A tracer, gone in a blink: warm for lead, pale blue for silver.
        int tracer = silver ? 0xCFE8FF : 0xFFE9C0;
        Vfx.line(level, Vfx.Kind.TRACER, muzzle, stop, tracer, 1.0F);

        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            float damage = st.damage();
            boolean headshot = item.findsWeakness() || hit.getLocation().y > target.getEyeY() - 0.25;
            if (headshot) {
                damage *= 1.5F;
            }
            if (silver && target.getType().is(EntityTypeTags.UNDEAD)) {
                damage += 8.0F;
                Vfx.play(level, Vfx.Kind.HIT, stop, dir, 0xCFE8FF, 1.0F);
            } else {
                Vfx.play(level, Vfx.Kind.BULLET_HIT, stop, dir, headshot ? 0xFFF0C8 : 0xFF6A50, 0.6F);
            }
            target.invulnerableTime = 0; // fast follow-up shots all land
            target.hurt(player.damageSources().playerAttack(player), damage);
            target.knockback(item.knockback(), -dir.x, -dir.z);
            if (headshot) {
                level.playSound(null, target.getX(), target.getEyeY(), target.getZ(), SoundEvents.ANVIL_LAND,
                        SoundSource.PLAYERS, 0.25F, 2.0F);
            }
        } else if (block.getType() != HitResult.Type.MISS) {
            BlockPos pos = block.getBlockPos();
            BlockState state = level.getBlockState(pos);
            Vec3 at = block.getLocation();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 10, 0.05, 0.05, 0.05, 0.15);
            Vfx.play(level, Vfx.Kind.BULLET_HIT, at, dir, 0xFFD080, 0.6F);
            level.playSound(null, pos, state.getSoundType(level, pos, player).getHitSound(), SoundSource.BLOCKS, 0.9F, 1.4F);
        }
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(InteractionHand.MAIN_HAND));
        item.afterShot(player, stack);
    }

    // ------------------------------------------------------------------ reloading

    public static void reload(ServerPlayer player, ItemStack gun) {
        RevolverItem item = (RevolverItem) gun.getItem();
        int capacity = item.stats.capacity();
        String cylinder = cylinder(gun);
        if (cylinder.length() >= capacity || player.getCooldowns().isOnCooldown(item)) {
            return;
        }
        Inventory inv = player.getInventory();
        StringBuilder loaded = new StringBuilder(cylinder);
        loadFrom(item, player.getOffhandItem(), loaded, capacity);
        // the ammo pouch next, then the bag (ordinary rounds before silver)
        loadFrom(item, Equipment.item(player, Equipment.Slot.AMMO_1), loaded, capacity);
        loadFrom(item, Equipment.item(player, Equipment.Slot.AMMO_2), loaded, capacity);
        for (char want : new char[] {'L', 'S'}) {
            for (int i = 0; i < inv.getContainerSize() && loaded.length() < capacity; i++) {
                ItemStack s = inv.getItem(i);
                if (item.load(s) == want) {
                    loadFrom(item, s, loaded, capacity);
                }
            }
        }
        if (loaded.length() == cylinder.length()) {
            player.displayClientMessage(Component.translatable("message.beyonder.gun.no_rounds").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        setCylinder(gun, loaded.toString());
        inv.setChanged();
        player.getCooldowns().addCooldown(item, item.stats.reloadTicks());
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.CHAIN_PLACE,
                SoundSource.PLAYERS, 0.8F, 1.5F);
        EquipmentRules.anim(player, PlayerAnim.RELOAD,
                item.stats.reloadTicks(), false);
        // The cylinder swings back in near the end of the reload.
        Beyonders.later(player, item.stats.reloadTicks() - 8, () ->
                player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.IRON_DOOR_CLOSE,
                        SoundSource.PLAYERS, 0.45F, 2.0F));
    }

    private static void loadFrom(RevolverItem gun, ItemStack source, StringBuilder loaded, int capacity) {
        char kind = gun.load(source);
        if (kind == 0) {
            return;
        }
        while (loaded.length() < capacity && !source.isEmpty()) {
            loaded.append(kind);
            source.shrink(1);
        }
    }

    /** Rounds in the cylinder, next shot first: 'L' ordinary, 'S' silver. */
    public static String cylinder(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString(KEY);
    }

    private static void setCylinder(ItemStack stack, String value) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString(KEY, value);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Rounds this player could load into this gun, in the ammo pouch or anywhere in the inventory. */
    public static int reserve(Player player, ItemStack gunStack) {
        if (!(gunStack.getItem() instanceof RevolverItem gun)) {
            return 0;
        }
        int n = 0;
        for (var slot : new Equipment.Slot[] {
                Equipment.Slot.AMMO_1, Equipment.Slot.AMMO_2}) {
            ItemStack s = Equipment.item(player, slot);
            if (gun.load(s) != 0) {
                n += s.getCount();
            }
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (gun.load(s) != 0) {
                n += s.getCount();
            }
        }
        return n;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String cylinder = cylinder(stack);
        long silver = cylinder.chars().filter(c -> c == 'S').count();
        tooltip.add((silver > 0
                ? Component.translatable(loadedKey() + "_silver", cylinder.length(), stats.capacity(), silver)
                : Component.translatable(loadedKey(), cylinder.length(), stats.capacity()))
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.beyonder.revolver.controls").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(roundsKey()).withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    /** The client's camera kick for this gun. */
    public static float kick(ItemStack stack, boolean aiming) {
        float k = stats(stack).kick();
        return aiming ? k * 0.6F : k;
    }
}
