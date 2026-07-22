package com.ericsson.cosmeticarmor.mixin;

import com.ericsson.cosmeticarmor.wardrobe.CosmeticEquipmentService;
import com.ericsson.cosmeticarmor.wardrobe.WardrobeService;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class EquipmentPacketMixin {
	@ModifyArg(
		method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V"),
		index = 0)
	private Packet<?> cosmeticArmor$rewriteEquipment(Packet<?> packet) {
		if (!((Object) this instanceof ServerGamePacketListenerImpl connection)
			|| !(packet instanceof ClientboundSetEquipmentPacket equipment)) {
			return packet;
		}

		ServerPlayer viewer = connection.getPlayer();
		Entity entity = ((ServerLevel) viewer.level()).getEntity(equipment.getEntity());
		if (!(entity instanceof ServerPlayer target)) {
			return packet;
		}

		return new ClientboundSetEquipmentPacket(
			equipment.getEntity(),
			CosmeticEquipmentService.rewrite(equipment.getSlots(), WardrobeService.get(target)));
	}
}
