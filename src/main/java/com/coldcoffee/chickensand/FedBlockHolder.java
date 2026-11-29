package com.coldcoffee.chickensand;

import net.minecraft.world.item.ItemStack;

/**
 * Implemented on {@code Chicken} by {@code ChickenMixin}, so the two
 * chromosomes and the feed/easter-egg state can be read and written from other
 * mixins.
 */
public interface FedBlockHolder {

	/**
	 * @param slot 0 or 1
	 * @return the allele in that slot; empty means the vanilla recessive allele
	 */
	ItemStack chickensand$getAllele(int slot);

	/**
	 * @param slot 0 or 1
	 * @param stack the dominant block allele; empty clears the slot
	 */
	void chickensand$setAllele(int slot, ItemStack stack);

	/**
	 * @return the stack the chicken should lay right now, or empty for a
	 *         vanilla egg. Two different dominant alleles are picked randomly.
	 */
	ItemStack chickensand$pickPhenotype();

	boolean chickensand$isPermanent();

	void chickensand$setPermanent(boolean permanent);

	boolean chickensand$isCursed(long gameTime);

	long chickensand$getFeedCooldownUntil();

	void chickensand$setFeedCooldownUntil(long gameTime);

	int chickensand$getSandFeeds();

	void chickensand$setSandFeeds(int count);

	long chickensand$getSandFeedWindowStart();

	void chickensand$setSandFeedWindowStart(long gameTime);

	long chickensand$getCurseEnd();

	void chickensand$setCurseEnd(long gameTime);

	void chickensand$revertCurseIfExpired(long gameTime);
}
