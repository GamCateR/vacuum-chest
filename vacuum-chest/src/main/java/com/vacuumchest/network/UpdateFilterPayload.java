package com.vacuumchest.network;
import com.vacuumchest.VacuumChestMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record UpdateFilterPayload(BlockPos pos, ResourceLocation blockId, boolean excluded) implements CustomPacketPayload {
 public static final Type<UpdateFilterPayload> TYPE = new Type<>(VacuumChestMod.id("update_filter"));
 public static final StreamCodec<RegistryFriendlyByteBuf, UpdateFilterPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, UpdateFilterPayload::pos, ResourceLocation.STREAM_CODEC, UpdateFilterPayload::blockId, ByteBufCodecs.BOOL, UpdateFilterPayload::excluded, UpdateFilterPayload::new);
 public Type<? extends CustomPacketPayload> type(){ return TYPE; }
}
