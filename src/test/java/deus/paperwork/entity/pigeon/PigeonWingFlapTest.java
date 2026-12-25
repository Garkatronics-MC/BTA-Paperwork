package deus.paperwork.entity.pigeon;

import org.joml.primitives.AABBdc;
import org.junit.jupiter.api.Test;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The pigeon wings keep their swept-back rest rotation in the model; the
/// flap is adapted to them (it turns around X from that rest pose) instead of
/// removing the rotation or spinning the wings around Z like a chicken.
class PigeonWingFlapTest {

	@Test
	void theModelKeepsTheWingRestRotation() throws Exception {
		try (var in = getClass().getResourceAsStream("/assets/paperwork/models/entity/pigeon.geo.json")) {
			String geo = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
			int wing = geo.indexOf("\"left_swing\"");
			assertTrue(wing >= 0);
			String bone = geo.substring(wing, geo.indexOf("cubes", wing));
			assertTrue(bone.contains("rotation"), "the wing keeps its rest rotation: " + bone);
			assertTrue(bone.replaceAll("\\s", "").contains("[10,0,0]"), bone);
		}
	}

	@Test
	void theFlapTurnsBothWingsAroundXFromTheirRestPose() {
		BoneTransform left = new BoneTransform();
		BoneTransform right = new BoneTransform();
		left.rotX = Math.toRadians(10);
		right.rotX = Math.toRadians(10);
		StaticEntityModel model = new StaticEntityModel() {
			@Override public void resetBones() {}
			@Override public BoneTransform getTransform(String name) {
				if ("left_swing".equals(name)) return left;
				if ("left_swing2".equals(name)) return right;
				return null;
			}
			@Override public AABBdc visibleBounds() { return null; }
			@Override public void translateToBone(String name) {}
			@Override public void render() {}
			@Override public void delete() {}
		};

		MobPigeonRenderer.applyWingFlap(model, 0.25f);

		assertEquals(Math.toRadians(10) + 0.25, left.rotX, 1e-6);
		assertEquals(Math.toRadians(10) + 0.25, right.rotX, 1e-6);
		assertEquals(0.0, left.rotZ, 1e-9);
		assertEquals(0.0, right.rotZ, 1e-9);
	}
}
