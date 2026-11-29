package com.coldcoffee.chickensand.mixin;

import com.coldcoffee.chickensand.ChickenSandText;
import com.coldcoffee.chickensand.FedBlockHolder;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets players feed a gravity block to a chicken. The item is stored on the
 * chicken (see {@link ChickenMixin}) and used by its next egg lay.
 *
 * <p>Sand is exempt from the one-per-day cooldown. Three sand feeds inside a
 * 24000 tick window turn the chicken into the rainbow-named "啥子" for three
 * game days. A 啥子 chicken refuses gravity blocks but still accepts seeds so it
 * can breed with another 啥子 chicken; mixed pairs produce no offspring.
 */
@Mixin(Animal.class)
public abstract class AnimalMixin {

	@Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
	private void chickensand$feedGravityBlock(Player player, InteractionHand hand,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (!((Object) this instanceof Chicken chicken)) {
			return;
		}

		ItemStack held = player.getItemInHand(hand);
		boolean gravity = chickensand$isGravityBlock(held);
		boolean food = chicken.isFood(held);
		if (!gravity && !food) {
			return;
		}

		if (!player.level().isClientSide()) {
			ServerLevel serverLevel = (ServerLevel) player.level();
			long now = serverLevel.getOverworldClockTime();
			FedBlockHolder holder = (FedBlockHolder) (Object) chicken;

			holder.chickensand$revertCurseIfExpired(now);
			if (holder.chickensand$isCursed(now)) {
				if (holder.chickensand$isPermanent()) {
					// Permanent 啥子 chickens are sterile: no gravity blocks and
					// no seeds, so they cannot enter love.
					cir.setReturnValue(InteractionResult.PASS);
					return;
				}
				if (gravity) {
					// Temporary 啥子: refuse gravity blocks. Seeds stay usable
					// for temporary 啥子 x temporary 啥子 breeding.
					cir.setReturnValue(InteractionResult.PASS);
				}
				return;
			}

			if (!gravity) {
				// Vanilla chicken food / breeding, not a mod feed.
				return;
			}

			boolean sand = held.getItem() == Items.SAND;

			if (now < holder.chickensand$getFeedCooldownUntil()) {
				// A non-sand feed starts the daily cooldown. During it every
				// gravity-block feed is refused, including sand.
				return;
			}

			if (sand) {
				// Sand ignores the daily cooldown, but only three feeds inside
				// one in-game day (24000 ticks) trigger the easter egg.
				if (holder.chickensand$getSandFeeds() == 0
						|| now - holder.chickensand$getSandFeedWindowStart() >= 24000L) {
					holder.chickensand$setSandFeedWindowStart(now);
					holder.chickensand$setSandFeeds(0);
				}

				int feeds = holder.chickensand$getSandFeeds() + 1;
				holder.chickensand$setSandFeeds(feeds);

				if (feeds >= 3) {
					holder.chickensand$setCurseEnd(now + 3L * 24000L);
					chicken.setCustomName(ChickenSandText.rainbowName());
					chicken.setCustomNameVisible(true);
					serverLevel.sendParticles(
							ParticleTypes.WITCH,
							chicken.getX(),
							chicken.getY() + chicken.getBbHeight() * 0.5,
							chicken.getZ(),
							15, 0.5, 0.5, 0.5, 0.0
					);
				}
			} else {
				holder.chickensand$setFeedCooldownUntil(now + 24000L);
			}

			// One feeding replaces one random chromosome with the fed block.
			int slot = chicken.getRandom().nextInt(2);
			holder.chickensand$setAllele(slot, held.copyWithCount(1));

			if (!player.getAbilities().instabuild) {
				held.shrink(1);
			}

			chicken.playSound(SoundEvents.GENERIC_EAT.value(), 0.8F, 1.0F);
			serverLevel.sendParticles(
					ParticleTypes.HEART,
					chicken.getX(),
					chicken.getY() + chicken.getBbHeight() * 0.5,
					chicken.getZ(),
					7, 0.5, 0.5, 0.5, 0.0
			);
		}

		if (gravity) {
			cir.setReturnValue(InteractionResult.SUCCESS);
		}
	}

	@Inject(method = "spawnChildFromBreeding", at = @At("HEAD"), cancellable = true)
	private void chickensand$blockMixedBreeding(ServerLevel level, Animal other, CallbackInfo ci) {
		if (!((Object) this instanceof Chicken self) || !(other instanceof Chicken mate)) {
			return;
		}

		long now = level.getOverworldClockTime();
		FedBlockHolder selfHolder = (FedBlockHolder) (Object) self;
		FedBlockHolder mateHolder = (FedBlockHolder) (Object) mate;
		selfHolder.chickensand$revertCurseIfExpired(now);
		mateHolder.chickensand$revertCurseIfExpired(now);

		if (selfHolder.chickensand$isPermanent() || mateHolder.chickensand$isPermanent()) {
			// Permanent 啥子 chickens are sterile.
			self.setInLoveTime(0);
			mate.setInLoveTime(0);
			ci.cancel();
			return;
		}

		if (selfHolder.chickensand$isCursed(now) != mateHolder.chickensand$isCursed(now)) {
			// A temporary 啥子 chicken and a normal chicken cannot produce
			// offspring. Clear love so the pair stops retrying.
			self.setInLoveTime(0);
			mate.setInLoveTime(0);
			ci.cancel();
		}
	}

	/**
	 * Called with the actual child created by {@code getBreedOffspring}, so
	 * genes and the permanent-啥子 flag are written on the child, never on a
	 * parent.
	 */
	@Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
	private void chickensand$inheritGenes(ServerLevel level, Animal other, AgeableMob babyMob, CallbackInfo ci) {
		if (!((Object) this instanceof Chicken self) || !(babyMob instanceof Chicken baby)) {
			return;
		}

		FedBlockHolder selfHolder = (FedBlockHolder) (Object) self;
		FedBlockHolder mateHolder = other instanceof Chicken mate
				? (FedBlockHolder) (Object) mate
				: null;

		long now = level.getOverworldClockTime();
		selfHolder.chickensand$revertCurseIfExpired(now);
		if (mateHolder != null) {
			mateHolder.chickensand$revertCurseIfExpired(now);
		}

		if (selfHolder.chickensand$isPermanent()
				|| (mateHolder != null && mateHolder.chickensand$isPermanent())) {
			// The spawnChildFromBreeding gate already cancels these pairs.
			return;
		}

		boolean selfCursed = selfHolder.chickensand$isCursed(now);
		boolean mateCursed = mateHolder != null && mateHolder.chickensand$isCursed(now);
		if (selfCursed != mateCursed) {
			return;
		}

		ItemStack fromSelf = self.getRandom().nextBoolean()
				? selfHolder.chickensand$getAllele(0)
				: selfHolder.chickensand$getAllele(1);

		ItemStack fromMate = ItemStack.EMPTY;
		if (mateHolder != null) {
			fromMate = self.getRandom().nextBoolean()
					? mateHolder.chickensand$getAllele(0)
					: mateHolder.chickensand$getAllele(1);
		}

		FedBlockHolder babyHolder = (FedBlockHolder) (Object) baby;
		babyHolder.chickensand$setAllele(0, fromSelf);
		babyHolder.chickensand$setAllele(1, fromMate);

		if (selfCursed && mateCursed) {
			// Both parents are temporary 啥子 chickens: the child is permanent.
			babyHolder.chickensand$setPermanent(true);
			baby.setCustomName(ChickenSandText.rainbowName());
			baby.setCustomNameVisible(true);
		}
	}

	@Unique
	private static boolean chickensand$isGravityBlock(ItemStack stack) {
		if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
			return false;
		}

		Block block = blockItem.getBlock();

		// Fallable covers every 26.3 gravity block (FallingBlock, suspicious
		// sand/gravel, pointed dripstone). Solid concrete is not a gravity block,
		// but the work order names it explicitly, so accept it too.
		return block instanceof Fallable || Blocks.CONCRETE.asList().contains(block);
	}
}
