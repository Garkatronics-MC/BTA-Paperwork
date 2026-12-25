package deus.paperwork.entity.base;

import deus.paperwork.registry.PaperworkItems;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBdc;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


public abstract class EntityFood extends TexturedEntity {
	protected String sound = "";
	public EntityFood(@Nullable World world) {
		super(world);
	}

	@Override
	public void tick() {
		super.tick();

		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;

		float friction = 0.54F;

		if (this.isInWater()) {
			friction = 0.8F;
		} else if (this.isInLava()) {
			friction = 0.5F;
		} else if (this.onGround) {
			int blockId = this.world.getBlockId(MathHelper.floor(this.x), MathHelper.floor(this.bb.minY) - 1, MathHelper.floor(this.z));
			if (blockId > 0) {
				friction = (Blocks.blocksList[blockId].friction * 0.91F);
			} else {
				friction = 0.546F;
			}
		}

		this.yd -= 0.4;

		this.xd *= friction;
		this.yd *= friction;
		this.zd *= friction;

		this.move(this.xd, this.yd, this.zd);
	}

	@Override
	public boolean interact(@NotNull Player player) {
		float pitch = 0.8F + this.random.nextFloat() * 0.4F;
		if (!sound.isEmpty()) {
			this.world.playSoundAtEntity(player, player, sound, 1.0F, pitch);
		}
		this.world.sendTrackedEntityStatusUpdatePacket(this, (byte) 3);
		player.eatFood(foodStack());
		this.remove();
		return true;
	}

	/// The food this entity gives when eaten. Subclasses override it; the donut
	/// is the only food entity today.
	protected ItemStack foodStack() {
		return new ItemStack(PaperworkItems.FOOD_DONUT);
	}



	@Override
	public boolean canInteract() {
		return true;
	}

	@Override
	public boolean isPushable() {
		return true;
	}

	@Override
	public boolean hasCollision() {
		return true;
	}

	@Override
	public AABBdc getCollisionAABB() {
		return bb;
	}

	/// Donuts collide with each other and with the player.
	@Override
	public boolean collidesWith(Entity other) {
		return other instanceof EntityFood || other instanceof Player;
	}

	@Override
	public boolean isPickable() {
		return true;
	}
}
