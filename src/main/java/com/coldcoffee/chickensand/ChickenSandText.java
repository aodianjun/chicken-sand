package com.coldcoffee.chickensand;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Shared display text for the "啥子" easter egg.
 */
public final class ChickenSandText {

	private ChickenSandText() {
	}

	public static Component rainbowName() {
		return Component.empty()
				.append(Component.literal("啥").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
				.append(Component.literal("子").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
	}
}
