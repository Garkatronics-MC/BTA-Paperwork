package deus.paperwork.support;

import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.world.World;

/// An employee whose body teleports to the next navigation target instead of
/// pathfinding: the task state machine is what is under test, and the real
/// navigator would drag in the mod bootstrap and run asynchronously.
public final class TestEmployee extends MobEmployee {

	public TestEmployee(World world) {
		super(world);
	}

	@Override
	public void navigateTo(double x, double y, double z) {
		this.x = x + 0.5;
		this.y = y;
		this.z = z + 0.5;
	}

	@Override
	public void stopMoving() {}
}
