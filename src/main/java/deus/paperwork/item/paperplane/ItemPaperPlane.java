package deus.paperwork.item.paperplane;

import deus.paperwork.entity.paperplane.EntityPaperPlane;
import deus.paperwork.item.base.ItemColored;
import deus.utils.annotations.RegisterItemModel;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemPaintBrush;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DyeColor;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static deus.paperwork.Paperwork.MOD_ID;

@RegisterItemModel(model = ItemPaperPlaneModel.class)
public class ItemPaperPlane extends ItemColored {
	public ItemPaperPlane(String translationKey, String namespaceId, int id) {
		super(translationKey, namespaceId, id);
		setMaxStackSize(1);
	}

	@Override
	public @Nullable ItemStack onUse(@NotNull ItemStack selfStack, @NotNull World world, @NotNull Player player) {
		if (!world.isClientSide) {
			EntityPaperPlane paperPlane = new EntityPaperPlane(world);
			world.playSoundAtEntity(null, player, MOD_ID + ":material.paper.soft", 1.0F, 1.0f);

			boolean running = player.isSprinting();
			DyeColor newColor = ItemPaintBrush.getColor(selfStack);
			paperPlane.setColor(newColor);
			paperPlane.setRunningThrow(running);
			paperPlane.setThrowAim(player.xRot);
			paperPlane.spawnInit();

			// Throw it
			float yaw = player.yRot * 0.017453292F;
			float pitch = player.xRot * 0.017453292F;
			float speed = 0.9F;
			if (running) speed *= EntityPaperPlane.runningLaunchBonus();

			double[] origin = throwOrigin(player.x, player.y, player.z, player.yRot, player.xRot, player.getHeadHeight());
			paperPlane.moveTo(origin[0], origin[1], origin[2], player.yRot, 0);

			paperPlane.xd = -MathHelper.sin(yaw) * MathHelper.cos(pitch) * speed;
			paperPlane.yd = -MathHelper.sin(pitch) * (speed / 1.5);
			paperPlane.zd = MathHelper.cos(yaw) * MathHelper.cos(pitch) * speed;

			world.entityJoinedWorld(paperPlane);
			selfStack.consumeItem(player);
		}
		// Drives the raised-hand throw animation on the client and broadcasts it.
		player.swingItem();
		return super.onUse(selfStack, world, player);
	}

	/// World position of the raised throwing hand relative to the player's view.
	/// Kept static and pure so the spawn height/offset is covered by tests.
	public static double[] throwOrigin(double playerX, double playerY, double playerZ,
	                                   float yawDegrees, float pitchDegrees, float eyeHeight) {
		float yaw = yawDegrees * 0.017453292F;
		float pitch = pitchDegrees * 0.017453292F;
		float cosPitch = MathHelper.cos(pitch);
		float sinPitch = MathHelper.sin(pitch);

		double forwardX = -MathHelper.sin(yaw) * cosPitch;
		double forwardY = -sinPitch;
		double forwardZ = MathHelper.cos(yaw) * cosPitch;

		// Player's right vector (facing +Z at yaw 0 means right is -X).
		double rightX = -MathHelper.cos(yaw);
		double rightY = 0.0D;
		double rightZ = -MathHelper.sin(yaw);

		// up = right x forward
		double upX = rightY * forwardZ - rightZ * forwardY;
		double upY = rightZ * forwardX - rightX * forwardZ;
		double upZ = rightX * forwardY - rightY * forwardX;

		double handRight = 0.38D;
		double handUp = 0.12D;
		double handForward = 0.48D;

		return new double[]{
			playerX + rightX * handRight + upX * handUp + forwardX * handForward,
			playerY + eyeHeight + rightY * handRight + upY * handUp + forwardY * handForward,
			playerZ + rightZ * handRight + upZ * handUp + forwardZ * handForward
		};
	}
}
