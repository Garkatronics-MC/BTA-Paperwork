package deus.paperwork.entity.employee;

import deus.paperwork.entity.employee.job.EmployeeAccessory;
import deus.paperwork.entity.employee.job.client.EmployeeModelApplier;
import deus.paperwork.core.clothing.MobRendererUniformedDecorated;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.enums.HumanArmorShape;
import net.minecraft.core.item.IArmorItem;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.material.ArmorMaterial;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

import java.util.List;

/// The one renderer of every employee: the model, the texture and the layers
/// of an employee come from its job, so the renderer never mentions a
/// profession.
///
/// The employee is drawn in layers:
/// - layer 0: the body of the employee (the same for every employee);
/// - layers 1 to 5: the uniform pieces and the hair (the look of the employee);
/// - the layers after that: the accessories of its job (the bag of the farmer).
///
/// The job decides the accessories and the bones of its own models (the wheat
/// the farmer carries); the body, the uniform and the hair belong to the
/// employee itself.
public class MobEmployeeRenderer extends MobRendererUniformedDecorated<MobEmployee> {

	/// The model of the body of every employee.
	private static final String BODY_MODEL = "main";

	/// The layer of the hair. The accessories of the job come after it.
	private static final int ACCESSORY_LAYER = HAIR_LAYER + 1;

	/// The root of the textures of the entity skins.
	private static final String TEXTURE_ROOT = "/assets/paperwork/textures/entity/employee/";

	/// The number of armor pieces the employee can wear.
	private static final int ARMOR_SLOTS = 4;

	public MobEmployeeRenderer() {
		super(0.3f);
	}

	@Override
	protected @Nullable StaticEntityModel getActiveModel(@NonNull MobEmployee mobEmployee) {
		return this.getModel(BODY_MODEL);
	}

	@Override
	protected @Nullable StaticEntityModel getAndSetupModelForLayer(
		@NonNull MobEmployee entity,
		float brightness,
		float partialTick,
		int layer
	) {
		List<EmployeeAccessory> accessories = entity.job().accessories();
		int armorStart = armorLayerStart(entity);

		// Armor comes after the accessories: four layers, one per piece.
		int armorIndex = layer - armorStart;
		if (armorIndex >= 0 && armorIndex < ARMOR_SLOTS) {
			return setupArmorLayer(entity, partialTick, layer, HumanArmorShape.values()[armorIndex]);
		}

		int accessoryIndex = layer - ACCESSORY_LAYER;

		if (accessoryIndex < 0 || accessoryIndex >= accessories.size()) {
			// The body, the uniform and the hair: the base renderer knows them.
			if (layer == 0) {
				this.bindTexture(texturePath(entity));
			}
			return super.getAndSetupModelForLayer(entity, brightness, partialTick, layer);
		}

		EmployeeAccessory accessory = accessories.get(accessoryIndex);

		// Undo the tint of the hair layer first: the colour of the GLRenderer
		// is global, and the accessory must not come out with the colour of
		// the hair of the employee.
		GLRenderer.setColor3f(1.0f, 1.0f, 1.0f);
		dbgOnce("bag:" + accessory.texture(), "bag-layer: tex=" + accessory.texture()
			+ " model=" + accessory.model());

		this.bindTexture(accessory.texture());

		StaticEntityModel model = this.getModel(accessory.model());
		if (model == null) {
			return null;
		}

		StaticEntityModel result = this.setupAnimations(entity, model, partialTick, layer);

		// ALWAYS after the setup: the setup of the model resets every bone to
		// visible, so the toggles of the job would be erased on every frame.
		EmployeeModelApplier.apply(model, entity.job().modelSpec(entity));

		// Make the hat accessory follow the employee's head so it moves with
		// the head instead of staying stiffly in place. The toque model has a
		// single bone named "toque"; if the accessory has one, copy the head
		// rotation/position from the base model onto it.
		syncHatToHead(model, entity);

		return result;
	}

	/// Copies the head rotation/position of the base employee model onto the
	/// "toque" bone of a hat accessory, so the hat follows the head.
	///
	/// No-ops when the base model or the accessory have no such bone (e.g. the
	/// farmer's bag), so this is safe for every job accessory.
	private void syncHatToHead(StaticEntityModel hatModel, MobEmployee entity) {
		if (hatModel == null) {
			return;
		}
		BoneTransform hatBone = hatModel.getTransform("toque");
		if (hatBone == null) {
			return;
		}
		StaticEntityModel baseModel = this.getModel("main");
		if (baseModel == null) {
			return;
		}
		BoneTransform headBone = baseModel.getTransform("head");
		if (headBone == null) {
			return;
		}

		hatBone.rotX = headBone.rotX;
		hatBone.rotY = headBone.rotY;
		hatBone.rotZ = headBone.rotZ;
		hatBone.posX = headBone.posX;
		hatBone.posY = headBone.posY;
		hatBone.posZ = headBone.posZ;
	}

	/// The texture of the body of an employee. Every employee wears the same
	/// ones now: the job adds layers on top, not a texture folder.
	private static String texturePath(MobEmployee entity) {
		return TEXTURE_ROOT + entity.getTextureReference() + ".png";
	}

	/// The first armor layer: right after the job accessories, so the number of
	/// accessories of the job does not change which layer each armor piece uses.
	private static int armorLayerStart(MobEmployee entity) {
		return ACCESSORY_LAYER + entity.job().accessories().size();
	}

	/// Draws one armor piece (helmet, chestplate, leggings or boots) using the
	/// armor geometry and texture of its material.
	private @Nullable StaticEntityModel setupArmorLayer(
		MobEmployee entity,
		float partialTick,
		int layer,
		HumanArmorShape shape
	) {
		ItemStack stack = entity.getItemInArmorSlot(shape);
		if (stack == null || stack.stackSize <= 0) {
			return null;
		}

		Item item = stack.getItem();
		if (!(item instanceof IArmorItem<?> armorItem)) {
			return null;
		}
		ArmorMaterial material = armorItem.getArmorMaterial();
		if (material == null) {
			return null;
		}

		// Undo the hair tint: the colour of the GLRenderer is global and the
		// armor must not come out tinted with the hair colour.
		GLRenderer.setColor3f(1.0f, 1.0f, 1.0f);

		// The leggings use the second armor texture sheet (_2); the other
		// pieces use the first one (_1), exactly like the vanilla renderer.
		int sheet = shape == HumanArmorShape.LEGS ? 2 : 1;
		this.bindTexture(String.format(
			"/assets/%s/textures/armor/%s_%d.png",
			material.identifier.namespace(),
			material.identifier.value(),
			sheet
		));

		StaticEntityModel model = this.getModel(armorModel(shape));
		if (model == null) {
			return null;
		}

		StaticEntityModel result = this.setupAnimations(entity, model, partialTick, layer);
		hideArmorBones(model, shape);
		return result;
	}

	/// The models.json key of the armor geometry of a piece.
	private static String armorModel(HumanArmorShape shape) {
		return switch (shape) {
			case HEAD -> "armor.helmet";
			case CHEST -> "armor.chestplate";
			case LEGS -> "armor.leggings";
			case BOOTS -> "armor.boots";
		};
	}

	/// Hides the bones of the armor model that the piece does not cover, so
	/// each layer only draws its own part of the body.
	///
	/// The mapping is the one of BTA's armored biped renderer. The specific
	/// armor geometries only contain the bones of their piece, so most of these
	/// hides are no-ops; they matter when a geometry carries more than one part.
	private static void hideArmorBones(StaticEntityModel model, HumanArmorShape shape) {
		switch (shape) {
			case HEAD -> hide(model, "chest", "rightArm", "leftArm", "rightLeg", "leftLeg");
			case CHEST -> hide(model, "head", "rightLeg", "leftLeg");
			case LEGS -> hide(model, "head", "rightArm", "leftArm");
			case BOOTS -> hide(model, "chest", "head", "rightArm", "leftArm");
		}
	}

	private static void hide(StaticEntityModel model, String... bones) {
		for (String bone : bones) {
			BoneTransform transform = model.getTransform(bone);
			if (transform != null) {
				transform.visible = false;
			}
		}
	}

	/// How many layers are drawn: the body, the uniform, the hair, the
	/// accessories of the job and the four armor pieces.
	@Override
	protected int maxRenderLayer(@NonNull MobEmployee entity) {
		return armorLayerStart(entity) + ARMOR_SLOTS - 1;
	}
}
