package io.github.n252g2.beyonder.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.n252g2.beyonder.Beyonder;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The land this player has seen, drawn as a top-down map like a paper one: every loaded chunk near the
 * player is read (the top block's map colour, shaded by height like vanilla maps, eased towards the
 * colour of old paper) a few chunks a tick, into 128-block regions kept as textures. Saved per server
 * (or singleplayer world) and dimension under beyonder-maps/ in the game folder, so it fills in over
 * time. The Tab menu's map draws it outside the city (where the inked plan takes over).
 */
public final class ExploredMap {
    public static final int REGION = 128;
    private static final int CHUNKS_PER_TICK = 6;
    private static final long SAVE_EVERY_MS = 60_000L;
    private static final Map<Long, Region> REGIONS = new HashMap<>();
    private static String key;
    private static int scan;
    private static long lastSave = System.currentTimeMillis();

    public static final class Region {
        final int rx, rz;
        final NativeImage image;
        final DynamicTexture texture;
        public final ResourceLocation id;
        boolean dirty, stale = true;

        Region(int rx, int rz, NativeImage image) {
            this.rx = rx;
            this.rz = rz;
            this.image = image;
            this.texture = new DynamicTexture(image);
            this.id = Beyonder.id("explored/" + Integer.toHexString(System.identityHashCode(this)));
            Minecraft.getInstance().getTextureManager().register(id, texture);
        }

        /** Sends new pixels to the graphics card before drawing. */
        public void prepare() {
            if (stale) {
                texture.upload();
                // clamp at the edges: repeating would bleed the far (often unexplored) edge in as a dark seam
                com.mojang.blaze3d.platform.GlStateManager._texParameter(3553, 10242, 33071); // TEXTURE_WRAP_S: CLAMP_TO_EDGE
                com.mojang.blaze3d.platform.GlStateManager._texParameter(3553, 10243, 33071); // TEXTURE_WRAP_T
                stale = false;
            }
        }
    }

    private ExploredMap() {
    }

    private static long pack(int rx, int rz) {
        return ((long) rx << 32) | (rz & 0xFFFFFFFFL);
    }

    /** Which server or world and which dimension the map is for, as a folder path. */
    private static String currentKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        String world;
        if (mc.getSingleplayerServer() != null) {
            world = "sp_" + mc.getSingleplayerServer().getWorldData().getLevelName();
        } else if (mc.getCurrentServer() != null) {
            world = "mp_" + mc.getCurrentServer().ip;
        } else {
            world = "unknown";
        }
        world = world.replaceAll("[^A-Za-z0-9._-]", "_");
        String dim = mc.level.dimension().location().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        return world + "/" + dim;
    }

    private static Path folder() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("beyonder-maps").resolve(key);
    }

    /** The region holding a block, loading it from disk (or starting it blank) the first time. */
    public static Region region(int rx, int rz, boolean create) {
        Region r = REGIONS.get(pack(rx, rz));
        if (r != null || key == null) {
            return r;
        }
        Path file = folder().resolve("r_" + rx + "_" + rz + ".png");
        NativeImage image = null;
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                image = NativeImage.read(in);
            } catch (IOException e) {
                Beyonder.LOGGER.debug("Could not read map region {}", file, e);
            }
        }
        if (image == null) {
            if (!create) {
                return null;
            }
            image = new NativeImage(REGION, REGION, true);
        }
        r = new Region(rx, rz, image);
        REGIONS.put(pack(rx, rz), r);
        return r;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        String k = currentKey();
        if (!k.equals(key)) { // another world or dimension: put the last one away
            save();
            drop();
            key = k;
        }
        int radius = Math.max(2, mc.options.getEffectiveRenderDistance());
        int side = radius * 2 + 1;
        ChunkPos at = mc.player.chunkPosition();
        for (int n = 0; n < CHUNKS_PER_TICK; n++) {
            scan = (scan + 1) % (side * side);
            int cx = at.x - radius + scan % side, cz = at.z - radius + scan / side;
            LevelChunk chunk = (LevelChunk) mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (chunk != null && !chunk.isEmpty()) {
                sample(chunk);
            }
        }
        if (System.currentTimeMillis() - lastSave > SAVE_EVERY_MS) {
            save();
        }
    }

    private static final int PAPER_R = 233, PAPER_G = 220, PAPER_B = 188;

    private static void sample(LevelChunk chunk) {
        int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
        Region r = region(Math.floorDiv(bx, REGION), Math.floorDiv(bz, REGION), true);
        int ox = Math.floorMod(bx, REGION), oz = Math.floorMod(bz, REGION);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        var level = Minecraft.getInstance().level;
        for (int x = 0; x < 16; x++) {
            int above = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, 0);
            for (int z = 0; z < 16; z++) {
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (y <= level.getMinBuildHeight()) {
                    continue;
                }
                pos.set(bx + x, y, bz + z);
                BlockState state = chunk.getBlockState(pos);
                MapColor.Brightness light;
                int colour;
                if (state.getFluidState().is(FluidTags.WATER)) {
                    int depth = 0;
                    while (depth < 12 && chunk.getBlockState(pos.move(0, -1, 0)).getFluidState().is(FluidTags.WATER)) {
                        depth++;
                    }
                    light = depth > 6 ? MapColor.Brightness.LOW : depth > 2 ? MapColor.Brightness.NORMAL : MapColor.Brightness.HIGH;
                    colour = MapColor.WATER.calculateRGBColor(light);
                } else {
                    MapColor mc = state.getMapColor(chunk, pos);
                    if (mc == MapColor.NONE) {
                        continue;
                    }
                    light = y > above ? MapColor.Brightness.HIGH : y < above ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                    colour = mc.calculateRGBColor(light);
                }
                above = y;
                // ABGR: ease the colour towards old paper, so the explored land sits with the inked plan
                int cr = colour & 0xFF, cg = (colour >> 8) & 0xFF, cb = (colour >> 16) & 0xFF;
                cr = (cr * 62 + PAPER_R * 38) / 100;
                cg = (cg * 62 + PAPER_G * 38) / 100;
                cb = (cb * 62 + PAPER_B * 38) / 100;
                int abgr = 0xFF000000 | (cb << 16) | (cg << 8) | cr;
                if (r.image.getPixelRGBA(ox + x, oz + z) != abgr) {
                    r.image.setPixelRGBA(ox + x, oz + z, abgr);
                    r.dirty = true;
                    r.stale = true;
                }
            }
        }
    }

    /** Writes the regions that changed to disk. */
    public static void save() {
        lastSave = System.currentTimeMillis();
        if (key == null) {
            return;
        }
        for (Region r : REGIONS.values()) {
            if (!r.dirty) {
                continue;
            }
            try {
                Path file = folder().resolve("r_" + r.rx + "_" + r.rz + ".png");
                Files.createDirectories(file.getParent());
                r.image.writeToFile(file);
                r.dirty = false;
            } catch (IOException e) {
                Beyonder.LOGGER.debug("Could not save map region", e);
            }
        }
    }

    private static void drop() {
        for (Region r : REGIONS.values()) {
            Minecraft.getInstance().getTextureManager().release(r.id);
        }
        REGIONS.clear();
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        save();
        drop();
        key = null;
    }
}
