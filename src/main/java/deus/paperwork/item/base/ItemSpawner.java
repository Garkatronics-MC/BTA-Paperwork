package deus.paperwork.item.base;

import deus.paperwork.core.api.IPlaceable;
import deus.utils.annotations.RegisterItemModel;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;

@RegisterItemModel(model = ItemModelStandard.class)
public class ItemSpawner extends Item implements IPlaceable {
	protected Class<? extends Entity> entity = null;
	public ItemSpawner(String name, String namespaceId, int id) {
		super(name, namespaceId, id);
	}

	public ItemSpawner withEntity(Class<? extends Entity>  entity) {
		this.entity = entity;
		return this;
	}

	@Override
	public boolean onUseOnBlock(@NotNull ItemStack selfStack, @NotNull World world, @Nullable Player player, @NotNull TilePosc blockPos, @NotNull Side side, double xHit, double yHit) {
		if (player == null || player.isSneaking()) {
			return placeAt(world, selfStack, player, blockPos.x(), blockPos.y(), blockPos.z());
		}
		return false;
	}

	@Override
	public boolean placeAt(World world, ItemStack itemStack, @Nullable Player player, double x, double y, double z) {
		if (this.entity == null) {
			throw new IllegalStateException("ItemSpawner has no entity to spawn: call withEntity(...)");
		}
		if (world.isClientSide) {
			return true;
		}
		Entity spawnedEntity;
		try {
			spawnedEntity = this.entity.getDeclaredConstructor(World.class).newInstance(world);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot create the entity of ItemSpawner: " + this.entity.getName(), e);
		}
		float yaw = player == null ? 0.0F : player.yRot;
		spawnedEntity.moveTo(x + 0.5, y + 1.0, z + 0.5, yaw, 0.0F);
		spawnedEntity.spawnInit();
		world.entityJoinedWorld(spawnedEntity);
		if (player != null) {
			itemStack.consumeItem(player);
		}
		return true;
	}
}
