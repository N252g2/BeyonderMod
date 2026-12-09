package io.github.n252g2.beyonder.client.map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.n252g2.beyonder.Beyonder;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * A city's inked plan (tools/city/map_plan.py): the picture, one pixel per block, and the names lettered
 * over it (streets, rivers, districts, landmarks), read once from the mod's resources.
 */
public final class CityPlan {
    public record Label(String text, int x, int z, int angle, String kind) {}

    public final ResourceLocation texture;
    public final int width, depth;
    public final List<Label> labels;

    private CityPlan(ResourceLocation texture, int width, int depth, List<Label> labels) {
        this.texture = texture;
        this.width = width;
        this.depth = depth;
        this.labels = labels;
    }

    private static CityPlan cached;
    private static String cachedName;

    /** The plan of a city by name, or null if the mod has none for it. */
    public static CityPlan of(String city) {
        if (city.equals(cachedName)) {
            return cached;
        }
        cachedName = city;
        cached = null;
        ResourceLocation json = Beyonder.id("map/" + city + ".json");
        var resource = Minecraft.getInstance().getResourceManager().getResource(json);
        if (resource.isEmpty()) {
            return null;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            List<Label> labels = new ArrayList<>();
            JsonArray arr = root.getAsJsonArray("labels");
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                labels.add(new Label(o.get("t").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("a").getAsInt(),
                        o.get("k").getAsString()));
            }
            cached = new CityPlan(Beyonder.id("textures/gui/map/" + city + ".png"), root.get("width").getAsInt(),
                    root.get("depth").getAsInt(), List.copyOf(labels));
        } catch (Exception e) {
            Beyonder.LOGGER.warn("Could not read the plan of {}", city, e);
        }
        return cached;
    }
}
