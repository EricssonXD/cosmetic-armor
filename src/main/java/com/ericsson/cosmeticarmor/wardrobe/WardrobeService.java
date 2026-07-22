package com.ericsson.cosmeticarmor.wardrobe;

import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class WardrobeService {
	private WardrobeService() {
	}

	public static WardrobeState get(ServerPlayer player) {
		return ((AttachmentTarget) player).getAttachedOrCreate(WardrobeAttachment.TYPE);
	}

	public static boolean capture(ServerPlayer player, int index) {
		if (!WardrobeState.validIndex(index)) {
			return false;
		}
		WardrobeState.WardrobeSet previous = get(player).get(index);
		WardrobeState.WardrobeSet set = new WardrobeState.WardrobeSet(
			player.getItemBySlot(EquipmentSlot.HEAD),
			player.getItemBySlot(EquipmentSlot.CHEST),
			player.getItemBySlot(EquipmentSlot.LEGS),
			player.getItemBySlot(EquipmentSlot.FEET),
			previous.hiddenMask());
		if (!set.isValid()) {
			return false;
		}
		set(player, get(player).withSet(index, set));
		return true;
	}

	public static boolean select(ServerPlayer player, int index) {
		if (!WardrobeState.validIndex(index)) {
			return false;
		}
		set(player, get(player).select(index));
		return true;
	}

	public static boolean clear(ServerPlayer player, int index) {
		if (!WardrobeState.validIndex(index)) {
			return false;
		}
		set(player, get(player).clearSet(index));
		return true;
	}

	public static boolean toggleHidden(ServerPlayer player, EquipmentSlot slot) {
		if (slot == null || !slot.isArmor()) {
			return false;
		}
		WardrobeState state = get(player);
		if (!state.hasActiveSet()) {
			return false;
		}
		set(player, state.withSet(state.activeSet(), state.get(state.activeSet()).toggleHidden(slot)));
		return true;
	}

	public static void off(ServerPlayer player) {
		set(player, get(player).turnOff());
	}

	private static void set(ServerPlayer player, WardrobeState state) {
		((AttachmentTarget) player).setAttached(WardrobeAttachment.TYPE, state);
		CosmeticEquipmentService.refresh(player);
	}
}
