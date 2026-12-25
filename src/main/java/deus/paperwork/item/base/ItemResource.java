package deus.paperwork.item.base;

import deus.utils.annotations.RegisterItemModel;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.core.item.Item;

@RegisterItemModel(model = ItemModelStandard.class)
public class ItemResource extends Item {
	public ItemResource(String translationKey, String namespaceId, int id) {
		super(translationKey, namespaceId, id);
	}
}
