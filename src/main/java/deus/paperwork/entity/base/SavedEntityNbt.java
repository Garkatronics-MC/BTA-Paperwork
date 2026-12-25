package deus.paperwork.entity.base;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;

/// The one place that captures an entity's data for another entity to carry
/// (a box or a held object) and recreates it later.
///
/// The entity class name travels with the data, so recreation does not depend
/// on the entity being registered under a stable numeric id.
public final class SavedEntityNbt {

	public static final String NBT_CLASS = "SavedClass";
	public static final String NBT_DATA = "EntityData";

	private SavedEntityNbt() {}

	/// Captures an entity's saved data together with its class name.
	public static CompoundTag capture(Entity entity) {
		CompoundTag tag = new CompoundTag();
		tag.putString(NBT_CLASS, entity.getClass().getName());
		CompoundTag data = new CompoundTag();
		entity.addAdditionalSaveData(data);
		tag.putCompound(NBT_DATA, data);
		return tag;
	}

	/// Recreates an entity from a captured tag, or null when it cannot be
	/// recreated (unknown class, no world constructor, bad data).
	public static @Nullable Entity recreate(@Nullable CompoundTag tag, @Nullable World world) {
		if (tag == null || world == null || !tag.containsKey(NBT_CLASS)) {
			return null;
		}
		return recreate(tag.getString(NBT_CLASS), tag.getCompound(NBT_DATA), world);
	}

	/// Recreates an entity from its class name and saved data.
	public static @Nullable Entity recreate(@Nullable String className, @Nullable CompoundTag data, @Nullable World world) {
		if (className == null || className.isEmpty() || world == null) {
			return null;
		}
		try {
			Class<?> cls = Class.forName(className);
			if (!Entity.class.isAssignableFrom(cls)) {
				return null;
			}
			Constructor<?> ctor = cls.getDeclaredConstructor(World.class);
			ctor.setAccessible(true);
			Entity entity = (Entity) ctor.newInstance(world);
			if (data != null) {
				entity.readAdditionalSaveData(data);
			}
			return entity;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}
}
