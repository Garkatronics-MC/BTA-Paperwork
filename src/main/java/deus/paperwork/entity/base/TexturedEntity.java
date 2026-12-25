package deus.paperwork.entity.base;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.Global;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.SkinVariantList;
import net.minecraft.core.util.collection.NamespaceID;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class TexturedEntity extends Entity {

	protected @NotNull NamespaceID textureIdentifier = NamespaceID.fromPool("minecraft", "char");

	public TexturedEntity(@Nullable World world) {
		super(world);
		int variant = this.random.nextInt(variantCount());
		this.entityData.define(1, (byte) variant, Byte.class);
		this.setSkinVariant(variant);
	}

	/// How many skins the entity has; the constructor rolls a variant in this range.
	protected int variantCount() {
		return 4;
	}

	public String getEntityTexture() {
		String basePath = String.format("/assets/%s/textures/entity/%s/", this.textureIdentifier.namespace(), this.textureIdentifier.value());
		return basePath + this.getTextureReference() + ".png";
	}

	@Override
	public void addAdditionalSaveData(@NotNull CompoundTag tag) {
		tag.putInt("SkinVariant", this.getSkinVariant());
	}

	@Override
	public void readAdditionalSaveData(@NotNull CompoundTag tag) {
		if (tag.containsKey("SkinVariant")) {
			this.setSkinVariant(tag.getInteger("SkinVariant"));
		}
	}

	public String getTextureReference() {
		SkinVariantList variantList = Global.accessor.getSkinVariantList();
		String basePath = String.format("/assets/%s/textures/entity/%s/", this.textureIdentifier.namespace(), this.textureIdentifier.value());
		return variantList.getSkinReference(basePath + "variants.json", "0", this.getSkinVariant());
	}
	public int getSkinVariant() {
		try {
			return Byte.toUnsignedInt(this.entityData.getByte(1));
		} catch (NullPointerException e) {
			return 0;
		}
	}

	public boolean cycleVariant() {
		String basePath = String.format("/assets/%s/textures/entity/%s/", this.textureIdentifier.namespace(), this.textureIdentifier.value());
		int skinVar = this.getSkinVariant();
		this.setSkinVariant(Global.accessor.getSkinVariantList().nextSkinVariant(basePath + "variants.json", skinVar));
		return skinVar != this.getSkinVariant();
	}

	public void setSkinVariant(int skinVariant) {
		this.entityData.set(1, (byte)skinVariant);
	}

	public @NotNull String getDefaultEntityTexture() {
		return String.format("/assets/%s/textures/entity/%s/0.png", this.textureIdentifier.namespace(), this.textureIdentifier.value());
	}


}
