package com.ericsson.cosmeticarmor.wardrobe;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerPlayer;

public final class WardrobeLifecycleListener {
	private WardrobeLifecycleListener() {
	}

	public static void register() {
		ServerPlayerEvents.JOIN.register(CosmeticEquipmentService::refresh);
		ServerPlayerEvents.AFTER_RESPAWN.register((newPlayer, oldPlayer, alive) ->
			CosmeticEquipmentService.refresh(newPlayer));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) ->
			CosmeticEquipmentService.refresh(player));
		EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
			if (entity instanceof ServerPlayer target) {
				CosmeticEquipmentService.refresh(target, viewer);
			}
		});
		ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
			if (entity instanceof ServerPlayer player && slot.isArmor()
				&& WardrobeService.get(player).hasActiveSet()) {
				CosmeticEquipmentService.refresh(player);
			}
		});
	}
}
