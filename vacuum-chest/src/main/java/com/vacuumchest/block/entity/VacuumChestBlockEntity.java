package com.vacuumchest.block.entity;

import com.vacuumchest.block.ModBlocks;
import com.vacuumchest.screen.VacuumChestScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.FluidTags;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class VacuumChestBlockEntity extends BaseContainerBlockEntity {
    public static final int SIZE = 27;
    public static final int MAX_RADIUS = 10;
    public static final int MIN_RADIUS = 1;

    // Data indices for syncing
    public static final int DATA_ACTIVE = 0;
    public static final int DATA_RADIUS = 1;
    public static final int DATA_POS_X = 2;
    public static final int DATA_POS_Y = 3;
    public static final int DATA_POS_Z = 4;
    public static final int DATA_SIZE = 5;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    private boolean active = false;          // по умолчанию выключен
    private int radius = 3;
    private boolean whitelistMode = false;
    private final Set<ResourceLocation> filterBlocks = new HashSet<>();

    private int tickCounter = 0;
    private static final int TICK_INTERVAL = 10;

    // Синхронизируемые данные (активность + радиус)
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ACTIVE -> active ? 1 : 0;
                case DATA_RADIUS -> radius;
                case DATA_POS_X -> worldPosition.getX();
                case DATA_POS_Y -> worldPosition.getY();
                case DATA_POS_Z -> worldPosition.getZ();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_ACTIVE -> active = value != 0;
                case DATA_RADIUS -> radius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, value));
                // Координаты нужны клиенту, чтобы отправлять настройки именно этому сундуку.
                case DATA_POS_X, DATA_POS_Y, DATA_POS_Z -> { }
            }
        }

        @Override
        public int getCount() {
            return DATA_SIZE;
        }
    };

    public VacuumChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VACUUM_CHEST, pos, state);
    }

    public ContainerData getContainerData() {
        return data;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VacuumChestBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!be.active) return;

        be.tickCounter++;
        if (be.tickCounter < TICK_INTERVAL) return;
        be.tickCounter = 0;

        be.suckBlocks(serverLevel);
    }

    private net.minecraft.world.Container getCombinedInventory() {
        return this;
    }

    private void suckBlocks(ServerLevel level) {
        BlockPos origin = this.worldPosition;
        int r = this.radius;
        int blocksProcessed = 0;
        int maxPerTick = 8;

        for (int x = -r; x <= r && blocksProcessed < maxPerTick; x++) {
            for (int y = -r; y <= r && blocksProcessed < maxPerTick; y++) {
                for (int z = -r; z <= r && blocksProcessed < maxPerTick; z++) {
                    if (x * x + y * y + z * z > r * r) continue;

                    BlockPos targetPos = origin.offset(x, y, z);
                    if (targetPos.equals(origin)) continue;

                    BlockState targetState = level.getBlockState(targetPos);
                    Block block = targetState.getBlock();

                    // Water source blocks are removed like ordinary blocks,
                    // but water itself is not inserted into the chest.
                    if (block == Blocks.WATER
                            && targetState.getFluidState().is(FluidTags.WATER)) {
                        level.setBlock(targetPos, Blocks.AIR.defaultBlockState(), 3);
                        blocksProcessed++;
                        continue;
                    }

                    if (!canSuck(block, targetState)) continue;

                    List<ItemStack> drops = Block.getDrops(targetState, level, targetPos,
                            level.getBlockEntity(targetPos), null, ItemStack.EMPTY);

                    if (drops.isEmpty()) {
                        if (!targetState.isAir() && targetState.getDestroySpeed(level, targetPos) >= 0) {
                            level.destroyBlock(targetPos, false);
                            blocksProcessed++;
                        }
                        continue;
                    }

                    boolean canInsertAny = false;
                    for (ItemStack drop : drops) {
                        if (canInsert(drop)) {
                            canInsertAny = true;
                            break;
                        }
                    }

                    if (!canInsertAny) continue;

                    level.destroyBlock(targetPos, false);
                    for (ItemStack drop : drops) {
                        insertStack(drop);
                    }
                    blocksProcessed++;
                    setChanged();
                }
            }
        }
    }

    private boolean canSuck(Block block, BlockState state) {
        if (state.isAir() || block == Blocks.BEDROCK || block == Blocks.BARRIER
                || block == Blocks.COMMAND_BLOCK || block == Blocks.STRUCTURE_BLOCK
                || block == Blocks.JIGSAW || state.getDestroySpeed(null, null) < 0) {
            return false;
        }
        if (block == ModBlocks.VACUUM_CHEST) return false;

        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id == null) return false;

        if (whitelistMode) {
            return filterBlocks.contains(id);
        } else {
            return !filterBlocks.contains(id);
        }
    }

    private boolean canInsert(ItemStack stack) {
        if (stack.isEmpty()) return false;
        net.minecraft.world.Container storage = getCombinedInventory();
        for (int i = 0; i < storage.getContainerSize(); i++) {
            ItemStack slot = storage.getItem(i);
            if (slot.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(slot, stack) && slot.getCount() < slot.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    private void insertStack(ItemStack stack) {
        if (stack.isEmpty()) return;
        net.minecraft.world.Container storage = getCombinedInventory();
        for (int i = 0; i < storage.getContainerSize(); i++) {
            ItemStack slot = storage.getItem(i);
            if (slot.isEmpty()) {
                storage.setItem(i, stack.copy());
                stack.setCount(0);
                storage.setChanged();
                return;
            }
            if (ItemStack.isSameItemSameComponents(slot, stack)) {
                int space = slot.getMaxStackSize() - slot.getCount();
                if (space > 0) {
                    int toAdd = Math.min(space, stack.getCount());
                    slot.grow(toAdd);
                    stack.shrink(toAdd);
                    storage.setChanged();
                    if (stack.isEmpty()) return;
                }
            }
        }
        if (!stack.isEmpty() && level != null) {
            Block.popResource(level, worldPosition, stack);
        }
    }

    // === Getters / Setters ===
    public boolean isActive() { return active; }
    public void setActive(boolean active) {
        this.active = active;
        setChanged();
    }
    public void toggleActive() {
        this.active = !this.active;
        setChanged();
    }

    public int getRadius() { return radius; }
    public void setRadius(int radius) {
        this.radius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, radius));
        setChanged();
    }

    public boolean isWhitelistMode() { return whitelistMode; }
    public void setWhitelistMode(boolean whitelistMode) {
        this.whitelistMode = whitelistMode;
        setChanged();
    }

    public Set<ResourceLocation> getFilterBlocks() { return filterBlocks; }

    // === Container ===
    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.vacuumchest.vacuum_chest");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int syncId, Inventory playerInventory) {
        return new VacuumChestScreenHandler(syncId, playerInventory, this, data, worldPosition);
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    // === NBT ===
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putBoolean("Active", active);
        tag.putInt("Radius", radius);
        tag.putBoolean("WhitelistMode", whitelistMode);

        ListTag filterList = new ListTag();
        for (ResourceLocation id : filterBlocks) {
            filterList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("FilterBlocks", filterList);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        this.active = tag.getBoolean("Active");
        this.radius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS,
                tag.contains("Radius") ? tag.getInt("Radius") : 3));
        this.whitelistMode = tag.getBoolean("WhitelistMode");

        filterBlocks.clear();
        if (tag.contains("FilterBlocks", Tag.TAG_LIST)) {
            ListTag filterList = tag.getList("FilterBlocks", Tag.TAG_STRING);
            for (int i = 0; i < filterList.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(filterList.getString(i));
                if (id != null) {
                    filterBlocks.add(id);
                }
            }
        }
    }
}