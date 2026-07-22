package com.ericsson.cosmeticarmor.wardrobe;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

public final class WardrobeCommands {
	private WardrobeCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, selection) -> dispatcher.register(
			Commands.literal("wardrobe")
				.executes(context -> open(context.getSource().getPlayerOrException()))
				.then(Commands.literal("save")
					.then(Commands.argument("slot", IntegerArgumentType.integer(1, WardrobeState.SET_COUNT))
						.executes(context -> save(context.getSource().getPlayerOrException(),
							IntegerArgumentType.getInteger(context, "slot") - 1))))
				.then(Commands.literal("clear")
					.then(Commands.argument("slot", IntegerArgumentType.integer(1, WardrobeState.SET_COUNT))
						.executes(context -> clear(context.getSource().getPlayerOrException(),
							IntegerArgumentType.getInteger(context, "slot") - 1))))
				.then(Commands.literal("off")
					.executes(context -> off(context.getSource().getPlayerOrException())))));
	}

	private static int open(ServerPlayer player) {
		player.openMenu(new SimpleMenuProvider(
			(id, inventory, ignored) -> new WardrobeMenu(id, inventory, player),
			Component.literal("Cosmetic Wardrobe")));
		return 1;
	}

	private static int save(ServerPlayer player, int slot) {
		if (!WardrobeService.capture(player, slot)) {
			player.sendSystemMessage(Component.literal("That armor set is invalid for this wardrobe slot."));
			return 0;
		}
		refreshMenu(player);
		player.sendSystemMessage(Component.literal("Wardrobe set " + (slot + 1) + " saved."));
		return 1;
	}

	private static int clear(ServerPlayer player, int slot) {
		WardrobeService.clear(player, slot);
		refreshMenu(player);
		player.sendSystemMessage(Component.literal("Wardrobe set " + (slot + 1) + " cleared."));
		return 1;
	}

	private static int off(ServerPlayer player) {
		WardrobeService.off(player);
		refreshMenu(player);
		player.sendSystemMessage(Component.literal("Cosmetic armor turned off."));
		return 1;
	}

	private static void refreshMenu(ServerPlayer player) {
		if (player.containerMenu instanceof WardrobeMenu menu) {
			menu.refresh(player);
		}
	}
}
