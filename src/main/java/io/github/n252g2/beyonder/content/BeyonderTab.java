package io.github.n252g2.beyonder.content;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.core.Characteristics;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.corrupted.Corrupted;
import io.github.n252g2.beyonder.fog.GrayFog;
import io.github.n252g2.beyonder.npc.TownsfolkSpawner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The Beyonder creative tab: Tingen's blocks, then the city set, then every item, then the Corrupted's eggs. */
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
                for (Pathway pathway : Pathway.values()) {
                    if (pathway != Pathway.NONE && pathway.playable()) {
                        output.accept(Characteristics.of(pathway, 9));
                    }
                }
                Corrupted.eggs().forEach(egg -> output.accept(egg.get()));
                output.accept(TownsfolkSpawner.EGG.get());
                output.accept(GrayFog.HIGH_CHAIR_ITEM.get());
                output.accept(GrayFog.BRONZE_TABLE_ITEM.get());
            })
            .build());

    /** Loads this class so the tab joins the register before it fires. */
    public static void init() {}
}
