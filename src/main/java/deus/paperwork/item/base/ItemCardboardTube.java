package deus.paperwork.item.base;

import deus.utils.annotations.RegisterItemModel;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.core.item.material.ToolMaterial;
import net.minecraft.core.item.tool.ItemToolSword;

@RegisterItemModel(model = ItemModelStandard.class)
public class ItemCardboardTube extends ItemToolSword {
	public ItemCardboardTube(String translationKey, String namespaceId, int id, ToolMaterial material) {
		super(translationKey, namespaceId, id, material);
	}
}
