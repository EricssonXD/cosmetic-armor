package com.ericsson.cosmeticarmor;

import com.ericsson.cosmeticarmor.wardrobe.WardrobeState;
import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.List;

public final class WardrobeIntegrityGameTest implements CustomTestMethodInvoker {
	@GameTest
	public void repeatedStateChangesDoNotMutatePhysicalCopies(GameTestHelper test) {
		ItemStack physical = new ItemStack(Items.DIAMOND_HELMET);
		WardrobeState.WardrobeSet set = new WardrobeState.WardrobeSet(
			physical, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		WardrobeState state = new WardrobeState(List.of(set), 0);
		physical.setCount(2);
		WardrobeState cleared = state.clearSet(0).turnOff();
		if (state.get(0).head().getCount() != 1 || cleared.hasActiveSet() || !cleared.get(0).head().isEmpty()) {
			throw new AssertionError("wardrobe state mutation changed the wrong copy");
		}
		test.succeed();
	}

	@GameTest
	public void stateCodecRoundTrips(GameTestHelper test) {
		WardrobeState state = new WardrobeState(List.of(new WardrobeState.WardrobeSet(
			new ItemStack(Items.LEATHER_HELMET), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, 15)), 0);
		var ops = RegistryOps.create(NbtOps.INSTANCE, test.getLevel().registryAccess());
		Tag encoded = WardrobeState.CODEC.encodeStart(ops, state).getOrThrow();
		WardrobeState decoded = WardrobeState.CODEC.parse(ops, encoded).getOrThrow();
		if (decoded.activeSet() != 0 || decoded.get(0).head().getItem() != Items.LEATHER_HELMET
			|| decoded.get(0).hiddenMask() != 15) {
			throw new AssertionError("wardrobe state did not round-trip");
		}
		test.succeed();
	}

	@GameTest
	public void invalidActiveIndexFallsBackToOff(GameTestHelper test) {
		WardrobeState state = new WardrobeState(List.of(), 99);
		if (state.activeSet() != WardrobeState.NO_ACTIVE_SET) {
			throw new AssertionError("invalid active wardrobe index was retained");
		}
		test.succeed();
	}

	@Override
	public void invokeTestMethod(GameTestHelper test, Method method) throws ReflectiveOperationException {
		method.invoke(this, test);
	}
}
