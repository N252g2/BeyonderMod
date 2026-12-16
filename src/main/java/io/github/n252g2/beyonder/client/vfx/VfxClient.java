package io.github.n252g2.beyonder.client.vfx;

import io.github.n252g2.beyonder.client.GradingRenderer;
import io.github.n252g2.beyonder.content.BeyonderParticles;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.VfxPayload;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * Builds each visual effect ({@link Vfx.Kind}) from Beyonder's particle sprites. The look: crisp
 * shapes of light with a soft halo, a magic circle when a power is cast, rings and flashes on a hit,
 * cel-shaded smoke. Restraint comes from the power the server sends: at the first Sequences circles
 * are small, sparks few and everything brief; effects grow as a Beyonder climbs.
 */
public final class VfxClient {
    private static final RandomSource R = RandomSource.create();
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final float TAU = (float) (Math.PI * 2.0);

    private VfxClient() {}

    // ------------------------------------------------------------------ wiring

    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        sprites(event, BeyonderParticles.GLOW.get(), s -> Fx.GLOW = s);
        sprites(event, BeyonderParticles.CORE.get(), s -> Fx.CORE = s);
        sprites(event, BeyonderParticles.SPARK.get(), s -> Fx.SPARK = s);
        sprites(event, BeyonderParticles.STAR.get(), s -> Fx.STAR = s);
        sprites(event, BeyonderParticles.MOTE.get(), s -> Fx.MOTE = s);
        sprites(event, BeyonderParticles.PLUS.get(), s -> Fx.PLUS = s);
        sprites(event, BeyonderParticles.RING.get(), s -> Fx.RING = s);
        sprites(event, BeyonderParticles.SHOCK.get(), s -> Fx.SHOCK = s);
        sprites(event, BeyonderParticles.SLASH.get(), s -> Fx.SLASH = s);
        sprites(event, BeyonderParticles.IMPACT.get(), s -> Fx.IMPACT = s);
        sprites(event, BeyonderParticles.GLYPH.get(), s -> Fx.GLYPH = s);
        sprites(event, BeyonderParticles.DOOR.get(), s -> Fx.DOOR = s);
        sprites(event, BeyonderParticles.EYE.get(), s -> Fx.EYE = s);
        sprites(event, BeyonderParticles.NOTE.get(), s -> Fx.NOTE = s);
        sprites(event, BeyonderParticles.SMOKE.get(), s -> Fx.SMOKE = s);
        sprites(event, BeyonderParticles.MIST.get(), s -> Fx.MIST = s);
        sprites(event, BeyonderParticles.EMBER.get(), s -> Fx.EMBER = s);
        sprites(event, BeyonderParticles.FLAME.get(), s -> Fx.FLAME = s);
        sprites(event, BeyonderParticles.WISP.get(), s -> Fx.WISP = s);
        sprites(event, BeyonderParticles.LEAF.get(), s -> Fx.LEAF = s);
        sprites(event, BeyonderParticles.PETAL.get(), s -> Fx.PETAL = s);
        sprites(event, BeyonderParticles.SHARD.get(), s -> Fx.SHARD = s);
        sprites(event, BeyonderParticles.CARD.get(), s -> Fx.CARD = s);
        sprites(event, BeyonderParticles.PAPER.get(), s -> Fx.PAPER = s);
    }

    /** Keeps the sprite set for the effects, and lets /particle show the bare sprite. */
    private static void sprites(RegisterParticleProvidersEvent event, ParticleType<SimpleParticleType> type, Consumer<SpriteSet> keep) {
        event.registerSpriteSet(type, sprites -> {
            keep.accept(sprites);
            ParticleProvider<SimpleParticleType> provider = (t, level, x, y, z, dx, dy, dz) ->
                    new VfxParticle(level, Fx.of(sprites).at(new Vec3(x, y, z)).vel(dx, dy, dz).size(0.25F).life(30));
            return provider;
        });
    }

    private static boolean shaders;

    /** Whether an Iris shader pack is drawing the world (checked once a tick). */
    static boolean shadersOn() {
        return shaders;
    }

    /** Plays the effects the server has sent. */
    public static void onClientTick(ClientTickEvent.Post event) {
        shaders = GradingRenderer.irisShadersActive();
        if (Minecraft.getInstance().level == null) {
            while (ClientInbox.pollEffect() != null) {
                // nothing to draw them in
            }
            return;
        }
        VfxPayload p;
        int budget = 64;
        while (budget-- > 0 && (p = ClientInbox.pollEffect()) != null) {
            Vfx.Kind[] kinds = Vfx.Kind.values();
            if (p.kind() >= 0 && p.kind() < kinds.length) {
                play(kinds[p.kind()], new Vec3(p.x(), p.y(), p.z()), new Vec3(p.dx(), p.dy(), p.dz()), p.color(), p.power());
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    static int mix(int a, int b, float t) {
        int r = Mth.lerpInt(t, a >> 16 & 255, b >> 16 & 255);
        int g = Mth.lerpInt(t, a >> 8 & 255, b >> 8 & 255);
        int bl = Mth.lerpInt(t, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }

    static int light(int c, float t) {
        return mix(c, 0xFFFFFF, t);
    }

    static int dark(int c, float t) {
        return mix(c, 0x000000, t);
    }

    private static float f(float lo, float hi) {
        return lo + R.nextFloat() * (hi - lo);
    }

    /** A random direction. */
    private static Vec3 dir() {
        double z = R.nextDouble() * 2 - 1;
        double a = R.nextDouble() * Math.PI * 2;
        double s = Math.sqrt(1 - z * z);
        return new Vec3(s * Math.cos(a), z, s * Math.sin(a));
    }

    private static Vec3 jitter(double scale) {
        return dir().scale(R.nextDouble() * scale);
    }

    private static Vec3 norm(Vec3 v, Vec3 fallback) {
        return v.lengthSqr() < 1.0E-8 ? fallback : v.normalize();
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0.0, v.z);
        return h.lengthSqr() < 1.0E-8 ? new Vec3(0, 0, 1) : h.normalize();
    }

    private static int count(int base, float perPower, float power) {
        return base + Math.round(perPower * power);
    }

    // ------------------------------------------------------------------ the effects

    public static void play(Vfx.Kind kind, Vec3 at, Vec3 dir, int c, float p) {
        switch (kind) {
            case CAST -> cast(at, c, p);
            case DIVINE -> divine(at, dir, c, p);
            case CARD -> card(at, dir, c, p);
            case AIR_BULLET -> airBullet(at, dir, c, p);
            case HIT -> hit(at, dir, c, p);
            case FLAME_STEP -> flameStep(at, p);
            case PAPER -> paper(at, p);
            case DOOR -> door(at, dir, c, p);
            case PILFER -> pilfer(at, dir, c);
            case MIND -> mind(at, c, p);
            case SONG -> song(at, c, p);
            case PRAYER -> prayer(at, c, p);
            case SOUL -> soul(at, dir, p);
            case SLASH -> slash(at, dir, c, p);
            case VANISH -> vanish(at, c, p);
            case BACKSTAB -> backstab(at, dir, c, p);
            case POINT -> point(at, dir, c, p);
            case MEND -> mend(at, c, p);
            case LUCK -> luck(at, p);
            case GROW -> grow(at, p);
            case HEAL -> heal(at, c, p);
            case GRIT -> grit(at, dir, p);
            case CHAINS -> chains(at, c, p);
            case OBJECTION -> objection(at, dir, c, p);
            case HALT -> halt(at, dir, c, p);
            case PILLAR -> pillar(at, c, p);
            case AWAKEN -> awaken(at, c, p);
            case LOST -> lost(at, p);
            case BREW -> brew(at, c, p);
            case BREW_RUIN -> brewRuin(at);
            case MUZZLE -> muzzle(at, dir);
            case TRACER -> tracer(at, dir, c);
            case BULLET_HIT -> bulletHit(at, dir, c);
            case ARRIVAL -> arrival(at, c, p);
            case RAGE -> rage(at, c, p);
            case SMASH -> smash(at, dir, c, p);
        }
    }

    /** A magic circle turning at the feet, a flash at its heart, a ring spreading from it and motes rising off its rim. */
    static void cast(Vec3 at, int c, float p) {
        Vec3 base = at.add(0.0, 0.06, 0.0);
        float s = 0.55F + p * 0.35F;
        Fx.of(Fx.GLYPH).at(base).plane(UP).turn(R.nextFloat() * TAU, 0.07F).color(light(c, 0.25F)).alpha(0.95F)
                .size(s * 0.7F, s).easeOut().life(18).fadeIn(2).fadeOutFrom(0.45F).key().spawn();
        Fx.of(Fx.RING).at(base.add(0.0, 0.01, 0.0)).plane(UP).color(c).alpha(0.7F)
                .size(s * 0.3F, s * 1.35F).easeOut().life(10).fadeOutFrom(0.15F).key().spawn();
        Fx.of(Fx.CORE).at(base.add(0.0, 0.15, 0.0)).color(light(c, 0.5F)).size(0.35F, 0.0F).life(4).key().spawn();
        Fx.of(Fx.GLOW).at(base.add(0.0, 0.2, 0.0)).color(c).alpha(0.35F).size(s * 1.1F).life(8).spawn();
        int n = count(4, 4, p);
        for (int i = 0; i < n; i++) {
            float a = TAU * i / n + R.nextFloat() * 0.5F;
            Vec3 rim = base.add(Math.cos(a) * s * 0.8, 0.0, Math.sin(a) * s * 0.8);
            Fx.of(Fx.MOTE).at(rim).vel(0.0, f(0.05F, 0.1F), 0.0).color(light(c, 0.45F)).size(0.07F, 0.025F)
                    .life(14 + R.nextInt(10)).drag(0.95F).delay(R.nextInt(4)).spawn();
        }
    }

    /** An eye of light opens before the face, with a ring and a few twinkles. */
    static void divine(Vec3 eye, Vec3 dir, int c, float p) {
        Vec3 f = norm(dir, new Vec3(0, 0, 1));
        Vec3 spot = eye.add(f.scale(1.1)).add(0.0, 0.25, 0.0);
        Fx.of(Fx.EYE).at(spot).color(light(c, 0.2F)).alpha(1.0F).size(0.2F + 0.06F * p, 0.28F + 0.1F * p).easeOut()
                .life(16).fadeIn(3).fadeOutFrom(0.5F).key().spawn();
        Fx.of(Fx.RING).at(spot).plane(f).color(c).alpha(0.55F).size(0.05F, 0.35F + 0.2F * p).easeOut().life(10).spawn();
        for (int i = 0; i < 3; i++) {
            Fx.of(Fx.STAR).at(spot.add(jitter(0.4))).color(light(c, 0.5F)).size(0.08F, 0.0F)
                    .life(8 + R.nextInt(6)).delay(R.nextInt(5)).spawn();
        }
    }

    /** A card flies to its mark, glowing, a streak of light behind it. */
    static void card(Vec3 from, Vec3 dir, int c, float p) {
        double dist = dir.length();
        if (dist < 0.1) {
            return;
        }
        Vec3 f = dir.scale(1.0 / dist);
        int ticks = Math.max(2, (int) Math.ceil(dist / 5.0));
        Vec3 v = dir.scale(1.0 / ticks);
        Fx.of(Fx.CARD).at(from).vel(v).size(0.2F).life(ticks + 1).spin(0.9F).drag(1.0F).solid().bright()
                .fadeOutFrom(0.95F).key().spawn();
        Fx.of(Fx.GLOW).at(from).vel(v).color(c).alpha(0.55F).size(0.32F).life(ticks + 1).drag(1.0F).key().spawn();
        int segs = (int) Mth.clamp(dist / 1.6, 2, 14);
        for (int k = 0; k < segs; k++) {
            double along = dist * (k + 0.5) / segs;
            Fx.of(Fx.SPARK).at(from.add(f.scale(along))).streakAlong(f, 0.16F).size((float) (dist / segs * 0.6))
                    .color(light(c, 0.45F)).alpha(0.8F).life(5).delay((int) (ticks * along / dist)).fadeOutFrom(0.05F).spawn();
        }
    }

    /** A bullet of air: a ring of pressure flies with it, rings stay behind along its path, pale speed lines. */
    static void airBullet(Vec3 from, Vec3 dir, int c, float p) {
        double dist = dir.length();
        if (dist < 0.1) {
            return;
        }
        Vec3 f = dir.scale(1.0 / dist);
        Vec3 side = norm(f.cross(UP), new Vec3(1, 0, 0));
        Vec3 lift = side.cross(f);
        int air = light(c, 0.7F);
        int ticks = (int) Math.max(2.0, Math.ceil(dist / 8.0));
        Vec3 v = dir.scale(1.0 / ticks);
        Fx.of(Fx.SHOCK).at(from.add(f.scale(0.6))).plane(f).color(air).alpha(0.65F).size(0.1F, 0.5F + 0.2F * p).easeOut()
                .life(5).key().spawn();
        Fx.of(Fx.SHOCK).at(from).vel(v).drag(1.0F).plane(f).color(air).alpha(0.9F).size(0.42F + 0.12F * p).life(ticks).key().spawn();
        Fx.of(Fx.GLOW).at(from).vel(v).drag(1.0F).color(air).alpha(0.6F).size(0.4F).life(ticks).key().spawn();
        Fx.of(Fx.CORE).at(from).vel(v).drag(1.0F).color(0xFFFFFF).size(0.14F).life(ticks).spawn();
        for (double d = 2.0; d < dist; d += 2.5) {
            int delay = (int) (ticks * d / dist);
            Fx.of(Fx.SHOCK).at(from.add(f.scale(d))).plane(f).color(air).alpha(0.5F).size(0.1F, 0.38F + 0.15F * p).easeOut()
                    .life(6).delay(delay).spawn();
        }
        for (int i = 0; i < count(4, 4, p); i++) {
            double d = R.nextDouble() * dist;
            Vec3 off = side.scale(f(-0.3F, 0.3F)).add(lift.scale(f(-0.3F, 0.3F)));
            Fx.of(Fx.SPARK).at(from.add(f.scale(d)).add(off)).streakAlong(f, 0.08F).size(1.3F).color(0xEAF4FF).alpha(0.8F)
                    .life(4).delay((int) (ticks * d / dist)).fadeOutFrom(0.1F).spawn();
        }
    }

    /** An impact: a jagged flash, a white star, a ring, and sparks thrown on along the blow. */
    static void hit(Vec3 at, Vec3 dir, int c, float p) {
        Vec3 f = norm(dir, UP);
        Fx.of(Fx.IMPACT).at(at).roll(R.nextFloat() * TAU).color(light(c, 0.35F)).alpha(1.0F)
                .size(0.25F + 0.14F * p, 0.5F + 0.25F * p).easeOut().life(5).fadeOutFrom(0.2F).key().spawn();
        Fx.of(Fx.STAR).at(at).color(0xFFFFFF).alpha(0.9F).size(0.32F + 0.12F * p, 0.04F).life(4).key().spawn();
        Fx.of(Fx.RING).at(at).plane(f).color(c).alpha(0.6F).size(0.1F, 0.45F + 0.25F * p).easeOut().life(7)
                .fadeOutFrom(0.1F).spawn();
        for (int i = 0; i < count(4, 5, p); i++) {
            Vec3 v = norm(f.add(jitter(0.9)), f).scale(f(0.16F, 0.4F));
            Fx.of(Fx.SPARK).at(at).vel(v).streak(1.6F).thin(0.2F).size(0.035F).color(light(c, 0.55F)).fadeTo(c)
                    .life(6 + R.nextInt(5)).gravity(0.4F).drag(0.82F).spawn();
        }
    }

    /** Fire leaps up round the feet: tongues of flame, embers, a hot ring. */
    static void flameStep(Vec3 at, float p) {
        for (int i = 0; i < count(5, 6, p); i++) {
            double a = R.nextDouble() * Math.PI * 2;
            double r = R.nextDouble() * 0.45;
            Vec3 pos = at.add(Math.cos(a) * r, R.nextDouble() * 0.3, Math.sin(a) * r);
            Fx.of(Fx.FLAME).animate().at(pos).vel(Math.cos(a) * 0.02, f(0.05F, 0.1F), Math.sin(a) * 0.02)
                    .color(0xFFD868).fadeTo(0xFF3A12).alpha(0.9F).size(f(0.18F, 0.28F), 0.05F).life(10 + R.nextInt(6))
                    .drag(0.92F).key().spawn();
        }
        for (int i = 0; i < count(3, 4, p); i++) {
            Fx.of(Fx.MOTE).at(at.add(jitter(0.4)).add(0.0, 0.3, 0.0)).vel(f(-0.04F, 0.04F), f(0.08F, 0.16F), f(-0.04F, 0.04F))
                    .color(0xFFB848).fadeTo(0xFF4010).size(0.05F, 0.015F).life(18 + R.nextInt(10)).gravity(-0.02F)
                    .drag(0.94F).spawn();
        }
        Fx.of(Fx.SHOCK).at(at.add(0.0, 0.05, 0.0)).plane(UP).color(0xFF7A30).alpha(0.55F).size(0.2F, 0.75F + 0.3F * p)
                .easeOut().life(8).key().spawn();
        Fx.of(Fx.GLOW).at(at.add(0.0, 0.6, 0.0)).color(0xFF8A30).alpha(0.45F).size(0.7F).life(6).spawn();
    }

    /** Paper scraps burst out and tumble down; a puff of white. */
    static void paper(Vec3 at, float p) {
        for (int i = 0; i < count(5, 5, p); i++) {
            Fx.of(Fx.PAPER).solid().bright().at(at.add(jitter(0.3))).vel(dir().scale(f(0.12F, 0.28F)).add(0.0, 0.08, 0.0))
                    .spin(f(-0.3F, 0.3F)).roll(R.nextFloat() * TAU).size(f(0.09F, 0.14F)).life(20 + R.nextInt(15))
                    .gravity(0.12F).drag(0.9F).physics().fadeOutFrom(0.7F).key().spawn();
        }
        for (int i = 0; i < 3; i++) {
            Fx.of(Fx.SMOKE).solid().at(at.add(jitter(0.25))).vel(jitter(0.03)).color(0xEDE9E0).alpha(0.65F)
                    .size(0.25F, 0.5F).life(12 + R.nextInt(5)).spin(f(-0.05F, 0.05F)).spawn();
        }
        Fx.of(Fx.STAR).at(at).color(0xFFFFFF).size(0.3F, 0.0F).life(4).key().spawn();
    }

    /** A door of light stands up facing the way you look, and motes are drawn into it. */
    static void door(Vec3 at, Vec3 dir, int c, float p) {
        Vec3 f = flat(dir);
        Vec3 right = f.cross(UP).normalize();
        Vec3 centre = at.add(0.0, 1.0, 0.0);
        Fx.of(Fx.DOOR).at(centre).plane(right, UP).color(light(c, 0.2F)).alpha(0.95F).size(1.0F, 1.06F).life(16)
                .fadeIn(2).fadeOutFrom(0.5F).key().spawn();
        Fx.of(Fx.GLOW).at(centre).color(c).alpha(0.35F).size(0.9F).life(10).spawn();
        for (int i = 0; i < count(5, 6, p); i++) {
            Vec3 from = centre.add(jitter(1.4));
            Fx.of(Fx.MOTE).at(from).vel(centre.subtract(from).scale(0.1)).color(light(c, 0.5F)).size(0.05F, 0.02F)
                    .life(10).drag(1.0F).spawn();
        }
    }

    /** A glint flies from the robbed creature to the thief's hand, trailing motes, and is caught with a twinkle. */
    static void pilfer(Vec3 from, Vec3 dir, int c) {
        double dist = dir.length();
        int ticks = Mth.clamp((int) Math.ceil(dist / 0.7), 3, 10);
        Vec3 v = dir.scale(1.0 / ticks);
        Fx.of(Fx.STAR).at(from).vel(v).drag(1.0F).roll(0.4F).spin(0.25F).color(0xFFEDB0).size(0.2F).life(ticks).key().spawn();
        Fx.of(Fx.GLOW).at(from).vel(v).drag(1.0F).color(c).alpha(0.5F).size(0.32F).life(ticks).key().spawn();
        Fx.of(Fx.SPARK).at(from).vel(v).drag(1.0F).streak(1.6F).color(light(c, 0.4F)).size(0.05F).life(ticks).spawn();
        Fx.of(Fx.RING).at(from).color(c).alpha(0.5F).size(0.1F, 0.4F).easeOut().life(5).spawn();
        for (int k = 1; k < ticks; k++) {
            Fx.of(Fx.MOTE).at(from.add(v.scale(k)).add(jitter(0.06))).vel(jitter(0.01)).color(light(c, 0.45F))
                    .size(0.05F, 0.0F).life(8).delay(k).spawn();
        }
        Vec3 hand = from.add(dir);
        Fx.of(Fx.STAR).at(hand).roll(0.3F).color(0xFFF4CC).size(0.42F, 0.0F).life(6).delay(ticks).key().spawn();
        Fx.of(Fx.RING).at(hand).color(light(c, 0.3F)).alpha(0.7F).size(0.05F, 0.5F).easeOut().life(6).delay(ticks).spawn();
    }

    /** An eye above a creature's head, a ring turning under it: its mind has been read. */
    static void mind(Vec3 at, int c, float p) {
        Fx.of(Fx.EYE).at(at).color(light(c, 0.2F)).alpha(1.0F).size(0.2F, 0.36F + 0.1F * p).easeOut().life(26)
                .fadeIn(4).fadeOutFrom(0.6F).key().spawn();
        Fx.of(Fx.GLOW).at(at).color(c).alpha(0.4F).size(0.3F, 0.6F).easeOut().life(20).fadeIn(3).spawn();
        Fx.of(Fx.RING).at(at.add(0.0, -0.4, 0.0)).plane(UP).color(light(c, 0.2F)).alpha(0.75F).size(0.2F, 0.6F).easeOut()
                .life(18).key().spawn();
        for (int i = 0; i < 2; i++) {
            Fx.of(Fx.STAR).at(at.add(jitter(0.35))).color(light(c, 0.5F)).size(0.07F, 0.0F).life(8).delay(2 + R.nextInt(8)).spawn();
        }
    }

    /** Notes of light rise and turn round the singer; a wave spreads over the ground. */
    static void song(Vec3 at, int c, float p) {
        for (int i = 0; i < count(4, 5, p); i++) {
            double a = R.nextDouble() * Math.PI * 2;
            Vec3 pos = at.add(Math.cos(a) * 0.6, 0.8 + R.nextDouble() * 0.8, Math.sin(a) * 0.6);
            Fx.of(Fx.NOTE).at(pos).vel(Math.cos(a + 1.3) * 0.03, f(0.035F, 0.065F), Math.sin(a + 1.3) * 0.03).drag(0.97F)
                    .color(light(c, R.nextFloat() * 0.45F)).alpha(0.95F).size(f(0.09F, 0.13F)).life(26 + R.nextInt(10))
                    .fadeIn(4).roll(f(-0.25F, 0.25F)).delay(R.nextInt(6)).key().spawn();
        }
        Vec3 ground = at.add(0.0, 0.05, 0.0);
        Fx.of(Fx.RING).at(ground).plane(UP).color(c).alpha(0.45F).size(0.4F, 2.0F + 1.5F * p).easeOut().life(16)
                .fadeOutFrom(0.2F).key().spawn();
        Fx.of(Fx.RING).at(ground).plane(UP).color(light(c, 0.3F)).alpha(0.3F).size(0.4F, 1.6F + 1.2F * p).easeOut().life(16)
                .delay(4).fadeOutFrom(0.2F).spawn();
        Fx.of(Fx.GLOW).at(at.add(0.0, 1.1, 0.0)).color(c).alpha(0.3F).size(0.8F).life(10).spawn();
    }

    /** Dark smoke and wisps curl upwards, a dark ring spreads, an eye opens above. */
    static void prayer(Vec3 at, int c, float p) {
        for (int i = 0; i < count(3, 3, p); i++) {
            Fx.of(Fx.SMOKE).solid().at(at.add(f(-0.5F, 0.5F), R.nextDouble() * 0.6, f(-0.5F, 0.5F)))
                    .vel(0.0, f(0.015F, 0.035F), 0.0).color(0x1A1020).alpha(0.55F).size(0.25F, 0.55F)
                    .life(28 + R.nextInt(10)).spin(f(-0.04F, 0.04F)).fadeIn(4).spawn();
        }
        for (int i = 0; i < count(2, 3, p); i++) {
            double a = R.nextDouble() * Math.PI * 2;
            Fx.of(Fx.WISP).at(at.add(Math.cos(a) * 0.5, 0.2, Math.sin(a) * 0.5))
                    .vel(-Math.sin(a) * 0.03, 0.035, Math.cos(a) * 0.03).drag(0.98F).color(light(c, 0.3F)).alpha(0.9F)
                    .size(0.12F, 0.05F).life(30).fadeIn(5).delay(R.nextInt(6)).spawn();
        }
        Fx.of(Fx.RING).at(at.add(0.0, 0.05, 0.0)).plane(UP).color(c).alpha(0.65F).size(0.4F, 1.2F + 0.4F * p)
                .easeOut().life(20).key().spawn();
        Fx.of(Fx.GLYPH).at(at.add(0.0, 0.06, 0.0)).plane(UP).turn(R.nextFloat() * TAU, -0.03F).color(dark(c, 0.15F))
                .alpha(0.6F).size(0.5F, 0.9F + 0.3F * p).easeOut().life(26).fadeIn(4).fadeOutFrom(0.5F).spawn();
        Vec3 eye = at.add(0.0, 2.5, 0.0);
        Fx.of(Fx.EYE).at(eye).color(light(c, 0.35F)).alpha(0.95F).size(0.2F, 0.34F).easeOut().life(30)
                .fadeIn(6).fadeOutFrom(0.6F).key().spawn();
        Fx.of(Fx.GLOW).at(eye).color(c).alpha(0.35F).size(0.55F).life(24).fadeIn(6).spawn();
    }

    /** Soul wisps run to the target, which rises in a ring of pale souls. */
    static void soul(Vec3 from, Vec3 dir, float p) {
        double dist = dir.length();
        if (dist < 0.1) {
            return;
        }
        Vec3 f = dir.scale(1.0 / dist);
        int soul = 0x8FEAFF;
        int ticks = Math.max(2, (int) (dist / 3.0));
        for (int i = 0; i < count(4, 4, p); i++) {
            double d = R.nextDouble() * dist;
            Fx.of(Fx.WISP).at(from.add(f.scale(d)).add(jitter(0.15))).vel(f.scale(0.05).add(0.0, 0.02, 0.0)).color(soul)
                    .alpha(0.85F).size(0.15F, 0.06F).life(10 + R.nextInt(6)).delay((int) (ticks * d / dist)).spawn();
        }
        Vec3 end = from.add(dir);
        Fx.of(Fx.RING).at(end.add(0.0, 0.05, 0.0)).plane(UP).color(0x7FE6FF).alpha(0.6F).size(0.3F, 0.9F + 0.3F * p)
                .easeOut().life(14).delay(ticks).key().spawn();
        Fx.of(Fx.STAR).at(end.add(0.0, 1.0, 0.0)).color(0xDFFBFF).size(0.35F, 0.0F).life(5).delay(ticks).key().spawn();
        for (int i = 0; i < count(3, 3, p); i++) {
            Fx.of(Fx.WISP).at(end.add(f(-0.35F, 0.35F), R.nextDouble() * 0.6, f(-0.35F, 0.35F)))
                    .vel(0.0, f(0.05F, 0.08F), 0.0).color(soul).alpha(0.9F).size(0.16F, 0.06F).life(24)
                    .delay(ticks + R.nextInt(5)).spawn();
        }
    }

    /**
     * A crescent sword-arc cut diagonally across the view (drawn facing whoever watches, so it reads
     * from every side), an echo just behind it, sparks off its edge.
     */
    static void slash(Vec3 at, Vec3 dir, int c, float p) {
        Vec3 f = flat(dir);
        float sign = R.nextBoolean() ? 1.0F : -1.0F;
        float roll = f(0.5F, 0.9F) * sign;
        Vec3 centre = at.add(f.scale(1.0));
        float s = 0.9F + 0.7F * p;
        Fx.of(Fx.SLASH).at(centre).roll(roll).spin(sign * 0.12F).color(light(c, 0.55F)).alpha(1.0F)
                .size(s * 0.85F, s * 1.05F).easeOut().life(6).fadeOutFrom(0.3F).key().spawn();
        Fx.of(Fx.SLASH).at(centre).roll(roll - sign * 0.35F).spin(sign * 0.12F).color(c).alpha(0.5F)
                .size(s, s * 1.15F).easeOut().life(6).delay(1).fadeOutFrom(0.2F).spawn();
        Vec3 right = f.cross(UP).normalize();
        for (int i = 0; i < count(3, 4, p); i++) {
            Vec3 pos = centre.add(right.scale(f(-0.8F, 0.8F) * s)).add(0.0, f(-0.5F, 0.5F) * s, 0.0);
            Fx.of(Fx.SPARK).at(pos).vel(f.scale(0.1).add(right.scale(f(-0.1F, 0.1F)))).streak(1.5F).size(0.035F)
                    .color(light(c, 0.6F)).life(5).drag(0.85F).spawn();
        }
    }

    /** A burst of dark smoke round a flash of the pathway's colour, streaks fleeing it, a ring at the feet. */
    static void vanish(Vec3 at, int c, float p) {
        int smoke = mix(c, 0x1E1A24, 0.75F);
        Fx.of(Fx.GLOW).at(at).color(c).alpha(0.55F).size(0.7F, 0.3F).life(7).key().spawn();
        Fx.of(Fx.CORE).at(at).color(light(c, 0.5F)).size(0.3F, 0.0F).life(4).key().spawn();
        for (int i = 0; i < count(6, 5, p); i++) {
            Fx fx = Fx.of(Fx.SMOKE).solid().at(at.add(jitter(0.35))).vel(dir().scale(f(0.04F, 0.1F)).add(0.0, 0.02, 0.0))
                    .color(smoke).alpha(0.85F).size(0.3F, f(0.55F, 0.8F)).life(18 + R.nextInt(10)).spin(f(-0.06F, 0.06F));
            if (i < 3) {
                fx.key();
            }
            fx.spawn();
        }
        for (int i = 0; i < count(5, 5, p); i++) {
            Fx.of(Fx.SPARK).at(at).vel(dir().scale(0.4)).streak(1.5F).color(light(c, 0.35F)).size(0.04F).life(6)
                    .drag(0.8F).spawn();
        }
        Fx.of(Fx.RING).at(at.add(0.0, -0.95, 0.0)).plane(UP).color(c).alpha(0.55F).size(0.3F, 1.3F)
                .easeOut().life(10).spawn();
    }

    /** Two quick crossed cuts, a flash and sparks. */
    static void backstab(Vec3 at, Vec3 dir, int c, float p) {
        float s0 = 0.35F + 0.12F * p;
        float s1 = 0.5F + 0.18F * p;
        Fx.of(Fx.SLASH).at(at).roll(0.785F).color(light(c, 0.4F)).alpha(0.95F).size(s0, s1).easeOut().life(5)
                .fadeOutFrom(0.2F).key().spawn();
        Fx.of(Fx.SLASH).at(at).roll(-0.785F + (float) Math.PI).color(light(c, 0.4F)).alpha(0.95F).size(s0, s1).easeOut()
                .life(5).delay(1).fadeOutFrom(0.2F).key().spawn();
        Fx.of(Fx.STAR).at(at).color(0xFFFFFF).size(0.3F, 0.0F).life(4).key().spawn();
        Vec3 f = norm(dir, UP);
        for (int i = 0; i < count(3, 3, p); i++) {
            Fx.of(Fx.SPARK).at(at).vel(norm(f.add(jitter(0.8)), f).scale(f(0.15F, 0.3F))).streak(1.5F).size(0.03F)
                    .color(light(c, 0.5F)).life(6).gravity(0.4F).drag(0.82F).spawn();
        }
    }

    /** Motes streaming off the way something lies. */
    static void point(Vec3 eye, Vec3 dir, int c, float p) {
        Vec3 f = norm(dir, new Vec3(0, 0, 1));
        for (int i = 0; i < count(5, 4, p); i++) {
            Fx.of(Fx.MOTE).at(eye.add(f.scale(0.7)).add(jitter(0.15))).vel(f.scale(f(0.2F, 0.3F)).add(jitter(0.02)))
                    .color(light(c, 0.4F)).size(0.08F, 0.03F).life(14).drag(0.97F).delay(i * 2).key().spawn();
        }
        Fx.of(Fx.SPARK).at(eye.add(f.scale(1.2))).vel(f.scale(0.35)).streak(2.5F).size(0.05F).color(light(c, 0.5F)).life(10)
                .drag(0.97F).spawn();
    }

    /** Sparkles drawn into the hand, then a flash and a small ring. */
    static void mend(Vec3 at, int c, float p) {
        int gold = light(mix(c, 0xFFD878, 0.5F), 0.2F);
        Fx.of(Fx.GLYPH).at(at.add(0.0, -0.25, 0.0)).plane(UP).turn(R.nextFloat() * TAU, 0.12F).color(light(c, 0.3F))
                .alpha(0.85F).size(0.3F, 0.55F).easeOut().life(16).fadeIn(2).fadeOutFrom(0.5F).key().spawn();
        for (int i = 0; i < count(5, 4, p); i++) {
            Vec3 from = at.add(dir().scale(0.9));
            int d = R.nextInt(4);
            Fx.of(Fx.STAR).at(from).vel(at.subtract(from).scale(1.0 / 8.0)).drag(1.0F).color(gold).size(0.16F, 0.08F)
                    .life(8).delay(d).key().spawn();
        }
        Fx.of(Fx.GLOW).at(at).color(gold).alpha(0.5F).size(0.45F).life(6).delay(9).spawn();
        Fx.of(Fx.STAR).at(at).color(0xFFF6DA).size(0.5F, 0.0F).life(5).delay(9).key().spawn();
        Fx.of(Fx.RING).at(at).plane(UP).color(gold).alpha(0.8F).size(0.1F, 0.7F).easeOut().life(8).delay(9).spawn();
    }

    /** Luck: golden-green twinkles and a few tumbling petals. */
    static void luck(Vec3 at, float p) {
        for (int i = 0; i < count(3, 3, p); i++) {
            Fx fx = Fx.of(Fx.STAR).at(at.add(jitter(0.7))).color(i % 2 == 0 ? 0xFFE680 : 0xB8F070).size(0.2F, 0.0F)
                    .life(8 + R.nextInt(5)).delay(R.nextInt(8));
            if (i == 0) {
                fx.key();
            }
            fx.spawn();
        }
        for (int i = 0; i < count(2, 3, p); i++) {
            Fx.of(Fx.PETAL).at(at.add(jitter(0.4))).vel(jitter(0.05).add(0.0, 0.04, 0.0)).color(0xC8F090).alpha(0.9F)
                    .spin(f(-0.2F, 0.2F)).size(0.1F).life(24).gravity(0.05F).drag(0.92F).spawn();
        }
        Fx.of(Fx.GLOW).at(at).color(0xFFE070).alpha(0.3F).size(0.6F).life(6).spawn();
    }

    /** Glowing leaves and green motes rise from a plant, a green ring spreads at its foot. */
    static void grow(Vec3 at, float p) {
        int[] greens = {0x8FE060, 0xB8F07A, 0x6FD04A};
        for (int i = 0; i < count(3, 3, p); i++) {
            Fx.of(Fx.LEAF).at(at.add(f(-0.4F, 0.4F), 0.0, f(-0.4F, 0.4F)))
                    .vel(f(-0.02F, 0.02F), f(0.05F, 0.09F), f(-0.02F, 0.02F)).color(greens[R.nextInt(3)]).alpha(0.95F)
                    .spin(f(-0.2F, 0.2F)).roll(R.nextFloat() * TAU).size(0.12F).life(22).gravity(0.02F).drag(0.93F).key().spawn();
        }
        for (int i = 0; i < 4; i++) {
            Fx.of(Fx.MOTE).at(at.add(f(-0.4F, 0.4F), 0.1, f(-0.4F, 0.4F))).vel(0.0, f(0.03F, 0.06F), 0.0).color(0xC8F890)
                    .size(0.07F, 0.025F).life(16).delay(R.nextInt(5)).spawn();
        }
        Fx.of(Fx.RING).at(at.add(0.0, 0.05, 0.0)).plane(UP).color(0x9BE070).alpha(0.65F).size(0.1F, 0.7F).easeOut().life(10)
                .key().spawn();
    }

    /** Plus-shaped lights rise round the patient, a soft glow and a ring at their feet. */
    static void heal(Vec3 at, int c, float p) {
        int warm = mix(c, 0x9CF0B0, 0.4F);
        for (int i = 0; i < count(4, 4, p); i++) {
            Fx.of(Fx.PLUS).at(at.add(f(-0.4F, 0.4F), f(-0.5F, 0.5F), f(-0.4F, 0.4F))).vel(0.0, f(0.03F, 0.05F), 0.0)
                    .color(light(warm, 0.2F)).size(0.13F, 0.08F).life(20 + R.nextInt(8)).fadeIn(3).delay(R.nextInt(5))
                    .key().spawn();
        }
        Fx.of(Fx.GLOW).at(at).color(warm).alpha(0.35F).size(0.7F).life(12).spawn();
        Fx.of(Fx.RING).at(at.add(0.0, -0.9, 0.0)).plane(UP).color(warm).alpha(0.5F).size(0.3F, 0.9F).easeOut().life(14).spawn();
    }

    /** A cloud of grit and specks flung into someone's face. */
    static void grit(Vec3 at, Vec3 dir, float p) {
        Vec3 f = norm(dir, new Vec3(0, 0, 1));
        Fx.of(Fx.STAR).at(at).color(0xF4E6B8).size(0.4F, 0.0F).life(4).key().spawn();
        Fx.of(Fx.IMPACT).at(at).roll(R.nextFloat() * TAU).color(0xD8C08A).alpha(0.7F).size(0.2F, 0.45F).easeOut().life(4).spawn();
        for (int i = 0; i < count(4, 3, p); i++) {
            Fx.of(Fx.SMOKE).solid().bright().at(at.subtract(f.scale(0.3)).add(jitter(0.2)))
                    .vel(f.scale(f(0.04F, 0.09F)).add(jitter(0.03))).color(0xB8A47E).alpha(0.7F).size(0.2F, 0.55F)
                    .life(14 + R.nextInt(8)).spin(f(-0.08F, 0.08F)).key().spawn();
        }
        for (int i = 0; i < count(5, 5, p); i++) {
            Fx.of(Fx.SPARK).at(at.subtract(f.scale(0.4))).vel(norm(f.add(jitter(0.5)), f).scale(f(0.2F, 0.35F))).streak(1.2F)
                    .color(0xFFE6A8).alpha(0.85F).size(0.025F).life(7).gravity(0.5F).drag(0.88F).spawn();
        }
    }

    /** Chains break: metal shards fly, a shockwave spreads from the feet, sparks shoot out. */
    static void chains(Vec3 at, int c, float p) {
        for (int i = 0; i < count(5, 5, p); i++) {
            Fx.of(Fx.SHARD).solid().at(at.add(jitter(0.3))).vel(dir().scale(f(0.25F, 0.45F)).add(0.0, 0.15, 0.0))
                    .color(i % 3 == 0 ? mix(c, 0xC9CED8, 0.5F) : 0xC9CED8).spin(f(-0.5F, 0.5F)).size(f(0.06F, 0.1F))
                    .life(20 + R.nextInt(10)).gravity(0.8F).drag(0.95F).physics().key().spawn();
        }
        Fx.of(Fx.SHOCK).at(at.add(0.0, -0.9, 0.0)).plane(UP).color(c).alpha(0.7F).size(0.3F, 1.3F + 0.6F * p).easeOut()
                .life(9).key().spawn();
        for (int i = 0; i < count(4, 4, p); i++) {
            Vec3 v = flat(dir()).scale(0.4);
            Fx.of(Fx.SPARK).at(at).vel(v).streak(1.4F).color(light(c, 0.5F)).size(0.035F).life(6).drag(0.82F).spawn();
        }
        Fx.of(Fx.STAR).at(at).color(0xFFFFFF).size(0.4F, 0.0F).life(4).key().spawn();
    }

    /** A ring of light knocks against someone, with a flash. */
    static void objection(Vec3 at, Vec3 dir, int c, float p) {
        Vec3 f = norm(dir, new Vec3(0, 0, 1));
        int gold = light(c, 0.5F);
        Fx.of(Fx.SHOCK).at(at).plane(f).color(gold).alpha(0.75F).size(0.15F, 0.65F + 0.15F * p).easeOut().life(8).key().spawn();
        Fx.of(Fx.RING).at(at.add(f.scale(0.2))).plane(f).color(gold).alpha(0.5F).size(0.1F, 0.6F).easeOut().life(8).delay(2).spawn();
        Fx.of(Fx.STAR).at(at).color(0xFFFFFF).size(0.35F, 0.0F).life(5).key().spawn();
        Fx.of(Fx.IMPACT).at(at).roll(R.nextFloat() * TAU).color(c).alpha(0.7F).size(0.2F, 0.45F).easeOut().life(5).spawn();
    }

    /** A ring of authority sweeps out over the ground. dir.x is how far it reaches. */
    static void halt(Vec3 at, Vec3 dir, int c, float p) {
        float radius = (float) Math.max(2.0, dir.x);
        Vec3 ground = at.add(0.0, 0.05, 0.0);
        Fx.of(Fx.RING).at(ground).plane(UP).color(light(c, 0.3F)).alpha(0.75F).size(0.5F, radius).easeOut().life(12).key().spawn();
        Fx.of(Fx.RING).at(ground).plane(UP).color(c).alpha(0.4F).size(0.5F, radius * 0.85F).easeOut().life(12).delay(3).spawn();
        Fx.of(Fx.SHOCK).at(ground).plane(UP).color(c).alpha(0.35F).size(0.2F, radius * 0.6F).easeOut().life(8).spawn();
        Fx.of(Fx.STAR).at(at.add(0.0, 1.2, 0.0)).color(0xFFFFFF).size(0.35F, 0.0F).life(5).key().spawn();
    }

    /** Fury flares off a body: a red burst at the chest, streaks and embers rising, hot rings at the feet. */
    static void rage(Vec3 at, int c, float p) {
        int hot = mix(c, 0xFF3A20, 0.72F);
        Vec3 chest = at.add(0.0, 1.0, 0.0);
        Fx.of(Fx.IMPACT).at(chest).roll(R.nextFloat() * TAU).color(light(hot, 0.15F)).alpha(0.9F).size(0.3F, 0.8F + 0.2F * p)
                .easeOut().life(7).key().spawn();
        Fx.of(Fx.STAR).at(chest).color(light(hot, 0.6F)).size(0.4F, 0.0F).life(4).key().spawn();
        Fx.of(Fx.GLOW).at(chest).color(hot).alpha(0.6F).size(1.1F).life(14).spawn();
        for (int i = 0; i < count(7, 6, p); i++) {
            double a = R.nextDouble() * Math.PI * 2;
            Fx.of(Fx.SPARK).at(at.add(Math.cos(a) * 0.45, R.nextDouble() * 1.4, Math.sin(a) * 0.45))
                    .vel(Math.cos(a) * 0.03, f(0.2F, 0.38F), Math.sin(a) * 0.03).streak(1.6F).thin(0.2F)
                    .color(light(hot, 0.3F)).fadeTo(hot).size(0.05F).life(9 + R.nextInt(5)).drag(0.9F).delay(R.nextInt(4))
                    .key().spawn();
        }
        for (int i = 0; i < count(4, 4, p); i++) { // embers drifting up after the flare
            Fx.of(Fx.GLOW).at(at.add(f(-0.5F, 0.5F), f(0.2F, 1.4F), f(-0.5F, 0.5F))).vel(0.0, f(0.02F, 0.05F), 0.0)
                    .color(light(hot, 0.2F)).alpha(0.8F).size(0.08F).life(16 + R.nextInt(8)).delay(2 + R.nextInt(6)).spawn();
        }
        Fx.of(Fx.SHOCK).at(at.add(0.0, 0.05, 0.0)).plane(UP).color(hot).alpha(0.7F).size(0.2F, 1.0F + 0.3F * p)
                .easeOut().life(9).key().spawn();
        Fx.of(Fx.RING).at(at.add(0.0, 0.05, 0.0)).plane(UP).color(light(hot, 0.2F)).alpha(0.5F).size(0.2F, 1.3F + 0.3F * p)
                .easeOut().life(10).delay(3).spawn();
    }

    /** A blow into the ground: shockwave rings across it, dust rolling out, stones thrown up. */
    static void smash(Vec3 at, Vec3 dir, int c, float p) {
        float radius = (float) Math.max(1.5, dir.x);
        Vec3 ground = at.add(0.0, 0.06, 0.0);
        Fx.of(Fx.SHOCK).at(ground).plane(UP).color(light(c, 0.3F)).alpha(0.8F).size(0.3F, radius).easeOut().life(8).key().spawn();
        Fx.of(Fx.RING).at(ground).plane(UP).color(c).alpha(0.6F).size(0.3F, radius * 0.8F).easeOut().life(10).delay(2).spawn();
        Fx.of(Fx.STAR).at(at.add(0.0, 0.3, 0.0)).color(0xFFFFFF).size(0.45F, 0.0F).life(4).key().spawn();
        for (int i = 0; i < count(8, 6, p); i++) {
            double a = R.nextDouble() * Math.PI * 2;
            double r = R.nextDouble() * radius * 0.7;
            Fx.of(Fx.SMOKE).solid().at(at.add(Math.cos(a) * r, 0.1, Math.sin(a) * r))
                    .vel(Math.cos(a) * 0.08, f(0.02F, 0.06F), Math.sin(a) * 0.08).color(0x9C8E7A).alpha(0.65F)
                    .size(0.25F, 0.6F).life(14 + R.nextInt(8)).drag(0.88F).spin(f(-0.1F, 0.1F)).key().spawn();
        }
        for (int i = 0; i < count(5, 5, p); i++) {
            double a = R.nextDouble() * Math.PI * 2;
            Fx.of(Fx.SHARD).solid().at(at.add(0.0, 0.2, 0.0)).vel(Math.cos(a) * f(0.1F, 0.2F), f(0.25F, 0.45F), Math.sin(a) * f(0.1F, 0.2F))
                    .color(0x6E6658).size(0.08F).life(16).gravity(1.0F).physics().spin(f(-0.4F, 0.4F)).spawn();
        }
    }

    /** A shaft of light rising from the feet. */
    static void pillar(Vec3 at, int c, float p) {
        for (int i = 0; i < count(4, 3, p); i++) {
            Fx.of(Fx.SPARK).at(at.add(f(-0.35F, 0.35F), R.nextDouble() * 0.3, f(-0.35F, 0.35F))).vel(0.0, f(0.25F, 0.45F), 0.0)
                    .streak(1.4F).thin(0.18F).color(light(c, 0.4F)).size(0.05F).life(8).drag(0.9F).key().spawn();
        }
        Fx.of(Fx.GLOW).at(at.add(0.0, 0.2, 0.0)).color(c).alpha(0.4F).size(0.5F).life(8).spawn();
        Fx.of(Fx.RING).at(at.add(0.0, 0.05, 0.0)).plane(UP).color(c).alpha(0.55F).size(0.1F, 0.5F).easeOut().life(8).spawn();
    }

    /** A potion takes hold: a column of light, a large turning circle, rings, a flash above the head. */
    static void awaken(Vec3 at, int c, float p) {
        Vec3 ground = at.add(0.0, 0.06, 0.0);
        Fx.of(Fx.GLYPH).at(ground).plane(UP).turn(R.nextFloat() * TAU, 0.04F).color(light(c, 0.25F)).alpha(0.85F)
                .size(0.4F, 1.1F + 0.4F * p).easeOut().life(36).fadeIn(4).fadeOutFrom(0.55F).key().spawn();
        Fx.of(Fx.RING).at(ground).plane(UP).color(c).alpha(0.7F).size(0.3F, 2.2F).easeOut().life(14).key().spawn();
        Fx.of(Fx.SHOCK).at(ground).plane(UP).color(light(c, 0.3F)).alpha(0.5F).size(0.3F, 1.8F).easeOut().life(14).delay(6).spawn();
        for (int i = 0; i < count(8, 8, p); i++) {
            double a = R.nextDouble() * Math.PI * 2;
            Fx.of(Fx.SPARK).at(at.add(Math.cos(a) * 0.7, 0.0, Math.sin(a) * 0.7)).vel(0.0, f(0.3F, 0.55F), 0.0).streak(1.6F)
                    .thin(0.18F).color(light(c, 0.35F)).size(0.05F).life(10 + R.nextInt(6)).drag(0.92F).delay(R.nextInt(8))
                    .key().spawn();
        }
        for (int i = 0; i < count(6, 4, p); i++) {
            Fx.of(Fx.MOTE).at(at.add(f(-0.8F, 0.8F), R.nextDouble() * 0.5, f(-0.8F, 0.8F))).vel(0.0, f(0.02F, 0.05F), 0.0)
                    .color(light(c, 0.5F)).size(0.06F, 0.02F).life(30).delay(R.nextInt(10)).spawn();
        }
        Fx.of(Fx.STAR).at(at.add(0.0, 2.2, 0.0)).color(0xFFFFFF).size(0.6F, 0.0F).life(8).delay(4).key().spawn();
        Fx.of(Fx.GLOW).at(at.add(0.0, 1.0, 0.0)).color(c).alpha(0.45F).size(1.2F).life(16).spawn();
    }

    /** Consumed: black smoke bursts, dark red wisps and sparks, a dark red shockwave. */
    static void lost(Vec3 at, float p) {
        for (int i = 0; i < 14; i++) {
            Fx fx = Fx.of(Fx.SMOKE).solid().at(at.add(jitter(0.4))).vel(dir().scale(f(0.08F, 0.18F))).color(0x07060A)
                    .alpha(0.85F).size(0.3F, f(0.6F, 0.9F)).life(24 + R.nextInt(16)).spin(f(-0.05F, 0.05F));
            if (i < 5) {
                fx.key();
            }
            fx.spawn();
        }
        for (int i = 0; i < 8; i++) {
            Fx.of(Fx.WISP).at(at).vel(dir().scale(0.15)).color(0x9A1424).alpha(0.8F).size(0.15F, 0.05F).life(20).drag(0.92F).spawn();
        }
        for (int i = 0; i < 10; i++) {
            Fx.of(Fx.SPARK).at(at).vel(dir().scale(f(0.3F, 0.5F))).streak(1.4F).color(0xFF3A3A).size(0.04F).life(8)
                    .drag(0.85F).spawn();
        }
        Fx.of(Fx.SHOCK).at(at.add(0.0, -0.9, 0.0)).plane(UP).color(0x9A1020).alpha(0.7F).size(0.4F, 2.5F).easeOut().life(12)
                .key().spawn();
    }

    /** A finished potion: a coloured swirl rises from the flask, tinted vapour, a small ring. */
    static void brew(Vec3 at, int c, float p) {
        int n = count(6, 6, p);
        for (int i = 0; i < n; i++) {
            float a = i * 0.9F;
            Vec3 pos = at.add(Math.cos(a) * 0.3, i * 0.05, Math.sin(a) * 0.3);
            Fx.of(Fx.MOTE).at(pos).vel(-Math.sin(a) * 0.03, 0.05, Math.cos(a) * 0.03).drag(0.97F).color(light(c, R.nextFloat() * 0.5F))
                    .size(0.06F, 0.02F).life(20).delay(i / 2).key().spawn();
        }
        for (int i = 0; i < 4; i++) {
            Fx.of(Fx.SMOKE).solid().at(at.add(jitter(0.15))).vel(0.0, f(0.02F, 0.04F), 0.0).color(light(c, 0.4F)).alpha(0.6F)
                    .size(0.15F, 0.4F).life(30).spin(f(-0.04F, 0.04F)).fadeIn(4).spawn();
        }
        Fx.of(Fx.GLOW).at(at).color(c).alpha(0.5F).size(0.5F).life(10).spawn();
        Fx.of(Fx.RING).at(at).plane(UP).color(c).alpha(0.5F).size(0.1F, 0.6F).easeOut().life(10).spawn();
        if (p >= 1.1F) {
            for (int i = 0; i < 4; i++) {
                Fx.of(Fx.STAR).at(at.add(jitter(0.5)).add(0.0, 0.4, 0.0)).color(0xFFF4C8).size(0.12F, 0.0F).life(10)
                        .delay(R.nextInt(10)).spawn();
            }
        }
    }

    /** A ruined brew: black smoke and broken glass. */
    static void brewRuin(Vec3 at) {
        for (int i = 0; i < 8; i++) {
            Fx.of(Fx.SMOKE).solid().at(at.add(jitter(0.2))).vel(0.0, f(0.02F, 0.05F), 0.0).color(0x141216).alpha(0.8F)
                    .size(0.2F, 0.6F).life(30).spin(f(-0.05F, 0.05F)).key().spawn();
        }
        for (int i = 0; i < 6; i++) {
            Fx.of(Fx.SHARD).solid().at(at).vel(dir().scale(0.2).add(0.0, 0.15, 0.0)).color(0xCFEAF5).spin(f(-0.5F, 0.5F))
                    .size(0.06F).life(20).gravity(0.8F).physics().spawn();
        }
        Fx.of(Fx.IMPACT).at(at).roll(R.nextFloat() * TAU).color(0xC8504A).alpha(0.8F).size(0.2F, 0.45F).easeOut().life(5).key().spawn();
        Fx.of(Fx.GLOW).at(at).color(0x8A2420).alpha(0.5F).size(0.5F).life(6).spawn();
    }

    /** A muzzle flash: a star, a short cone of fire, sparks and a wisp of gun smoke. */
    static void muzzle(Vec3 at, Vec3 dir) {
        Vec3 f = norm(dir, new Vec3(0, 0, 1));
        Fx.of(Fx.STAR).at(at).roll(R.nextFloat() * TAU).color(0xFFE2A0).size(0.28F, 0.12F).life(2).key().spawn();
        Fx.of(Fx.GLOW).at(at).color(0xFFA040).alpha(0.6F).size(0.45F).life(2).key().spawn();
        Fx.of(Fx.SPARK).at(at.add(f.scale(0.25))).streakAlong(f, 0.35F).size(0.3F).color(0xFFE6B0).alpha(0.9F).life(2).key().spawn();
        for (int i = 0; i < 4; i++) {
            Fx.of(Fx.SPARK).at(at).vel(norm(f.add(jitter(0.25)), f).scale(f(0.4F, 0.8F))).streak(1.2F).size(0.025F)
                    .color(0xFFD890).life(3 + R.nextInt(2)).drag(0.8F).spawn();
        }
        for (int i = 0; i < 2; i++) {
            Fx.of(Fx.SMOKE).solid().at(at.add(f.scale(0.2))).vel(f.scale(0.03).add(0.0, 0.01, 0.0)).color(0xBDB8B0).alpha(0.45F)
                    .size(0.08F, 0.3F).life(18).spin(f(-0.05F, 0.05F)).spawn();
        }
    }

    /** A bullet's tracer: thin streaks along its path, gone in a blink. */
    static void tracer(Vec3 from, Vec3 dir, int c) {
        double dist = dir.length();
        if (dist < 0.5) {
            return;
        }
        Vec3 f = dir.scale(1.0 / dist);
        for (double d = 1.5; d < dist; d += 3.0) {
            Fx.of(Fx.SPARK).at(from.add(f.scale(d))).streakAlong(f, 0.07F).size(1.6F).color(c).alpha(0.85F).life(3)
                    .delay((int) (d / 30.0)).fadeOutFrom(0.05F).key().spawn();
        }
    }

    /** A bullet strikes a surface: sparks fly back, a small flash, a puff of dust. */
    static void bulletHit(Vec3 at, Vec3 dir, int c) {
        Vec3 back = norm(dir, UP).reverse();
        for (int i = 0; i < 5; i++) {
            Fx.of(Fx.SPARK).at(at).vel(norm(back.add(jitter(0.6)), back).scale(f(0.15F, 0.35F))).streak(1.3F).size(0.025F)
                    .color(c).life(5 + R.nextInt(4)).gravity(0.7F).drag(0.85F).spawn();
        }
        Fx.of(Fx.STAR).at(at).color(light(c, 0.5F)).size(0.16F, 0.0F).life(3).key().spawn();
        Fx.of(Fx.SMOKE).solid().at(at).vel(back.scale(0.02)).color(0xA8A29A).alpha(0.5F).size(0.08F, 0.22F).life(12).spawn();
    }

    /** Someone arrives: motes rise round them from a soft ring. */
    static void arrival(Vec3 at, int c, float p) {
        for (int i = 0; i < 12; i++) {
            double a = R.nextDouble() * Math.PI * 2;
            Fx.of(Fx.MOTE).at(at.add(Math.cos(a) * 0.6, R.nextDouble() * 0.4, Math.sin(a) * 0.6)).vel(0.0, f(0.04F, 0.08F), 0.0)
                    .color(light(c, 0.4F)).size(0.06F, 0.02F).life(26).delay(R.nextInt(10)).key().spawn();
        }
        Fx.of(Fx.RING).at(at.add(0.0, 0.05, 0.0)).plane(UP).color(c).alpha(0.55F).size(0.3F, 1.2F).easeOut().life(16).spawn();
        Fx.of(Fx.GLOW).at(at.add(0.0, 1.0, 0.0)).color(c).alpha(0.3F).size(0.9F).life(12).spawn();
    }

    // ------------------------------------------------------------------ effects only this client sees

    /** A wisp drifting up from a strong spirit, seen in Spirit Vision. */
    public static void auraWisp(Vec3 at, float red, float green, float blue, float strength) {
        int c = (int) (red * 255) << 16 | (int) (green * 255) << 8 | (int) (blue * 255);
        Fx.of(Fx.MOTE).at(at).vel(0.0, f(0.02F, 0.04F), 0.0).color(light(c, 0.2F)).alpha(0.85F)
                .size(0.05F + strength * 0.008F, 0.015F).life(20 + R.nextInt(10)).drag(0.97F).spawn();
    }

    /** The climax of a potion vision: a burst of light, or of black smoke for a dark one. */
    public static void potionClimax(Player player, boolean dark) {
        Vec3 at = player.position().add(0.0, 1.0, 0.0);
        if (dark) {
            lost(at, 1.0F);
            return;
        }
        for (int i = 0; i < 24; i++) {
            Fx.of(Fx.SPARK).at(at).vel(flat(dir()).scale(f(0.2F, 0.4F)).add(0.0, f(-0.05F, 0.15F), 0.0)).streak(1.5F)
                    .color(0xFFF2D0).size(0.04F).life(10).drag(0.88F).key().spawn();
        }
        Fx.of(Fx.SHOCK).at(player.position().add(0.0, 0.05, 0.0)).plane(UP).color(0xFFE6B0).alpha(0.7F).size(0.3F, 2.5F)
                .easeOut().life(14).key().spawn();
        Fx.of(Fx.STAR).at(at).color(0xFFFFFF).size(0.8F, 0.0F).life(8).key().spawn();
    }
}
