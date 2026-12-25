package deus.utils.initializers;

import deus.utils.annotations.RegisterItemModel;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.core.item.Item;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.reflections.Reflections;

import java.util.ArrayList;
import java.util.List;

public class ItemModelInitializer {
	private static final Logger LOGGER = LogManager.getLogger("paperwork");

	public static void initialize(String prefix, net.minecraft.client.render.item.model.ItemModelDispatcher dispatcher) {
		Reflections reflections = new Reflections(prefix);
		for (Class<?> clazz : reflections.getTypesAnnotatedWith(RegisterItemModel.class)) {
			RegisterItemModel annotation = clazz.getAnnotation(RegisterItemModel.class);
			if (annotation != null && Item.class.isAssignableFrom(clazz)) {
				try {
					List<Item> items = findItemInstances(clazz);
					if (items.isEmpty()) {
						LOGGER.warn("No instance found for item -> {}", clazz.getSimpleName());
						continue;
					}
					for (Item item : items) {
						ItemModel model = annotation.model()
							.getDeclaredConstructor(Item.class)
							.newInstance(item);
						dispatcher.addDispatch(model);
						LOGGER.info("@Registered ItemModel for item -> {}", clazz.getName());
					}
				} catch (Exception e) {
					LOGGER.error("Failed to register ItemModel for item -> {}", clazz.getSimpleName(), e);
				}
			}
		}
	}

	private static List<Item> findItemInstances(Class<?> clazz) {
		List<Item> found = new ArrayList<>();
		for (Item item : Item.itemsList) {
			if (item != null && item.getClass() == clazz) {
				found.add(item);
			}
		}
		return found;
	}
}
