package io.github.n252g2.beyonder.client.menu;

import com.mojang.math.Axis;
import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.client.MenuTheme;
import io.github.n252g2.beyonder.client.map.CityPlan;
import io.github.n252g2.beyonder.client.map.ExploredMap;
import io.github.n252g2.beyonder.net.CityInfoPayload;
import io.github.n252g2.beyonder.net.ClientInbox;
import io.github.n252g2.beyonder.net.SocialSnapshotPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

/**
 * The map: inside the city, its inked plan with the streets, rivers, districts and landmarks lettered
 * on; outside, the land you have seen (ExploredMap), the same paper colours. You are the red arrow, your
 * party the blue diamonds. Drag to look around, scroll to zoom (names appear as you come closer),
 * "Centre" follows you again.
 */
public final class MapPage extends MenuPage {
    private static float zoom = 1.0F;
    private static boolean follow = true, labels = true;
    private static double cx, cz;
    private boolean dragging;

    @Override
    public Component title() {
        return Component.translatable("screen.beyonder.menu.map");
    }

    @Override
    public boolean social() {
        return false;
    }

    @Override
    public void init() {
        Font font = MenuStyle.font();
        Component centre = Component.translatable("screen.beyonder.menu.map.centre");
        Component names = Component.translatable(labels ? "screen.beyonder.menu.map.names_on" : "screen.beyonder.menu.map.names_off");
        int namesW = Math.max(font.width(MenuStyle.menu(Component.translatable("screen.beyonder.menu.map.names_on"))),
                font.width(MenuStyle.menu(Component.translatable("screen.beyonder.menu.map.names_off")))) + 16;
        int centreW = font.width(MenuStyle.menu(centre)) + 16;
        int by = y + h - 18;
        int bx = x + w - namesW;
        screen.button(names, bx, by, namesW, () -> {
            labels = !labels;
            screen.rebuild();
        });
        bx -= 4 + 18;
        screen.button(Component.literal("+"), bx, by, 18, () -> zoomBy(1.5F, x + w / 2.0, y + (h - 22) / 2.0));
        bx -= 2 + 18;
        screen.button(Component.literal("−"), bx, by, 18, () -> zoomBy(1 / 1.5F, x + w / 2.0, y + (h - 22) / 2.0));
        bx -= 4 + centreW;
        screen.button(centre, bx, by, centreW, () -> follow = true);
    }

    private void zoomBy(float f, double mx, double my) {
        float before = zoom;
        zoom = Mth.clamp(zoom * f, 0.125F, 8.0F);
        // keep the point under the cursor where it is
        double wx = cx + (mx - (x + w / 2.0)) / before, wz = cz + (my - (y + (h - 22) / 2.0)) / before;
        cx = wx - (mx - (x + w / 2.0)) / zoom;
        cz = wz - (my - (y + (h - 22) / 2.0)) / zoom;
        if (f != 1.0F && (mx != x + w / 2.0 || my != y + (h - 22) / 2.0)) {
            follow = false;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (mc.player == null) {
            return;
        }
        int mh = h - 22; // the map, above the buttons
        if (follow) {
            cx = mc.player.getX();
            cz = mc.player.getZ();
        }
        g.fill(x, y, x + w, y + mh, 0xFF1A1418);
        g.enableScissor(x, y, x + w, y + mh);
        float ox = x + w / 2.0F, oy = y + mh / 2.0F;
        double halfW = w / 2.0 / zoom, halfH = mh / 2.0 / zoom;
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0.0F);
        g.pose().scale(zoom, zoom, 1.0F);
        g.pose().translate((float) -cx, (float) -cz, 0.0F);
        // the land seen so far
        int r0x = Math.floorDiv((int) Math.floor(cx - halfW), ExploredMap.REGION), r1x = Math.floorDiv((int) Math.ceil(cx + halfW), ExploredMap.REGION);
        int r0z = Math.floorDiv((int) Math.floor(cz - halfH), ExploredMap.REGION), r1z = Math.floorDiv((int) Math.ceil(cz + halfH), ExploredMap.REGION);
        for (int rx = r0x; rx <= r1x; rx++) {
            for (int rz = r0z; rz <= r1z; rz++) {
                ExploredMap.Region region = ExploredMap.region(rx, rz, false);
                if (region != null) {
                    region.prepare();
                    g.blit(region.id, rx * ExploredMap.REGION, rz * ExploredMap.REGION, 0, 0, ExploredMap.REGION, ExploredMap.REGION,
                            ExploredMap.REGION, ExploredMap.REGION);
                }
            }
        }
        // the city's inked plan over it
        CityInfoPayload city = ClientInbox.city();
        CityPlan plan = city == null || !overworld() ? null : CityPlan.of(city.city());
        if (plan != null) {
            g.blit(plan.texture, city.originX(), city.originZ(), 0, 0, plan.width, plan.depth, plan.width, plan.depth);
            g.fill(city.originX() - 1, city.originZ() - 1, city.originX() + plan.width + 1, city.originZ(), 0xFF3A2C1C);
            g.fill(city.originX() - 1, city.originZ() + plan.depth, city.originX() + plan.width + 1, city.originZ() + plan.depth + 1, 0xFF3A2C1C);
        }
        g.pose().popPose();
        if (plan != null && labels) {
            names(g, plan, city, ox, oy);
        }
        markers(g, ox, oy);
        g.disableScissor();
        // the frame, a north mark, the scale and where the cursor points
        MenuStyle.inset(g, x, y + mh, w, 1);
        g.fill(x, y, x + w, y + 1, MenuStyle.BRASS);
        Font font = MenuStyle.font();
        g.drawString(font, MenuStyle.title(Component.literal("N")), x + w - 14, y + 4, MenuStyle.BRASS_HI, true);
        scaleBar(g, x + 6, y + mh - 10);
        if (inside(mouseX, mouseY) && mouseY < y + mh) {
            int wx = (int) Math.floor(cx + (mouseX - ox) / zoom), wz = (int) Math.floor(cz + (mouseY - oy) / zoom);
            String at = wx + ", " + wz;
            g.drawString(font, at, x + w - 6 - font.width(at), y + mh - 12, MenuStyle.PARCHMENT, true);
        }
        if (plan == null && city == null) { // a note in the top corner of the map
            var lines = font.split(Component.translatable("screen.beyonder.menu.map.no_city"), Math.min(220, w - 40));
            g.fill(x + 4, y + 4, x + 12 + lines.stream().mapToInt(font::width).max().orElse(0), y + 8 + lines.size() * 10, 0xB0120D16);
            int ny = y + 7;
            for (var line : lines) {
                g.drawString(font, line, x + 8, ny, MenuStyle.PARCHMENT, false);
                ny += 10;
            }
        }
    }

    private boolean overworld() {
        return mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD;
    }

    private void names(GuiGraphics g, CityPlan plan, CityInfoPayload city, float ox, float oy) {
        Font font = MenuStyle.font();
        for (CityPlan.Label l : plan.labels) {
            float scale;
            int colour;
            Style style = Style.EMPTY.withFont(MenuTheme.MENU_FONT);
            switch (l.kind()) {
                case "district" -> {
                    if (zoom > 2.5F) {
                        continue;
                    }
                    scale = Mth.clamp(zoom * 1.4F, 0.7F, 1.4F);
                    colour = 0xC83A2418;
                    style = Style.EMPTY.withFont(MenuTheme.TITLE_FONT);
                }
                case "river" -> {
                    if (zoom < 0.3F) {
                        continue;
                    }
                    scale = Mth.clamp(zoom * 0.8F, 0.6F, 1.2F);
                    colour = 0xFF304A58;
                    style = Style.EMPTY.withFont(Beyonder.id("title_italic"));
                }
                case "avenue" -> {
                    if (zoom < 0.8F) {
                        continue;
                    }
                    scale = Mth.clamp(zoom * 0.45F, 0.5F, 1.0F);
                    colour = 0xFF2A2018;
                }
                case "street" -> {
                    if (zoom < 1.4F) {
                        continue;
                    }
                    scale = Mth.clamp(zoom * 0.35F, 0.5F, 0.9F);
                    colour = 0xFF3A2C20;
                }
                default -> { // places
                    if (zoom < 0.6F) {
                        continue;
                    }
                    scale = Mth.clamp(zoom * 0.45F, 0.5F, 1.0F);
                    colour = 0xFF5A1C1C;
                    style = Style.EMPTY.withFont(Beyonder.id("title_italic"));
                }
            }
            float sx = ox + (float) ((city.originX() + l.x() - cx) * zoom), sy = oy + (float) ((city.originZ() + l.z() - cz) * zoom);
            if (sx < x - 200 || sx > x + w + 200 || sy < y - 200 || sy > y + h + 200) {
                continue;
            }
            Component text = Component.literal(l.text()).withStyle(style);
            int tw = font.width(text);
            g.pose().pushPose();
            g.pose().translate(sx, sy, 0.0F);
            if (l.angle() != 0) {
                g.pose().mulPose(Axis.ZP.rotationDegrees(l.angle()));
            }
            g.pose().scale(scale, scale, 1.0F);
            g.drawString(font, text, -tw / 2, -4, colour, false);
            g.pose().popPose();
        }
    }

    private void markers(GuiGraphics g, float ox, float oy) {
        Font font = MenuStyle.font();
        SocialSnapshotPayload s = ClientInbox.social();
        String dim = mc.level == null ? "" : mc.level.dimension().location().toString();
        for (SocialSnapshotPayload.Person p : s.party()) {
            if (!p.online() || !p.dimension().equals(dim) || mc.player.getUUID().equals(p.id())) {
                continue;
            }
            int sx = Math.round(ox + (float) ((p.x() + 0.5 - cx) * zoom)), sy = Math.round(oy + (float) ((p.z() + 0.5 - cz) * zoom));
            MenuStyle.diamond(g, sx, sy, 4, 0xFF101820);
            MenuStyle.diamond(g, sx, sy, 3, MenuStyle.BLUE);
            String name = p.shownName();
            g.drawString(font, name, sx - font.width(name) / 2, sy + 6, 0xFFDCE8F0, true);
        }
        // you: a red arrow pointing the way you face
        float sx = ox + (float) ((mc.player.getX() - cx) * zoom), sy = oy + (float) ((mc.player.getZ() - cz) * zoom);
        g.pose().pushPose();
        g.pose().translate(sx, sy, 0.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(mc.player.getYRot() + 180.0F));
        for (int row = 0; row < 7; row++) {
            int half = row / 2;
            g.fill(-half - 1, row - 4, half + 2, row - 3, 0xFF1A0808);
        }
        for (int row = 0; row < 6; row++) {
            int half = row / 2;
            g.fill(-half, row - 3, half + 1, row - 2, 0xFFD83030);
        }
        g.pose().popPose();
    }

    private void scaleBar(GuiGraphics g, int sx, int sy) {
        int[] steps = {1, 2, 5, 10, 20, 50, 100, 200, 500, 1000, 2000, 5000};
        int blocks = steps[steps.length - 1];
        for (int b : steps) {
            if (b * zoom >= 40) {
                blocks = b;
                break;
            }
        }
        int len = Math.round(blocks * zoom);
        g.fill(sx, sy, sx + len, sy + 2, 0xFF1A1208);
        g.fill(sx, sy - 3, sx + 1, sy + 2, 0xFF1A1208);
        g.fill(sx + len - 1, sy - 3, sx + len, sy + 2, 0xFF1A1208);
        g.drawString(MenuStyle.font(), Component.translatable("screen.beyonder.menu.map.blocks", blocks), sx + len + 4, sy - 3, MenuStyle.PARCHMENT, true);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (inside(mx, my) && my < y + h - 22) {
            dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!dragging) {
            return false;
        }
        cx -= dx / zoom;
        cz -= dy / zoom;
        follow = false;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (!inside(mx, my)) {
            return false;
        }
        float before = zoom;
        zoom = Mth.clamp(zoom * (scrollY > 0 ? 1.25F : 0.8F), 0.125F, 8.0F);
        double ox = x + w / 2.0, oy = y + (h - 22) / 2.0;
        double wx = cx + (mx - ox) / before, wz = cz + (my - oy) / before;
        if (!follow) {
            cx = wx - (mx - ox) / zoom;
            cz = wz - (my - oy) / zoom;
        }
        return true;
    }
}
