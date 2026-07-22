package com.ericsson.cosmeticarmor.wardrobe;

import com.mojang.datafixers.util.Pair;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class CosmeticEquipmentService {
	private static final List<EquipmentSlot> PLAYER_EQUIPMENT = List.of(
		EquipmentSlot.MAINHAND,
		EquipmentSlot.OFFHAND,
		EquipmentSlot.FEET,
		EquipmentSlot.LEGS,
		EquipmentSlot.CHEST,
		EquipmentSlot.HEAD
	);

	private CosmeticEquipmentService() {
	}

	public static List<Pair<EquipmentSlot, ItemStack>> rewrite(
			List<Pair<EquipmentSlot, ItemStack>> equipment, WardrobeState state) {
		if (!state.hasActiveSet()) {
			return equipment;
		}

		List<Pair<EquipmentSlot, ItemStack>> rewritten = new ArrayList<>(equipment.size());
		for (Pair<EquipmentSlot, ItemStack> pair : equipment) {
			EquipmentSlot slot = pair.getFirst();
			ItemStack cosmetic = state.cosmetic(slot);
			if (cosmetic == null || cosmetic.isEmpty() && !state.isHidden(slot)) {
				rewritten.add(pair);
			} else {
				rewritten.add(Pair.of(slot, state.isHidden(slot) ? ItemStack.EMPTY : cosmetic.copy()));
			}
		}
		return List.copyOf(rewritten);
	}

	public static void refresh(ServerPlayer target) {
		for (ServerPlayer viewer : PlayerLookup.tracking(target)) {
			if (viewer != target) {
				refresh(target, viewer);
			}
		}
		refresh(target, target);
	}

	public static void refresh(ServerPlayer target, ServerPlayer viewer) {
		if (viewer != target && !target.broadcastToPlayer(viewer)) {
			return;
		}
		WardrobeState state = WardrobeService.get(target);
		List<Pair<EquipmentSlot, ItemStack>> equipment = PLAYER_EQUIPMENT.stream()
			.map(slot -> Pair.of(slot, target.getItemBySlot(slot).copy()))
			.toList();
		List<Pair<EquipmentSlot, ItemStack>> visual = rewrite(equipment, state);
		viewer.connection.send(new ClientboundSetEquipmentPacket(target.getId(), visual));
	}
}
