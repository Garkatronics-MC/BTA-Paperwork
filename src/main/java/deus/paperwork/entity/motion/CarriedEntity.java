package deus.paperwork.entity.motion;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.base.SavedEntityNbt;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityDispatcher;
import net.minecraft.core.util.HardIllegalArgumentException;
import net.minecraft.core.util.collection.NamespaceID;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.ICarriable;
import net.minecraft.core.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/// An entity carried as a held object (a cardboard box): it keeps the data of
/// the carried entity, shows it in the player's hands and recreates it when
/// placed or dropped.
public class CarriedEntity implements ICarriable {
	private static final Logger LOGGER = LogManager.getLogger("paperwork");
	private static final String TYPE_ENTITY = "entity";
	private float offsetX = 0.0F;
	private float offsetY = -1.61F;
	private float offsetZ = -0.75F;
	private @Nullable Entity carried;
	private @NotNull Entity holder;
	private @NotNull World world;
	private NamespaceID savedEntityNamespaceId = null;
	private String savedEntityClass = null;
	private @Nullable CompoundTag cachedEntityData;

	public CarriedEntity(@NotNull Entity holder, @NotNull Entity carried) {
		this.holder = holder;
		this.carried = carried;
		this.world = holder.world;
		if (this.world == null) {
			throw new IllegalStateException("World reference must not be null!");
		}
		this.savedEntityClass = carried.getClass().getName();
		EntityDispatcher.EntityDispatcherEntry<?> entry =
			EntityDispatcher.getInstance().entryForClass((Class) carried.getClass());
		this.savedEntityNamespaceId = entry == null ? null : entry.namespaceID;
		if (this.savedEntityNamespaceId != null) {
			this.savedEntityNamespaceId.makePermanent();
		}
		this.cachedEntityData = new CompoundTag();
		this.carried.addAdditionalSaveData(this.cachedEntityData);
	}

	private CarriedEntity(@NotNull Entity holder) {
		this.holder = holder;
		this.world = holder.world;
		if (this.world == null) {
			throw new IllegalStateException("World reference must not be null!");
		}
	}

	@Override
	public void heldTick(World world, Entity holder) {
		if (this.carried != null) {
			this.carried.tick();
		}
	}

	@Override
	public boolean tryPlace(World world, Entity holder, int blockX, int blockY, int blockZ, Side side, double xPlaced, double yPlaced) {
		if (world.isClientSide) return false;

		Entity newEntity = recreateEntity(world);
		if (newEntity != null) {
			double px = blockX + side.offsetX() + 0.5;
			double py = blockY + side.offsetY();
			double pz = blockZ + side.offsetZ() + 0.5;

			newEntity.moveTo(px, py, pz, holder.yRot, holder.xRot);
			newEntity.spawnInit();
			world.entityJoinedWorld(newEntity);
			return true;
		}
		LOGGER.error("[CarriedEntity(tryPlace)]: newEntity is null.");
		return false;
	}

	@Override
	public void drop(World world, Entity holder) {
		int baseX = MathHelper.floor(holder.x);
		int baseY = MathHelper.floor(holder.y);
		int baseZ = MathHelper.floor(holder.z);

		if (tryPlace(world, holder, baseX, baseY, baseZ, Side.TOP, 0.0, 0.0)) {
			return;
		}

		for (int y = baseY - 1; y <= baseY + 1; y++) {
			for (int x = baseX - 1; x <= baseX + 1; x++) {
				for (int z = baseZ - 1; z <= baseZ + 1; z++) {
					if (x == baseX && y == baseY && z == baseZ) continue;
					if (tryPlace(world, holder, x, y, z, Side.TOP, 0.0, 0.0)) {
						return;
					}
				}
			}
		}

		Entity newEntity = recreateEntity(world);
		if (newEntity != null) {
			newEntity.moveTo(holder.x, holder.y, holder.z, 0, 0);
			newEntity.spawnInit();
			world.entityJoinedWorld(newEntity);
			LOGGER.info("[CarriedEntity(drop)]: Entity dropped at holder's position.");
		} else {
			LOGGER.warn("[CarriedEntity(drop)]: Failed to drop entity, recreation failed.");
		}
	}

	@Override
	public void writeToNBT(CompoundTag tag) {
		if (savedEntityClass != null) {
			tag.putString(SavedEntityNbt.NBT_CLASS, savedEntityClass);
		}
		if (savedEntityNamespaceId != null) {
			tag.putString("SavedEntityNamespace", savedEntityNamespaceId.toString());
		}
		if (cachedEntityData != null) {
			tag.putCompound("entity", this.cachedEntityData);
		}
		tag.putFloat("OffsetX", offsetX);
		tag.putFloat("OffsetY", offsetY);
		tag.putFloat("OffsetZ", offsetZ);
		tag.putString("type", TYPE_ENTITY);
	}

	@Override
	public void readFromNBT(CompoundTag tag) {
		if (!TYPE_ENTITY.equals(tag.getString("type"))) {
			LOGGER.error("[CarriedEntity]: Invalid type in NBT: {}. Expected: {}.", tag.getString("type"), TYPE_ENTITY);
			return;
		}

		if (tag.containsKey(SavedEntityNbt.NBT_CLASS)) {
			savedEntityClass = tag.getString(SavedEntityNbt.NBT_CLASS);
		}
		if (tag.containsKey("SavedEntityNamespace")) {
			try {
				savedEntityNamespaceId = NamespaceID.getPermanent(tag.getString("SavedEntityNamespace"));
			} catch (HardIllegalArgumentException e) {
				savedEntityNamespaceId = null;
			}
		}

		if (tag.containsKey("OffsetX")) offsetX = tag.getFloat("OffsetX");
		if (tag.containsKey("OffsetY")) offsetY = tag.getFloat("OffsetY");
		if (tag.containsKey("OffsetZ")) offsetZ = tag.getFloat("OffsetZ");
		if (tag.containsKey("entity")) {
			this.cachedEntityData = tag.getCompound("entity");
			this.carried = recreateEntity(world);
			if (this.carried == null) {
				LOGGER.error("[CarriedEntity]: Failed to load entity from NBT data.");
			}
		} else {
			LOGGER.warn("[CarriedEntity]: No entity data found in NBT.");
		}
	}

	public static CarriedEntity createAndLoad(@NotNull Entity holder, CompoundTag tag) {
		CarriedEntity carriedEntity = new CarriedEntity(holder);
		carriedEntity.readFromNBT(tag);
		return carriedEntity;
	}

	@Nullable
	private Entity recreateEntity(World world) {
		Entity entity = SavedEntityNbt.recreate(savedEntityClass, cachedEntityData, world);
		if (entity != null) {
			return entity;
		}
		if (savedEntityNamespaceId != null) {
			try {
				Entity loaded = EntityDispatcher.getInstance().createEntityInWorld(savedEntityNamespaceId, world);
				if (loaded != null && cachedEntityData != null) {
					loaded.readAdditionalSaveData(cachedEntityData);
				}
				return loaded;
			} catch (RuntimeException e) {
				LOGGER.error("[CarriedEntity]: Failed to recreate entity from {}", savedEntityNamespaceId, e);
			}
		}
		return null;
	}

	public CarriedEntity setXYZ(float offsetX, float offsetY, float offsetZ) {
		this.offsetX = offsetX;
		this.offsetY = offsetY;
		this.offsetZ = offsetZ;
		return this;
	}

	public float getOffsetX() {
		return offsetX;
	}

	public float getOffsetY() {
		return offsetY;
	}

	public float getOffsetZ() {
		return offsetZ;
	}

	@Nullable
	public Entity getCarried() {
		return carried;
	}
}
