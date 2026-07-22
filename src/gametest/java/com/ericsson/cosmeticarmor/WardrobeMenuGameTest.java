package com.ericsson.cosmeticarmor;

import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import com.ericsson.cosmeticarmor.wardrobe.WardrobeMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

public final class WardrobeMenuGameTest implements CustomTestMethodInvoker {
	@GameTest
	public void wardrobeUsesVanillaThreeRowChest(GameTestHelper test) {
		Player player = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		WardrobeMenu menu = new WardrobeMenu(1, player.getInventory(), player);
		if (menu.getType() != MenuType.GENERIC_9x3
			|| menu.getContainer().getContainerSize() != 27
			|| menu.getContainer().getItem(0).isEmpty()
			|| menu.getContainer().getItem(17).isEmpty()) {
			throw new AssertionError("wardrobe did not use a populated generic 9x3 chest");
		}
		for (int slot = 18; slot < 22; slot++) {
			if (!menu.getContainer().getItem(slot).getHoverName().getString().contains("Select a set first")) {
				throw new AssertionError("inactive visibility control was not disabled");
			}
		}
		if (!menu.quickMoveStack(player, 0).isEmpty() || menu.canDragTo(menu.getSlot(0))) {
			throw new AssertionError("wardrobe display slots allowed item transfer");
		}
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		menu.removed(player);
		test.succeed();
	}

	@GameTest
	public void displayStacksAreNotPhysicalItems(GameTestHelper test) {
		SimpleContainer container = new SimpleContainer(27);
		container.setItem(0, new ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
		container.removeItemNoUpdate(0);
		if (!container.isEmpty()) {
			throw new AssertionError("display container retained an item after removal");
		}
		test.succeed();
	}

	@Override
	public void invokeTestMethod(GameTestHelper test, Method method) throws ReflectiveOperationException {
		method.invoke(this, test);
	}
}
