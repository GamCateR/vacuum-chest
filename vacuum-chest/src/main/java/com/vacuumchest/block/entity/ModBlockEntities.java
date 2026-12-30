package com.vacuumchest.block.entity;

import com.vacuumchest.VacuumChestMod;
import com.vacuumchest.block.ModBlocks;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {
    public static final BlockEntityType<VacuumChestBlockEntity> VACUUM_CHEST =
            FabricBlockEntityTypeBuilder.create(VacuumChestBlockEntity::new, ModBlocks.VACUUM_CHEST).build();

    public static void register() {
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, VacuumChestMod.id("vacuum_chest"), VACUUM_CHEST);
    }
}
