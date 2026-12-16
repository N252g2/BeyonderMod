package io.github.n252g2.beyonder.client.vfx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Builds one {@link VfxParticle}: {@code Fx.of(Fx.GLOW).at(p).color(c).size(0.2F, 0.6F).life(10).spawn()}.
 * Pieces glow (additive, full bright) unless made {@link #solid()}. Sizes are half-widths in blocks.
 * Pieces not marked {@link #key()} thin out with the player's particle setting.
 */
public final class Fx {
    /** The sprite families, filled in when the particle providers are registered. */
    static SpriteSet GLOW, CORE, SPARK, STAR, MOTE, PLUS, RING, SHOCK, SLASH, IMPACT, GLYPH, DOOR, EYE, NOTE,
            SMOKE, FLAME, WISP, LEAF, PETAL, SHARD, CARD, PAPER, MIST, EMBER;

    enum Shape { BILLBOARD, STREAK, PLANE }

    final SpriteSet sprites;
    Shape shape = Shape.BILLBOARD;
    double x, y, z;
    double vx, vy, vz;
    float r = 1, g = 1, b = 1, r2 = 1, g2 = 1, b2 = 1;
    float alpha = 1.0F;
    float sizeFrom = 0.1F, sizeTo = 0.1F;
    boolean easeOut;
    int life = 10;
    int delay;
    int fadeIn;
    float fadeOutFrom = 0.4F;
    float gravity;
    float drag = 0.9F;
    boolean physics;
    float roll, spin;
    float stretch = 2.5F;
    float width = 0.25F;
    Vector3f axis;
    Vector3f right, up;
    float planeAngle, planeSpin;
    boolean animate;
    boolean additive = true;
    boolean lit;
    boolean key;

    private Fx(SpriteSet sprites) {
        this.sprites = sprites;
    }

    public static Fx of(SpriteSet sprites) {
        return new Fx(sprites);
    }

    public Fx at(Vec3 p) {
        x = p.x;
        y = p.y;
        z = p.z;
        return this;
    }

    public Fx vel(Vec3 v) {
        vx = v.x;
        vy = v.y;
        vz = v.z;
        return this;
    }

    public Fx vel(double x, double y, double z) {
        vx = x;
        vy = y;
        vz = z;
        return this;
    }

    /** RGB, 0xRRGGBB. */
    public Fx color(int rgb) {
        r = r2 = (rgb >> 16 & 255) / 255.0F;
        g = g2 = (rgb >> 8 & 255) / 255.0F;
        b = b2 = (rgb & 255) / 255.0F;
        return this;
    }

    /** Shifts towards this colour over the piece's life. */
    public Fx fadeTo(int rgb) {
        r2 = (rgb >> 16 & 255) / 255.0F;
        g2 = (rgb >> 8 & 255) / 255.0F;
        b2 = (rgb & 255) / 255.0F;
        return this;
    }

    public Fx alpha(float a) {
        alpha = a;
        return this;
    }

    public Fx size(float s) {
        sizeFrom = sizeTo = s;
        return this;
    }

    public Fx size(float from, float to) {
        sizeFrom = from;
        sizeTo = to;
        return this;
    }

    /** Grows fast, then slows (for rings and flashes). */
    public Fx easeOut() {
        easeOut = true;
        return this;
    }

    public Fx life(int ticks) {
        life = Math.max(1, ticks);
        return this;
    }

    /** Appears this many ticks late. */
    public Fx delay(int ticks) {
        delay = Math.max(0, ticks);
        return this;
    }

    public Fx fadeIn(int ticks) {
        fadeIn = ticks;
        return this;
    }

    /** Where in its life (0..1) it starts to fade. */
    public Fx fadeOutFrom(float t) {
        fadeOutFrom = Math.min(0.99F, t);
        return this;
    }

    public Fx gravity(float g) {
        gravity = g;
        return this;
    }

    /** Speed kept each tick (1 = no drag). */
    public Fx drag(float d) {
        drag = d;
        return this;
    }

    /** Collides with blocks. */
    public Fx physics() {
        physics = true;
        return this;
    }

    public Fx roll(float radians) {
        roll = radians;
        return this;
    }

    public Fx spin(float radiansPerTick) {
        spin = radiansPerTick;
        return this;
    }

    /** Stretched along its flight: half-length = size + speed x stretch. */
    public Fx streak(float stretch) {
        shape = Shape.STREAK;
        this.stretch = stretch;
        return this;
    }

    /** Stretched along a fixed axis, half-length = size, half-width = size x width. */
    public Fx streakAlong(Vec3 dir, float width) {
        shape = Shape.STREAK;
        axis = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
        this.width = width;
        return this;
    }

    public Fx thin(float width) {
        this.width = width;
        return this;
    }

    /** Lies flat facing along a normal (a ring on the ground: up). */
    public Fx plane(Vec3 normal) {
        Vec3 n = normal.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : normal.normalize();
        Vec3 ref = Math.abs(n.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(0, 0, 1);
        Vec3 rgt = ref.cross(n).normalize();
        Vec3 upv = n.cross(rgt).normalize();
        return plane(rgt, upv);
    }

    /** Lies in a plane: the sprite's right along {@code right}, its top along {@code up}. */
    public Fx plane(Vec3 right, Vec3 up) {
        shape = Shape.PLANE;
        this.right = new Vector3f((float) right.x, (float) right.y, (float) right.z);
        this.up = new Vector3f((float) up.x, (float) up.y, (float) up.z);
        return this;
    }

    public Fx turn(float radians, float perTick) {
        planeAngle = radians;
        planeSpin = perTick;
        return this;
    }

    /** Plays the sprite family's frames over its life (flames, smoke). */
    public Fx animate() {
        animate = true;
        return this;
    }

    /** Drawn as it is (smoke, paper, leaves), not as light, and lit by the world around it. */
    public Fx solid() {
        additive = false;
        lit = true;
        return this;
    }

    /** Shows at full brightness even in the dark (a solid piece that should always read: cards, paper). */
    public Fx bright() {
        lit = false;
        return this;
    }

    /** Takes the world's light (a card in the dark is dark). */
    public Fx lit() {
        lit = true;
        return this;
    }

    /** Always drawn, whatever the particle setting. */
    public Fx key() {
        key = true;
        return this;
    }

    public void spawn() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || sprites == null) {
            return;
        }
        ParticleStatus setting = mc.options.particles().get();
        if (!key && (setting == ParticleStatus.MINIMAL
                || setting == ParticleStatus.DECREASED && mc.level.random.nextBoolean())) {
            return;
        }
        mc.particleEngine.add(new VfxParticle(mc.level, this));
    }
}
