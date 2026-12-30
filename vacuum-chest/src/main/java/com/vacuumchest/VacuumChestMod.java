package com.vacuumchest;

import com.vacuumchest.block.ModBlocks;
import com.vacuumchest.block.entity.ModBlockEntities;
import com.vacuumchest.block.entity.VacuumChestBlockEntity;
import com.vacuumchest.network.UpdateVacuumChestPayload;
import com.vacuumchest.network.RequestFilterSyncPayload;
import com.vacuumchest.network.UpdateFilterPayload;
import com.vacuumchest.network.SyncFilterPayload;
import com.vacuumchest.network.RemoteStopPayload;
import com.vacuumchest.screen.ModScreenHandlers;
import com.vacuumchest.screen.VacuumChestScreenHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VacuumChestMod implements ModInitializer {
    public static final String MOD_ID = "vacuumchest";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Vacuum Chest mod!");

        ModBlocks.register();
        ModBlockEntities.register();
        ModScreenHandlers.register();

        // Register network payload
        PayloadTypeRegistry.playC2S().register(UpdateVacuumChestPayload.TYPE, UpdateVacuumChestPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestFilterSyncPayload.TYPE, RequestFilterSyncPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UpdateFilterPayload.TYPE, UpdateFilterPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RemoteStopPayload.TYPE, RemoteStopPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncFilterPayload.TYPE, SyncFilterPayload.CODEC);

        // Handle packet on server
        ServerPlayNetworking.registerGlobalReceiver(UpdateVacuumChestPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            BlockPos pos = payload.pos();

            context.server().execute(() -> {
                // Принимаем пакет только от игрока, у которого открыт именно этот сундук.
                if (player.containerMenu instanceof VacuumChestScreenHandler menu
                        && menu.getPos().equals(pos)
                        && payload.radius() >= VacuumChestBlockEntity.MIN_RADIUS
                        && payload.radius() <= VacuumChestBlockEntity.MAX_RADIUS
                        && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5,
                        pos.getZ() + 0.5) < 64
                        && player.level().getBlockEntity(pos) instanceof VacuumChestBlockEntity be) {
                    be.setActive(payload.active());
                    be.setRadius(payload.radius());
                }
            });
        });

        // H stops the nearest active Vacuum Chest within 64 blocks, without opening its GUI.
        ServerPlayNetworking.registerGlobalReceiver(RemoteStopPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                ServerLevel level = player.serverLevel();
                BlockPos origin = player.blockPosition();
                VacuumChestBlockEntity nearest = null;
                double nearestDistance = 64.0 * 64.0;

                int centerChunkX = origin.getX() >> 4;
                int centerChunkZ = origin.getZ() >> 4;
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        LevelChunk chunk = level.getChunkSource().getChunkNow(centerChunkX + dx, centerChunkZ + dz);
                        if (chunk == null) continue;
                        for (BlockPos chestPos : chunk.getBlockEntitiesPos()) {
                            if (chunk.getBlockEntity(chestPos) instanceof VacuumChestBlockEntity be && be.isActive()) {
                                double distance = player.distanceToSqr(chestPos.getX() + 0.5,
                                        chestPos.getY() + 0.5, chestPos.getZ() + 0.5);
                                if (distance <= nearestDistance) {
                                    nearestDistance = distance;
                                    nearest = be;
                                }
                            }
                        }
                    }
                }
                if (nearest != null) nearest.setActive(false);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(RequestFilterSyncPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                if (player.containerMenu instanceof VacuumChestScreenHandler menu
                        && menu.getPos().equals(payload.pos())
                        && player.distanceToSqr(payload.pos().getX()+0.5, payload.pos().getY()+0.5, payload.pos().getZ()+0.5) < 64
                        && player.level().getBlockEntity(payload.pos()) instanceof VacuumChestBlockEntity be) {
                    ServerPlayNetworking.send(player, new SyncFilterPayload(payload.pos(), java.util.List.copyOf(be.getFilterBlocks())));
                }
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(UpdateFilterPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                if (player.containerMenu instanceof VacuumChestScreenHandler menu
                        && menu.getPos().equals(payload.pos())
                        && player.distanceToSqr(payload.pos().getX()+0.5, payload.pos().getY()+0.5, payload.pos().getZ()+0.5) < 64
                        && player.level().getBlockEntity(payload.pos()) instanceof VacuumChestBlockEntity be) {
                    if (payload.excluded()) {
                        if (be.getFilterBlocks().contains(payload.blockId()) || be.getFilterBlocks().size() < 10) be.getFilterBlocks().add(payload.blockId());
                    } else be.getFilterBlocks().remove(payload.blockId());
                    be.setChanged();
                    ServerPlayNetworking.send(player, new SyncFilterPayload(payload.pos(), java.util.List.copyOf(be.getFilterBlocks())));
                }
            });
        });

        LOGGER.info("Vacuum Chest mod loaded successfully.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}