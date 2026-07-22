package com.ericsson.cosmeticarmor.wardrobe;

import com.ericsson.cosmeticarmor.CosmeticArmor;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public final class WardrobeAttachment {
	public static final AttachmentType<WardrobeState> TYPE = AttachmentRegistry.create(
		CosmeticArmor.id("wardrobe"), builder -> {
			builder.persistent(WardrobeState.CODEC)
				.initializer(WardrobeState::new)
				.copyOnDeath();
		}
	);

	private WardrobeAttachment() {
	}
}
