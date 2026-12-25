package deus.paperwork.entity.donut;

import deus.paperwork.entity.base.EntityFood;
import deus.paperwork.entity.pigeon.MobPigeonRenderer;
import deus.utils.annotations.RegisterEntity;
import deus.utils.annotations.RegisterEntityRenderer;
import net.minecraft.core.util.collection.NamespaceID;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static deus.paperwork.Paperwork.MOD_ID;

@RegisterEntityRenderer(renderer = EntityDonutRenderer.class)
@RegisterEntity(id = "donut", name = "donut")
public class EntityDonut extends EntityFood {
	public EntityDonut(@Nullable World world) {
		super(world);
		textureIdentifier = NamespaceID.fromPool("paperwork", "donut");
		sound = "paperwork:entity.donut.eaten";
		setSize(0.3f, 0.3f);
	}


	@Override
	protected void defineSynchedData() {
		// The texture variant slot is defined by TexturedEntity's constructor.
	}
}
