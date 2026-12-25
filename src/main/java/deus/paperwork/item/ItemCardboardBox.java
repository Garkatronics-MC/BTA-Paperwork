package deus.paperwork.item;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.cardboard_box.BoxSize;
import deus.paperwork.entity.cardboard_box.EntityCardboardBox;
import deus.utils.annotations.RegisterItemModel;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.jetbrains.annotations.Nullable;

@RegisterItemModel(model = ItemModelStandard.class)
public class ItemCardboardBox extends Item {

	private final BoxSize boxSize;

	public BoxSize getBoxSize() {
		return boxSize;
	}

	public ItemCardboardBox(String translationKey, String namespaceId, int id, BoxSize boxSize) {
		super(translationKey, namespaceId, id);
		this.boxSize = boxSize;
	}

	@Override
	public ItemStack onUse(@NonNull ItemStack itemstack, @NonNull World world, Player player) {
		if (!player.isSneaking() && !world.isClientSide) {
			EntityCardboardBox spawnedEntity = new EntityCardboardBox(world);
			spawnedEntity.setBoxSize(this.boxSize);
			CompoundTag tag = itemstack.getData();
			if (tag != null) {
				spawnedEntity.readAdditionalSaveData(tag);
			}

			float yaw = player.yRot * 0.017453292F;
			float pitch = player.xRot * 0.017453292F;
			float speed = 1.25F;

			spawnedEntity.moveTo(player.x, player.y, player.z, player.yRot, 0);

			spawnedEntity.xd = -MathHelper.sin(yaw) * MathHelper.cos(pitch) * speed;
			spawnedEntity.yd = -MathHelper.sin(pitch) * (speed / 1.5);
			spawnedEntity.zd = MathHelper.cos(yaw) * MathHelper.cos(pitch) * speed;

			spawnedEntity.spawnInit();
			world.entityJoinedWorld(spawnedEntity);
			itemstack.consumeItem(player);
		}

		return super.onUse(itemstack, world, player);
	}

	@Override
	public boolean onUseOnBlock(@NotNull ItemStack selfStack, @NotNull World world, @Nullable Player player, @NotNull TilePosc blockPos, @NotNull Side side, double xHit, double yHit) {
		if (player == null || !player.isSneaking()) {
			return false;
		}
		if (world.isClientSide) {
			return true;
		}
		int x = blockPos.x();
		int y = blockPos.y();
		int z = blockPos.z();
		int id = world.getBlockId(x, y, z);
		if (id == 0) {
			return false;
		}
		int meta = world.getBlockMetadata(x, y, z);
		TilePosc pos = new TilePos(x, y, z);
		TileEntity tileEntity = world.getTileEntity(pos);

		EntityCardboardBox box = new EntityCardboardBox(world);
		box.setBoxSize(this.boxSize);
		box.setSavedBlockId(id);
		box.setSavedBlockMeta(meta);
		if (tileEntity != null) {
			box.setTileEntity(tileEntity);
		}

		world.removeTileEntity(pos);
		world.setBlockWithNotify(x, y, z, 0);
		box.moveTo(x + 0.5, y, z + 0.5, 0, 0);
		box.spawnInit();
		world.entityJoinedWorld(box);
		selfStack.consumeItem(player);
		return true;
	}

	@Override
	public boolean useOnEntity(@NotNull ItemStack selfStack, @NotNull Player player, @NotNull Mob mob) {
		if (!player.isSneaking() || this.boxSize.compareTo(BoxSize.REGULAR) <= 0) {
			return super.useOnEntity(selfStack, player, mob);
		}
		if (player.world.isClientSide) {
			return true;
		}
		EntityCardboardBox box = new EntityCardboardBox(player.world);
		box.setBoxSize(this.boxSize);
		box.setEntity(mob);
		mob.remove();
		box.moveTo(mob.x, mob.y, mob.z, 0, 0);
		box.spawnInit();
		player.world.entityJoinedWorld(box);
		selfStack.consumeItem(player);
		return true;
	}
}
