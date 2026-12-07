package io.github.n252g2.beyonder;

import com.mojang.logging.LogUtils;
import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.content.BeyonderTab;
import io.github.n252g2.beyonder.content.CityBlocks;
import io.github.n252g2.beyonder.content.TingenBlocks;
import io.github.n252g2.beyonder.core.BeyonderAttachments;
import io.github.n252g2.beyonder.core.BeyonderConfig;
import io.github.n252g2.beyonder.core.EquipmentRules;
import io.github.n252g2.beyonder.net.BeyonderNetwork;
import io.github.n252g2.beyonder.pathway.seer.SeerPathway;
import io.github.n252g2.beyonder.server.BeyonderLoot;
import io.github.n252g2.beyonder.server.BeyonderServerEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/**
 * Common entry point: the registers and everything that exists on both the client and the server.
 * Content is declared in the {@code content} package, the Beyonder rules in {@code core}, each
 * pathway's powers in {@code pathway}. Client-only visuals start in
 * {@link io.github.n252g2.beyonder.client.BeyonderClient}. See docs/ARCHITECTURE.md.
 */
@Mod(Beyonder.MODID)
public class Beyonder {
    public static final String MODID = "beyonder";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public Beyonder(IEventBus modBus, ModContainer container) {
        // content: load the classes so their entries join the registers, then hand the registers over
        TingenBlocks.init();
        CityBlocks.init();
        BeyonderItems.init();
        BeyonderTab.init();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        BeyonderAttachments.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, BeyonderConfig.SPEC);

        // rules and powers
        SeerPathway.init();
        EquipmentRules.registerEvents();
        BeyonderServerEvents.register();
        BeyonderLoot.register();
        modBus.addListener(BeyonderNetwork::register);
        LOGGER.info("Beyonder loaded. The fog settles over Tingen.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
