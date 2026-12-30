package com.vacuumchest.network;
import com.vacuumchest.VacuumChestMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
public record RequestFilterSyncPayload(BlockPos pos) implements CustomPacketPayload {
 public static final Type<RequestFilterSyncPayload> TYPE = new Type<>(VacuumChestMod.id("request_filter_sync"));
 public static final StreamCodec<RegistryFriendlyByteBuf, RequestFilterSyncPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, RequestFilterSyncPayload::pos, RequestFilterSyncPayload::new);
 public Type<? extends CustomPacketPayload> type(){ return TYPE; }
}
