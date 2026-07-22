package com.ericsson.cosmeticarmor;

import com.ericsson.cosmeticarmor.wardrobe.CosmeticEquipmentService;
import com.ericsson.cosmeticarmor.wardrobe.WardrobeState;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.List;

public final class WardrobeLifecycleGameTest implements CustomTestMethodInvoker {
	@GameTest
	public void inactiveWardrobePassesEquipmentThrough(GameTestHelper test) {
		ItemStack real = new ItemStack(Items.DIAMOND_HELMET);
		List<Pair<EquipmentSlot, ItemStack>> equipment = List.of(Pair.of(EquipmentSlot.HEAD, real));
		List<Pair<EquipmentSlot, ItemStack>> result = CosmeticEquipmentService.rewrite(
			equipment, new WardrobeState());
		if (result != equipment || result.getFirst().getSecond() != real) {
			throw new AssertionError("inactive wardrobe changed equipment");
		}
		test.succeed();
	}

	@GameTest
	public void turningOffWardrobeRestoresCanonicalState(GameTestHelper test) {
		WardrobeState state = new WardrobeState(List.of(new WardrobeState.WardrobeSet(
			ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY)), 0).turnOff();
		if (state.hasActiveSet()) {
			throw new AssertionError("wardrobe remained active after turn off");
		}
		test.succeed();
	}

	@Override
	public void invokeTestMethod(GameTestHelper test, Method method) throws ReflectiveOperationException {
		method.invoke(this, test);
	}
}
