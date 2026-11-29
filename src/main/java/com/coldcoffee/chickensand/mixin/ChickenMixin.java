package com.coldcoffee.chickensand.mixin;

import java.util.function.BiConsumer;

import com.coldcoffee.chickensand.FedBlockHolder;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Chickens carry two chromosomes. An empty slot is the recessive vanilla
 * allele; a block allele is dominant. Feeding replaces one random chromosome,
 * breeding passes one random chromosome from each parent, and two different
 * dominant alleles lay a random one of the two blocks.
 *
 * <p>Three sand feeds inside one in-game day still trigger the "啥子" easter
 * egg: rainbow name, no laying, no feeding for three game days, then the
 * chromosomes are reset to vanilla.
 */
@Mixin(Chicken.class)
public abstract class ChickenMixin implements FedBlockHolder {

	@Unique
	private static final String CHICKEN_SAND_GENE_A_KEY = "ChickenSandGeneA";

	@Unique
	private static final String CHICKEN_SAND_GENE_B_KEY = "ChickenSandGeneB";

	@Unique
	private static final String CHICKEN_SAND_LEGACY_FED_KEY = "ChickenSandFed";

	@Unique
	private static final String CHICKEN_SAND_PERMANENT_KEY = "ChickenSandPermanent";

	@Unique
	private static final String CHICKEN_SAND_COOLDOWN_KEY = "ChickenSandFeedCooldown";

	@Unique
	private static final String CHICKEN_SAND_FEEDS_KEY = "ChickenSandSandFeeds";

	@Unique
	private static final String CHICKEN_SAND_WINDOW_KEY = "ChickenSandSandWindowStart";

	@Unique
	private static final String CHICKEN_SAND_CURSE_KEY = "ChickenSandCurseEnd";

	@Unique
	private ItemStack chickensand$alleleA = ItemStack.EMPTY;

	@Unique
	private ItemStack chickensand$alleleB = ItemStack.EMPTY;

	@Unique
	private boolean chickensand$permanent = false;

	@Unique
	private long chickensand$feedCooldownUntil = 0L;

	@Unique
	private int chickensand$sandFeeds = 0;

	@Unique
	private long chickensand$sandFeedWindowStart = 0L;

	@Unique
	private long chickensand$curseEnd = 0L;

	@Override
	public ItemStack chickensand$getAllele(int slot) {
		return slot == 0 ? this.chickensand$alleleA : this.chickensand$alleleB;
	}

	@Override
	public void chickensand$setAllele(int slot, ItemStack stack) {
		ItemStack value = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);

		if (slot == 0) {
			this.chickensand$alleleA = value;
		} else {
			this.chickensand$alleleB = value;
		}
	}

	@Override
	public ItemStack chickensand$pickPhenotype() {
		boolean aEmpty = this.chickensand$alleleA.isEmpty();
		boolean bEmpty = this.chickensand$alleleB.isEmpty();

		if (aEmpty && bEmpty) {
			return ItemStack.EMPTY;
		}
		if (aEmpty) {
			return this.chickensand$alleleB.copy();
		}
		if (bEmpty) {
			return this.chickensand$alleleA.copy();
		}
		if (this.chickensand$alleleA.getItem() == this.chickensand$alleleB.getItem()) {
			return this.chickensand$alleleA.copy();
		}

		Chicken self = (Chicken) (Object) this;
		return (self.getRandom().nextBoolean() ? this.chickensand$alleleA : this.chickensand$alleleB).copy();
	}

	@Override
	public boolean chickensand$isPermanent() {
		return this.chickensand$permanent;
	}

	@Override
	public void chickensand$setPermanent(boolean permanent) {
		this.chickensand$permanent = permanent;
	}

	@Override
	public boolean chickensand$isCursed(long gameTime) {
		return this.chickensand$permanent || this.chickensand$curseEnd > gameTime;
	}

	@Override
	public long chickensand$getFeedCooldownUntil() {
		return this.chickensand$feedCooldownUntil;
	}

	@Override
	public void chickensand$setFeedCooldownUntil(long gameTime) {
		this.chickensand$feedCooldownUntil = gameTime;
	}

	@Override
	public int chickensand$getSandFeeds() {
		return this.chickensand$sandFeeds;
	}

	@Override
	public void chickensand$setSandFeeds(int count) {
		this.chickensand$sandFeeds = count;
	}

	@Override
	public long chickensand$getSandFeedWindowStart() {
		return this.chickensand$sandFeedWindowStart;
	}

	@Override
	public void chickensand$setSandFeedWindowStart(long gameTime) {
		this.chickensand$sandFeedWindowStart = gameTime;
	}

	@Override
	public long chickensand$getCurseEnd() {
		return this.chickensand$curseEnd;
	}

	@Override
	public void chickensand$setCurseEnd(long gameTime) {
		this.chickensand$curseEnd = gameTime;
	}

	@Override
	public void chickensand$revertCurseIfExpired(long gameTime) {
		if (this.chickensand$permanent) {
			return;
		}
		if (this.chickensand$curseEnd <= 0L || gameTime < this.chickensand$curseEnd) {
			return;
		}

		this.chickensand$curseEnd = 0L;
		this.chickensand$alleleA = ItemStack.EMPTY;
		this.chickensand$alleleB = ItemStack.EMPTY;
		this.chickensand$feedCooldownUntil = 0L;
		this.chickensand$sandFeeds = 0;
		this.chickensand$sandFeedWindowStart = 0L;

		Chicken self = (Chicken) (Object) this;
		self.setCustomName(null);
		self.setCustomNameVisible(false);
		self.eggTime = 6000 + self.getRandom().nextInt(6000);

		if (self.level() instanceof ServerLevel level) {
			level.sendParticles(
					ParticleTypes.CLOUD,
					self.getX(),
					self.getY() + self.getBbHeight() * 0.5,
					self.getZ(),
					10, 0.3, 0.3, 0.3, 0.0
			);
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void chickensand$saveFedBlock(ValueOutput output, CallbackInfo ci) {
		if (!this.chickensand$alleleA.isEmpty()) {
			output.store(CHICKEN_SAND_GENE_A_KEY, ItemStack.CODEC, this.chickensand$alleleA);
		}
		if (!this.chickensand$alleleB.isEmpty()) {
			output.store(CHICKEN_SAND_GENE_B_KEY, ItemStack.CODEC, this.chickensand$alleleB);
		}

		if (this.chickensand$permanent) {
			output.putBoolean(CHICKEN_SAND_PERMANENT_KEY, true);
		}

		if (this.chickensand$feedCooldownUntil > 0L) {
			output.putLong(CHICKEN_SAND_COOLDOWN_KEY, this.chickensand$feedCooldownUntil);
		}

		if (this.chickensand$sandFeeds > 0) {
			output.putInt(CHICKEN_SAND_FEEDS_KEY, this.chickensand$sandFeeds);
			output.putLong(CHICKEN_SAND_WINDOW_KEY, this.chickensand$sandFeedWindowStart);
		}

		if (this.chickensand$curseEnd > 0L) {
			output.putLong(CHICKEN_SAND_CURSE_KEY, this.chickensand$curseEnd);
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void chickensand$loadFedBlock(ValueInput input, CallbackInfo ci) {
		input.read(CHICKEN_SAND_GENE_A_KEY, ItemStack.CODEC)
				.ifPresent(stack -> this.chickensand$alleleA = stack.copyWithCount(1));
		input.read(CHICKEN_SAND_GENE_B_KEY, ItemStack.CODEC)
				.ifPresent(stack -> this.chickensand$alleleB = stack.copyWithCount(1));

		// 1.5.x and older stored a single fed block. Migrate it to one dominant
		// chromosome, leaving the other slot recessive.
		if (this.chickensand$alleleA.isEmpty() && this.chickensand$alleleB.isEmpty()) {
			input.read(CHICKEN_SAND_LEGACY_FED_KEY, ItemStack.CODEC)
					.ifPresent(stack -> this.chickensand$alleleA = stack.copyWithCount(1));
		}

		this.chickensand$permanent = input.getBooleanOr(CHICKEN_SAND_PERMANENT_KEY, false);
		input.getLong(CHICKEN_SAND_COOLDOWN_KEY)
				.ifPresent(value -> this.chickensand$feedCooldownUntil = value);
		this.chickensand$sandFeeds = input.getIntOr(CHICKEN_SAND_FEEDS_KEY, 0);
		this.chickensand$sandFeedWindowStart = input.getLongOr(CHICKEN_SAND_WINDOW_KEY, 0L);
		this.chickensand$curseEnd = input.getLongOr(CHICKEN_SAND_CURSE_KEY, 0L);
	}

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void chickensand$tickCurse(CallbackInfo ci) {
		Chicken self = (Chicken) (Object) this;
		if (self.level().isClientSide()) {
			return;
		}

		ServerLevel level = (ServerLevel) self.level();
		long now = level.getOverworldClockTime();
		this.chickensand$revertCurseIfExpired(now);

		if (this.chickensand$isCursed(now) && now % 10L == 0L) {
			double x = self.getX();
			double y = self.getY() + self.getBbHeight() * 0.5;
			double z = self.getZ();
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 2, 0.4, 0.4, 0.4, 0.0);
			level.sendParticles(ParticleTypes.WITCH, x, y, z, 1, 0.4, 0.4, 0.4, 0.0);
			level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 2, 0.4, 0.4, 0.4, 0.0);
			level.sendParticles(ParticleTypes.HEART, x, y, z, 1, 0.4, 0.4, 0.4, 0.0);
		}
	}

	@Redirect(
		method = "aiStep",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/animal/chicken/Chicken;dropFromGiftLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/resources/ResourceKey;Ljava/util/function/BiConsumer;)Z"
		)
	)
	private boolean chickensand$layFedBlock(Chicken chicken, ServerLevel level, ResourceKey<LootTable> lootTable,
			BiConsumer<ServerLevel, ItemStack> dropConsumer) {
		long now = level.getOverworldClockTime();
		this.chickensand$revertCurseIfExpired(now);

		if (this.chickensand$isCursed(now)) {
			// 啥子 chickens (temporary or permanent) do not lay at all.
			chicken.eggTime = 6000 + chicken.getRandom().nextInt(6000);
			return false;
		}

		ItemStack phenotype = this.chickensand$pickPhenotype();

		return chicken.dropFromGiftLootTable(level, lootTable, (lootLevel, stack) -> {
			if (phenotype.isEmpty()) {
				// Both chromosomes recessive: keep the vanilla egg/brown egg/blue egg.
				dropConsumer.accept(lootLevel, stack);
				return;
			}

			ItemStack drop = phenotype.copy();
			drop.setCount(stack.getCount());
			dropConsumer.accept(lootLevel, drop);
		});
	}
}
