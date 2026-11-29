package com.coldcoffee.chickensand.mixin;

import com.coldcoffee.chickensand.FedBlockHolder;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes pick block (middle mouse) on a chicken return a chicken spawn egg
 * carrying both chromosomes in its {@code entity_data} component.
 *
 * <p>26.3 handles entity pick block server-side: the client only sends
 * {@code ServerboundPickItemFromEntityPacket}, then the server calls
 * {@link Mob#getPickResult()} and gives that stack to the player. Injecting here
 * therefore works on a dedicated server too.
 */
@Mixin(Mob.class)
public abstract class MobMixin {

	@Inject(method = "getPickResult", at = @At("RETURN"), cancellable = true)
	private void chickensand$copyGenesToSpawnEgg(CallbackInfoReturnable<ItemStack> cir) {
		if (!((Object) this instanceof Chicken chicken)) {
			return;
		}

		FedBlockHolder holder = (FedBlockHolder) (Object) chicken;
		ItemStack alleleA = holder.chickensand$getAllele(0);
		ItemStack alleleB = holder.chickensand$getAllele(1);
		if (alleleA.isEmpty() && alleleB.isEmpty()) {
			return;
		}

		ItemStack pick = cir.getReturnValue();
		if (pick == null || pick.isEmpty()) {
			return;
		}

		CompoundTag entityData = new CompoundTag();
		chickensand$putAllele(entityData, "ChickenSandGeneA", alleleA);
		chickensand$putAllele(entityData, "ChickenSandGeneB", alleleB);
		if (entityData.isEmpty()) {
			return;
		}

		ItemStack copy = pick.copy();
		EntityType<?> type = chicken.getType();
		copy.set(DataComponents.ENTITY_DATA, TypedEntityData.of(type, entityData));
		cir.setReturnValue(copy);
	}

	@Unique
	private static void chickensand$putAllele(CompoundTag tag, String key, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}

		Tag encoded = ItemStack.CODEC.encodeStart(NbtOps.INSTANCE, stack.copyWithCount(1))
				.result()
				.orElse(null);
		if (encoded != null) {
			tag.put(key, encoded);
		}
	}
}
