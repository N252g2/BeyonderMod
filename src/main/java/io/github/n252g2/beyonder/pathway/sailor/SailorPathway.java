package io.github.n252g2.beyonder.pathway.sailor;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

/**
 * The Sailor pathway (Tyrant), Sequence 9 so far. A Sailor is at home on the water: they swim fast,
 * hold their breath long and hit a little harder, and Read the Weather tells them when the sky will
 * turn. Sailing a boat across open water and fishing are their acts.
 */
public final class SailorPathway implements PathwayPowers {
    /** Sailor: sailing a moving boat on water, per second. */
    public static final Act SAIL = Act.steady("sail", Pathway.SAILOR, 9, 0.2F);
    /** Sailor: landing a catch. */
    public static final Act FISH = Act.of("fish", Pathway.SAILOR, 9, 2.0F);

    public static final ReadTheWeather READ_THE_WEATHER = Abilities.register(new ReadTheWeather());

    private SailorPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.SAILOR, new SailorPathway());
        NeoForge.EVENT_BUS.addListener(SailorPathway::onFished);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of(Traits.percent(NeoForgeMod.SWIM_SPEED, 0.35), Traits.add(Attributes.OXYGEN_BONUS, 2.0),
                Traits.add(Attributes.ATTACK_DAMAGE, 1.0));
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        if (player.getVehicle() instanceof Boat boat && boat.getDeltaMovement().horizontalDistanceSqr() > 0.01
                && (player.level().getFluidState(boat.blockPosition()).is(FluidTags.WATER)
                || player.level().getFluidState(boat.blockPosition().below()).is(FluidTags.WATER))) {
            Acting.perform(player, SAIL);
        }
    }

    private static void onFished(ItemFishedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Beyonders.has(player, Pathway.SAILOR, 9)) {
            Acting.perform(player, FISH);
        }
    }

    /** Sailor, Sequence 9: tells how long the sky will hold, or how long the rain or storm will last. */
    public static final class ReadTheWeather extends Ability {
        ReadTheWeather() {
            super("read_the_weather", Pathway.SAILOR, 9, 3.0F, 200, PlayerAnim.CAST_DIVINE);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!player.level().dimensionType().hasSkyLight() || player.level().dimensionType().hasCeiling()) {
                notice(player, "message.beyonder.weather.no_sky");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            Vfx.play(player.serverLevel(), Vfx.Kind.DIVINE, player.getEyePosition(), new Vec3(0.0, 1.0, 0.0).add(player.getLookAngle()),
                    0x9AD6FF, Vfx.power(data.sequence()));
            Beyonders.tell(player, forecast(player.serverLevel().getServer().getWorldData().overworldData())
                    .withStyle(ChatFormatting.AQUA), false);
            return true;
        }

        /** What a Sailor reads in the sky. */
        public static MutableComponent forecast(ServerLevelData w) {
            if (w.getClearWeatherTime() > 0) {
                return Component.translatable("message.beyonder.weather.clear_for", span(w.getClearWeatherTime()));
            }
            if (!w.isRaining()) {
                return Component.translatable("message.beyonder.weather.rain_in", span(w.getRainTime()));
            }
            if (w.isThundering()) {
                return Component.translatable("message.beyonder.weather.storm_for", span(Math.min(w.getRainTime(), w.getThunderTime())));
            }
            if (w.getThunderTime() < w.getRainTime()) {
                return Component.translatable("message.beyonder.weather.storm_in", span(w.getThunderTime()));
            }
            return Component.translatable("message.beyonder.weather.rain_for", span(w.getRainTime()));
        }

        private static Component span(int ticks) {
            return ticks < 1200 ? Component.translatable("message.beyonder.weather.soon")
                    : Component.translatable("message.beyonder.weather.minutes", ticks / 1200);
        }
    }
}
