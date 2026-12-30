package com.vacuumchest.screen;

import com.vacuumchest.VacuumChestMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public class ModScreenHandlers {
    public static final MenuType<VacuumChestScreenHandler> VACUUM_CHEST =
            new MenuType<>(VacuumChestScreenHandler::new, FeatureFlags.VANILLA_SET);

    public static void register() {
        Registry.register(BuiltInRegistries.MENU, VacuumChestMod.id("vacuum_chest"), VACUUM_CHEST);
    }
}
