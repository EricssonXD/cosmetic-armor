package com.ericsson.cosmeticarmor.wardrobe;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

public final class WardrobeMenu extends ChestMenu {
	private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(
		EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	public WardrobeMenu(int id, Inventory inventory, Player owner) {
		super(MenuType.GENERIC_9x3, id, inventory, new SimpleContainer(27), 3);
		refresh(owner instanceof ServerPlayer serverPlayer ? WardrobeService.get(serverPlayer) : new WardrobeState());
	}

	public void refresh(ServerPlayer owner) {
		refresh(WardrobeService.get(owner));
	}

	private void refresh(WardrobeState state) {
		SimpleContainer container = (SimpleContainer) getContainer();
		for (int i = 0; i < WardrobeState.SET_COUNT; i++) {
			container.setItem(i, button(i, state));
		}
		for (int i = 0; i < ARMOR_SLOTS.size(); i++) {
			container.setItem(18 + i, visibilityControl(ARMOR_SLOTS.get(i), state));
		}
		container.setItem(22, control(Items.NETHER_STAR, "Active set: "
			+ (state.hasActiveSet() ? state.activeSet() + 1 : "off")));
		container.setItem(23, control(Items.BARRIER, "Turn cosmetics off"));
		container.setItem(24, control(Items.BOOK, "Save with /wardrobe save <1-18>"));
		for (int i = 25; i < 27; i++) {
			container.setItem(i, control(Items.GLASS_PANE, " "));
		}
		broadcastFullState();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canDragTo(Slot slot) {
		return false;
	}

	@Override
	public void removed(Player player) {
		// Display-only stacks must never be dropped into the world.
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput input, Player player) {
		if (!(player instanceof ServerPlayer serverPlayer)
			|| serverPlayer.containerMenu != this
			|| input != ContainerInput.PICKUP || button != 0) {
			return;
		}
		if (slotId >= 0 && slotId < WardrobeState.SET_COUNT) {
			WardrobeService.select(serverPlayer, slotId);
			serverPlayer.sendSystemMessage(Component.literal("Wardrobe set " + (slotId + 1) + " equipped."));
			refresh(serverPlayer);
		} else if (slotId >= 18 && slotId < 22) {
			EquipmentSlot slot = ARMOR_SLOTS.get(slotId - 18);
			if (!WardrobeService.toggleHidden(serverPlayer, slot)) {
				serverPlayer.sendSystemMessage(Component.translatable("cosmetic_armor.visibility.select_set"));
				return;
			}
			boolean hidden = WardrobeService.get(serverPlayer).isHidden(slot);
			serverPlayer.sendSystemMessage(Component.translatable(
				"cosmetic_armor.visibility.changed", piece(slot), status(hidden)));
			refresh(serverPlayer);
		} else if (slotId == 23) {
			WardrobeService.off(serverPlayer);
			serverPlayer.sendSystemMessage(Component.literal("Cosmetic armor turned off."));
			refresh(serverPlayer);
		}
	}

	private static ItemStack button(int index, WardrobeState state) {
		WardrobeState.WardrobeSet set = state.get(index);
		ItemStack icon = set.head().isEmpty() ? Items.LEATHER_HELMET.getDefaultInstance() : set.head();
		icon.set(DataComponents.CUSTOM_NAME, Component.literal("Wardrobe set " + (index + 1)));
		List<Component> lore = new ArrayList<>();
		lore.add(Component.literal(state.activeSet() == index ? "Active" : "Inactive")
			.withStyle(state.activeSet() == index ? ChatFormatting.GREEN : ChatFormatting.GRAY));
		lore.add(Component.literal(set.head().isEmpty() ? "Head: empty" : "Head: saved"));
		lore.add(Component.literal(set.chest().isEmpty() ? "Chest: empty" : "Chest: saved"));
		lore.add(Component.literal(set.legs().isEmpty() ? "Legs: empty" : "Legs: saved"));
		lore.add(Component.literal(set.feet().isEmpty() ? "Feet: empty" : "Feet: saved"));
		icon.set(DataComponents.LORE, new ItemLore(lore));
		return icon;
	}

	private static ItemStack visibilityControl(EquipmentSlot slot, WardrobeState state) {
		boolean active = state.hasActiveSet();
		boolean hidden = state.isHidden(slot);
		ItemStack cosmetic = active ? state.cosmetic(slot) : ItemStack.EMPTY;
		ItemStack stack = (active ? (hidden ? Items.STAINED_GLASS_PANE.red() : Items.STAINED_GLASS_PANE.lime())
			: Items.STAINED_GLASS_PANE.gray()).getDefaultInstance();
		stack.set(DataComponents.CUSTOM_NAME, Component.translatable(
			active ? "cosmetic_armor.visibility.name" : "cosmetic_armor.visibility.disabled_name",
			piece(slot), status(hidden)));
		List<Component> lore = new ArrayList<>();
		if (!active) {
			lore.add(Component.translatable("cosmetic_armor.visibility.select_set"));
		} else {
			lore.add(Component.translatable("cosmetic_armor.visibility.source",
				Component.translatable(cosmetic.isEmpty()
					? "cosmetic_armor.visibility.source.fallback"
					: "cosmetic_armor.visibility.source.saved")));
			lore.add(Component.translatable(hidden
				? "cosmetic_armor.visibility.hidden_lore"
				: "cosmetic_armor.visibility.shown_lore"));
		}
		stack.set(DataComponents.LORE, new ItemLore(lore));
		return stack;
	}

	private static Component piece(EquipmentSlot slot) {
		return Component.translatable("cosmetic_armor.piece." + switch (slot) {
			case HEAD -> "head";
			case CHEST -> "chest";
			case LEGS -> "legs";
			case FEET -> "feet";
			default -> "unknown";
		});
	}

	private static Component status(boolean hidden) {
		return Component.translatable(hidden ? "cosmetic_armor.visibility.hidden" : "cosmetic_armor.visibility.shown");
	}

	private static ItemStack control(net.minecraft.world.item.Item item, String text) {
		ItemStack stack = item.getDefaultInstance();
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(text));
		return stack;
	}
}
