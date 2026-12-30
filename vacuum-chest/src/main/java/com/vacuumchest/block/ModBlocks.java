package com.vacuumchest.block;

import com.vacuumchest.VacuumChestMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class ModBlocks {
    public static final Block VACUUM_CHEST = new VacuumChestBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5f)
                    .sound(SoundType.WOOD)
    );

    public static void register() {
        Registry.register(BuiltInRegistries.BLOCK, VacuumChestMod.id("vacuum_chest"), VACUUM_CHEST);
        Registry.register(BuiltInRegistries.ITEM, VacuumChestMod.id("vacuum_chest"),
                new BlockItem(VACUUM_CHEST, new Item.Properties()));

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(VACUUM_CHEST);
        });
    }
}
