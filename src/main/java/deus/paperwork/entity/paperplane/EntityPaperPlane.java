package deus.paperwork.entity.paperplane;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.registry.PaperworkItems;
import deus.utils.annotations.RegisterEntity;
import deus.utils.annotations.RegisterEntityRenderer;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.player.gamemode.Gamemodes;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.DyeColor;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;
import net.minecraft.core.world.weather.Weathers;
import org.jetbrains.annotations.NotNull;

import static deus.paperwork.Paperwork.MOD_ID;

@RegisterEntityRenderer(renderer = PaperPlaneRenderer.class)
@RegisterEntity(id = "paperplane", name = "paperplane")
public class EntityPaperPlane extends Entity {
	public enum WetState {
		DRY(0),
		WET(100),
		VERY_WET(150);

		private final int atUnderRainTime;

		WetState(int lvl) {
			this.atUnderRainTime = lvl;
		}

		public int getAtUnderRainTime() {
			return atUnderRainTime;
		}

		public static WetState get(int atUnderRainTime) {
			if (atUnderRainTime >= VERY_WET.atUnderRainTime) {
				return VERY_WET;
			} else if (atUnderRainTime >= WET.atUnderRainTime) {
				return WET;
			} else {
				return DRY;
			}
		}
	}

	/// The synced colour of the plane: the DyeColor item metadata, or -1 for none.
	private static final int DATA_COLOR = 2;
	private static final int DATA_WET_STATE = 1;
	/// The synced flight pitch in whole degrees (slight up/down tilt).
	private static final int DATA_PITCH = 3;
	private static final float MAX_PITCH_DEGREES = 20.0F;
	/// Steep throws (looking strongly up or down) may pitch all the way to vertical.
	private static final float MAX_STEEP_PITCH_DEGREES = 90.0F;
	private static final float STEEP_AIM_START_DEGREES = 30.0F;
	private static final float STEEP_AIM_FULL_DEGREES = 60.0F;
	/// Shared impact threshold for both horizontal and vertical speed.
	public static final double BREAK_SPEED_THRESHOLD = 0.06D;
	private final int maxTimeUnderRain = 200;
	private int currentTimeUnderRain = 0;
	public WetState wetState = WetState.DRY;
	private final double DEFAULT_GRAVITY = 0.015F;
	private final double WET_GRAVITY = 0.04F;
	private static final double RUNNING_GRAVITY_FACTOR = 0.7;
	private static final double RUNNING_LAUNCH_BONUS = 1.15;
	private double currentGravity = DEFAULT_GRAVITY;
	private boolean runningThrow = false;
	/// 0 for a forward throw (keeps the slight ±20° tilt), 1 for a steep/vertical
	/// throw whose nose follows the trajectory all the way up/down.
	private float steepAim = 0.0F;
	private float renderPitch = 0.0F;
	private float renderPitchO = 0.0F;

	public EntityPaperPlane(World world) {
		super(world);
		this.setSize(0.5F, 0.5F);
	}

	/// Marks this plane as thrown while its owner was sprinting: it keeps a
	/// little more lift and lasts longer in the air.
	public void setRunningThrow(boolean runningThrow) {
		this.runningThrow = runningThrow;
	}

	public boolean isRunningThrow() {
		return runningThrow;
	}

	/// Records how vertically the player was aiming when throwing (player xRot:
	/// negative is up, positive is down). Forward aims keep the slight tilt;
	/// steep up/down aims let the plane point along its flight path.
	public void setThrowAim(float playerPitchDegrees) {
		float t = (Math.abs(playerPitchDegrees) - STEEP_AIM_START_DEGREES)
			/ (STEEP_AIM_FULL_DEGREES - STEEP_AIM_START_DEGREES);
		t = Math.max(0.0F, Math.min(1.0F, t));
		this.steepAim = t * t * (3.0F - 2.0F * t);
	}

	/// Horizontal launch multiplier for a throw made while sprinting.
	public static float runningLaunchBonus() {
		return (float) RUNNING_LAUNCH_BONUS;
	}

	/// Whether an impact at the given velocity is fast enough to break the plane.
	/// Both horizontal and vertical speed use the same lowered threshold.
	public static boolean hasBreakImpactSpeed(double xd, double yd, double zd) {
		return Math.hypot(xd, zd) > BREAK_SPEED_THRESHOLD || Math.abs(yd) > BREAK_SPEED_THRESHOLD;
	}

	@Override
	protected void defineSynchedData() {
		this.entityData.define(DATA_WET_STATE, currentTimeUnderRain, Integer.class);
		this.entityData.define(DATA_COLOR, (byte) DyeColor.WHITE.itemMeta, Byte.class);
		this.entityData.define(DATA_PITCH, (byte) 0, Byte.class);
	}

	/// The texture of a plane of the given colour: one file per colour, with
	/// the default plane texture when there is no colour.
	public static String texturePath(@org.jetbrains.annotations.Nullable DyeColor color) {
		String file = color == null ? "paperplane" : color.colorID;
		return "/assets/paperwork/textures/entity/paperplane/" + file + ".png";
	}


	protected void updateWet() {
		if (world.dimension.id != Dimension.NETHER.id && world.getWeatherManager().getCurrentWeather() == Weathers.OVERWORLD_RAIN) {
			if (currentTimeUnderRain < maxTimeUnderRain) {
				currentTimeUnderRain++;
			} else {
				currentTimeUnderRain = maxTimeUnderRain;
				remove();
			}
			wetState = WetState.get(currentTimeUnderRain);
			this.entityData.set(DATA_WET_STATE, wetState.atUnderRainTime);
			switch (wetState) {
				case DRY:
					currentGravity = DEFAULT_GRAVITY;
					break;
				case WET:
				case VERY_WET:
					currentGravity = WET_GRAVITY;
					break;
			}
		} else if (wetState != WetState.DRY || currentTimeUnderRain != 0) {
			// Out of the rain (or the rain stopped): the plane dries up.
			wetState = WetState.DRY;
			currentTimeUnderRain = 0;
			currentGravity = DEFAULT_GRAVITY;
			this.entityData.set(DATA_WET_STATE, wetState.atUnderRainTime);
		}
	}

	@Override
	public void tick() {
		super.tick();

		updateWet();

		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;

		if (this.isInWater()) {
			this.move(this.xd, this.yd, this.zd);
			this.xd *= 0.8;
			this.yd *= 0.8;
			this.zd *= 0.8;
		} else if (this.isInLava()) {
			this.move(this.xd, this.yd, this.zd);
			this.xd *= 0.5;
			this.yd *= 0.5;
			this.zd *= 0.5;
		} else {
			float friction = 0.995F;
			if (this.onGround) {
				friction = 0.5460001F;
				int blockId = this.world.getBlockId(MathHelper.floor(this.x), MathHelper.floor(this.bb.minY) - 1, MathHelper.floor(this.z));
				if (blockId > 0) {
					friction = Blocks.blocksList[blockId].friction * 0.91F;
				}
			}


			double gravity = runningThrow ? currentGravity * RUNNING_GRAVITY_FACTOR : currentGravity;
			this.yd -= gravity;

			// move() stops velocity on collision, so keep the impact speed beforehand.
			double impactXd = this.xd;
			double impactYd = this.yd;
			double impactZd = this.zd;
			this.move(impactXd, impactYd, impactZd);
			this.checkBlockImpactBreak(impactXd, impactYd, impactZd);

			this.xd *= friction;
			this.yd *= friction;
			this.zd *= friction;
		}
		if (!this.world.isClientSide) {
			this.updatePitch();
		}
		this.renderPitchO = this.renderPitch;
		this.renderPitch = this.getPitchDegrees();
	}

	/// Breaks the plane when it hits a block fast enough, horizontally or
	/// vertically. Subclasses can defer particular impacts (e.g. a big plane
	/// landing with its rider).
	protected void checkBlockImpactBreak(double impactXd, double impactYd, double impactZd) {
		if (this.collision && hasBreakImpactSpeed(impactXd, impactYd, impactZd)) {
			this.hurt(null, 5, DamageType.COMBAT);
		}
	}

	/// Tilts the plane toward where it is going: nose up while it climbs, nose
	/// down while it falls. Forward throws are clamped to a slight angle; steep
	/// throws, and any flight with no horizontal speed, may point fully vertical
	/// (so a plane falling straight down points nose-down).
	void updatePitch() {
		double horizontal = Math.sqrt(this.xd * this.xd + this.zd * this.zd);
		double degrees = Math.toDegrees(Math.atan2(this.yd, Math.max(horizontal, 0.05)));
		double maxPitch = MAX_PITCH_DEGREES
			+ (MAX_STEEP_PITCH_DEGREES - MAX_PITCH_DEGREES) * this.steepAim;
		if (horizontal < 0.05) {
			maxPitch = MAX_STEEP_PITCH_DEGREES;
		}
		degrees = Math.max(-maxPitch, Math.min(maxPitch, degrees));
		this.entityData.set(DATA_PITCH, (byte) Math.round(degrees));
	}

	/// The flight pitch in degrees: positive up, negative down.
	public float getPitchDegrees() {
		return this.entityData.getByte(DATA_PITCH);
	}

	/// Flight pitch interpolated across render frames so the model, rider and
	/// camera rotate smoothly instead of stepping at the entity sync rate.
	public float getRenderPitchDegrees(float partialTick) {
		return this.renderPitchO + (this.renderPitch - this.renderPitchO) * partialTick;
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public boolean isPushable() {
		return true;
	}


	@Override
	public void readAdditionalSaveData(@NotNull CompoundTag compoundTag) {
		this.currentTimeUnderRain = compoundTag.getInteger("CurrentTimeUnderRain");
		this.wetState = WetState.get(currentTimeUnderRain);
		this.entityData.set(DATA_WET_STATE, wetState.atUnderRainTime);
		this.currentGravity = (wetState == WetState.DRY) ? DEFAULT_GRAVITY : WET_GRAVITY;
		this.runningThrow = compoundTag.getBoolean("RunningThrow");
		this.steepAim = compoundTag.containsKey("SteepAim") ? compoundTag.getFloat("SteepAim") : 0.0F;
		this.entityData.set(DATA_PITCH, (byte) 0);
		if (compoundTag.containsKey("Color")) {
			setColor(DyeColor.colorFromItemMeta(compoundTag.getInteger("Color")));
		} else {
			setColor(DyeColor.WHITE);
		}
	}

	@Override
	public void addAdditionalSaveData(@NotNull CompoundTag compoundTag) {
		compoundTag.putInt("CurrentTimeUnderRain", this.currentTimeUnderRain);
		compoundTag.putBoolean("RunningThrow", this.runningThrow);
		compoundTag.putFloat("SteepAim", this.steepAim);
		DyeColor color = getColor();
		if (color != null) {
			compoundTag.putInt("Color", color.itemMeta);
		}
	}

	@Override
	public boolean hurt(Entity entity, int damage, DamageType type) {
		if (!this.world.isClientSide && !this.removed) {

			this.markHurt();

			if (entity!=null) {
				world.playSoundAtEntity(null, entity, MOD_ID+":material.paper.jiggle",  1.5F, 1.5f);
			}

			if (entity instanceof Player && ((Player)entity).getGamemode() == Gamemodes.CREATIVE) {
				this.remove();
			} else {
				dropOnHurt();
				this.remove();
			}

			return true;
		}
		return true;
	}

	protected void dropOnHurt() {
		this.dropItem(droppedPlane(), 0.0F);
	}

	/// The plane item this entity drops, with its colour stored in the item data.
	protected ItemStack droppedPlane() {
		return planeStack(PaperworkItems.PAPERPLANE, getColor());
	}

	/// A plane item with the given colour stored in its item data (the same
	/// Color key the paint brush uses).
	public static ItemStack planeStack(net.minecraft.core.item.Item item, @org.jetbrains.annotations.Nullable DyeColor color) {
		ItemStack stack = new ItemStack(item, 1);
		if (color != null) {
			CompoundTag data = stack.getData();
			if (data == null) {
				data = new CompoundTag();
			}
			data.putInt("Color", color.itemMeta);
			stack.setData(data);
		}
		return stack;
	}

	@Override
	protected boolean makeStepSound() {
		return false;
	}
	public WetState getWetState() {
		return WetState.get(this.entityData.getInt(DATA_WET_STATE));
	}

	public void setColor(@org.jetbrains.annotations.Nullable DyeColor color) {
		this.entityData.set(DATA_COLOR, (byte) (color == null ? -1 : color.itemMeta));
	}

	public @org.jetbrains.annotations.Nullable DyeColor getColor() {
		byte raw = this.entityData.getByte(DATA_COLOR);
		return raw < 0 ? null : DyeColor.colorFromItemMeta(raw);
	}
}
