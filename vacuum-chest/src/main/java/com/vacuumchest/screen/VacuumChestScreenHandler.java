package com.vacuumchest.screen;

import com.vacuumchest.block.entity.VacuumChestBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class VacuumChestScreenHandler extends AbstractContainerMenu {
    private final Container inventory;
    private final ContainerData data;
    private final BlockPos pos; // позиция сундука

    // Client constructor
    public VacuumChestScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(VacuumChestBlockEntity.SIZE),
                new SimpleContainerData(VacuumChestBlockEntity.DATA_SIZE), BlockPos.ZERO);
    }

    // Server constructor
    public VacuumChestScreenHandler(int syncId, Inventory playerInventory, Container inventory,
                                    ContainerData data, BlockPos pos) {
        super(ModScreenHandlers.VACUUM_CHEST, syncId);
        if (inventory.getContainerSize() != VacuumChestBlockEntity.SIZE) {
            throw new IllegalArgumentException("Vacuum chest menu inventory must have 27 slots");
        }
        checkContainerDataCount(data, VacuumChestBlockEntity.DATA_SIZE);
        this.inventory = inventory;
        this.data = data;
        this.pos = pos;
        inventory.startOpen(playerInventory.player);

        int chestRows = inventory.getContainerSize() / 9;
        for (int row = 0; row < chestRows; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9, 8 + col * 18, 18 + row * 18));
            }
        }

        int playerInventoryY = 18 + chestRows * 18 + 14;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, playerInventoryY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, playerInventoryY + 58));
        }

        this.addDataSlots(data);
    }


    public BlockPos getPos() {
        // На клиенте координаты приходят через ContainerData при открытии меню.
        return new BlockPos(this.data.get(VacuumChestBlockEntity.DATA_POS_X),
                this.data.get(VacuumChestBlockEntity.DATA_POS_Y),
                this.data.get(VacuumChestBlockEntity.DATA_POS_Z));
    }

    public int getRadius() {
        return this.data.get(VacuumChestBlockEntity.DATA_RADIUS);
    }

    public boolean isActive() {
        return this.data.get(VacuumChestBlockEntity.DATA_ACTIVE) != 0;
    }

    public void setActive(boolean active) {
        this.data.set(VacuumChestBlockEntity.DATA_ACTIVE, active ? 1 : 0);
    }

    public void setRadius(int radius) {
        this.data.set(VacuumChestBlockEntity.DATA_RADIUS,
                Math.max(VacuumChestBlockEntity.MIN_RADIUS,
                        Math.min(VacuumChestBlockEntity.MAX_RADIUS, radius)));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            newStack = original.copy();
            // Slot order: 0-26 = chest, 27-53 = player inventory and hotbar.
            final int chestStart = 0;
            final int chestEnd = this.inventory.getContainerSize();
            final int playerStart = chestEnd;
            final int playerEnd = this.slots.size();

            if (index >= chestStart && index < chestEnd) {
                // Chest -> player inventory (main inventory and hotbar).
                if (!this.moveItemStackTo(original, playerStart, playerEnd, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= playerStart && index < playerEnd) {
                // Player inventory -> chest.
                if (!this.moveItemStackTo(original, chestStart, chestEnd, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }

            if (original.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return newStack;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.inventory.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.inventory.stopOpen(player);
    }
}