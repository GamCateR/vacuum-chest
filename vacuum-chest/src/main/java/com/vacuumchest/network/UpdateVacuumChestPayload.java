package com.vacuumchest.network;

import com.vacuumchest.VacuumChestMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record UpdateVacuumChestPayload(BlockPos pos, boolean active, int radius) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UpdateVacuumChestPayload> TYPE =
            new CustomPacketPayload.Type<>(VacuumChestMod.id("update_vacuum_chest"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateVacuumChestPayload> CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, UpdateVacuumChestPayload::pos,
                    ByteBufCodecs.BOOL, UpdateVacuumChestPayload::active,
                    ByteBufCodecs.VAR_INT, UpdateVacuumChestPayload::radius,
                    UpdateVacuumChestPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}