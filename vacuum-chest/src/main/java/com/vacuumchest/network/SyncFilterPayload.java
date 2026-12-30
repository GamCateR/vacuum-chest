package com.vacuumchest.network;
import com.vacuumchest.VacuumChestMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.List;
public record SyncFilterPayload(BlockPos pos, List<ResourceLocation> excluded) implements CustomPacketPayload {
 public static final Type<SyncFilterPayload> TYPE = new Type<>(VacuumChestMod.id("sync_filter"));
 public static final StreamCodec<RegistryFriendlyByteBuf, SyncFilterPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, SyncFilterPayload::pos, ByteBufCodecs.collection(ArrayList::new, ResourceLocation.STREAM_CODEC), SyncFilterPayload::excluded, SyncFilterPayload::new);
 public Type<? extends CustomPacketPayload> type(){ return TYPE; }
}
