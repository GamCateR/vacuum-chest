package com.vacuumchest.network;

import com.vacuumchest.VacuumChestMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RemoteStopPayload() implements CustomPacketPayload {
    public static final Type<RemoteStopPayload> TYPE = new Type<>(VacuumChestMod.id("remote_stop"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RemoteStopPayload> CODEC = StreamCodec.unit(new RemoteStopPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
