package deus.paperwork.entity.big_paperplane;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.paperplane.EntityPaperPlane;
import deus.paperwork.registry.PaperworkItems;
import deus.utils.annotations.RegisterEntity;
import deus.utils.annotations.RegisterEntityRenderer;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ThreadLocalRandom;


@RegisterEntityRenderer(renderer = BigPaperPlaneRenderer.class)
@RegisterEntity(id = "entity_big_paperplane", name = "entity_big_paperplane")
public class EntityBigPaperPlane extends EntityPaperPlane {

	/// Stable identity used to reunite a player saved while riding with the same
	/// plane entity after a world/server restart.
	private long planeKey = 0L;
	/// Once the plane has left the ground, landing and stopping breaks it.
	private boolean hasFlown = false;
	private int landedRestTicks = 0;
	private static final double LANDED_STOP_SPEED = 0.04D;
	private static final int LANDED_STOP_TICKS = 5;

	public EntityBigPaperPlane(World world) {
		super(world);
		this.setSize(1F, 1F);
	}

	@Override
	public boolean canRide() {
		return true;
	}
	public double getRideHeight() {
		return (double)this.bbHeight - 0.7;
	}
	public void positionRider() {
		if (this.passenger != null) {
			double d = Math.cos((double)this.yRot * Math.PI / 180.0) * 0.1;
			double d1 = Math.sin((double)this.yRot * Math.PI / 180.0) * 0.1;
			this.passenger.setPos(this.x + d, this.y + this.getRideHeight() + this.passenger.getRidingHeight(), this.z + d1);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.world.isClientSide || this.removed) {
			return;
		}
		if (!this.onGround) {
			this.hasFlown = true;
			this.landedRestTicks = 0;
			return;
		}
		if (!this.hasFlown) {
			this.landedRestTicks = 0;
			return;
		}
		double horizontalSpeed = Math.hypot(this.xd, this.zd);
		if (horizontalSpeed > LANDED_STOP_SPEED || Math.abs(this.yd) > LANDED_STOP_SPEED) {
			this.landedRestTicks = 0;
			return;
		}
		if (++this.landedRestTicks >= LANDED_STOP_TICKS) {
			this.landedRestTicks = 0;
			this.hurt(null, 5, DamageType.COMBAT);
		}
	}

	/// A big plane carrying its rider breaks only after it has landed and
	/// stopped, instead of shattering on the first impact with the ground.
	@Override
	protected void checkBlockImpactBreak(double impactXd, double impactYd, double impactZd) {
		if (this.onGround) {
			return;
		}
		super.checkBlockImpactBreak(impactXd, impactYd, impactZd);
	}

	@Override
	public boolean interact(@NotNull Player player) {
		if (this.passenger != null && this.passenger instanceof Player && this.passenger != player) {
			return true;
		}
		if (!this.world.isClientSide) {
			player.startRiding(this);
		}
		return true;
	}

	@Override
	public boolean hurt(Entity entity, int damage, DamageType type) {
		if (this.passenger != null) {
			this.ejectRider();
		}
		return super.hurt(entity, damage, type);
	}

	@Override
	protected ItemStack droppedPlane() {
		return planeStack(PaperworkItems.BIG_PAPERPLANE, getColor());
	}

	@Override
	public Entity ejectRider() {
		Entity entity = this.passenger;
		if (entity != null) {
			entity.fallDistance = 0;
		}
		return super.ejectRider();
	}

	public long getPlaneKey() {
		if (this.planeKey == 0L) {
			this.planeKey = ThreadLocalRandom.current().nextLong();
			if (this.planeKey == 0L) {
				this.planeKey = 1L;
			}
		}
		return this.planeKey;
	}

	@Override
	public void readAdditionalSaveData(@NotNull CompoundTag compoundTag) {
		super.readAdditionalSaveData(compoundTag);
		if (compoundTag.containsKey("PaperworkPlaneKey")) {
			this.planeKey = compoundTag.getLong("PaperworkPlaneKey");
		}
		this.hasFlown = compoundTag.getBoolean("HasFlown");
	}

	@Override
	public void addAdditionalSaveData(@NotNull CompoundTag compoundTag) {
		super.addAdditionalSaveData(compoundTag);
		compoundTag.putLong("PaperworkPlaneKey", this.getPlaneKey());
		compoundTag.putBoolean("HasFlown", this.hasFlown);
	}
}
