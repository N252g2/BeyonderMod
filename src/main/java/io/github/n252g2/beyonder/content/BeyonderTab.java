package io.github.n252g2.beyonder.content;

import io.github.n252g2.beyonder.Beyonder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The Beyonder creative tab: Tingen's blocks, then the city set, then every item. */
public final class BeyonderTab {
    private BeyonderTab() {}

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = Beyonder.TABS.register("beyonder", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.beyonder"))
            .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
            .icon(() -> TingenBlocks.GAS_LAMP_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                TingenBlocks.tabItems().forEach(item -> output.accept(item.get()));
                CityBlocks.tabItems().forEach(item -> output.accept(item.get()));
                BeyonderItems.tabItems().forEach(item -> output.accept(item.get()));
            })
            .build());

    /** Loads this class so the tab joins the register before it fires. */
    public static void init() {}
}
