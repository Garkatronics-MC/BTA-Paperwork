package deus.paperwork.support;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.Global;
import net.minecraft.core.MinecraftAccessor;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.entity.SkinVariantList;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Items;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.ProgressListener;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.provider.ChunkProvider;
import net.minecraft.core.world.pos.ChunkPosc;
import net.minecraft.core.world.pos.TilePosc;
import net.minecraft.core.world.save.DimensionData;
import net.minecraft.core.world.save.LevelData;
import net.minecraft.core.world.save.LevelStorage;
import net.minecraft.core.world.save.PlayerIO;
import net.minecraft.core.world.saveddata.SavedDataStorage;
import net.minecraft.core.world.settings.WorldConfiguration;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/// A minimal loaded overworld for tests: chunks are created on demand and kept
/// in memory, so blocks and tile entities can be placed without a save file.
///
/// Creating an instance initializes the item/block/dimension registries (once)
/// and the skin accessor MobEmployee needs.
public final class TestWorld extends World {

	private static boolean initialized = false;

	/// The stacks the world dropped: the test world records them instead of
	/// creating entity items (which need game rules the fixture does not set).
	public final List<ItemStack> dropped = new ArrayList<>();

	@Override
	public EntityItem dropItem(TilePosc pos, ItemStack stack) {
		dropped.add(stack.copy());
		return null;
	}

	public TestWorld() {
		this(new MemoryStorage());
	}

	private TestWorld(MemoryStorage storage) {
		super(storage, storage.config, Dimension.OVERWORLD);
	}

	/// Fills the registries the game would initialize on startup.
	public static synchronized void initGame() {
		if (initialized) return;
		initialized = true;

		Items.init();
		Blocks.init();
		Dimension.init();

		Global.accessor = (MinecraftAccessor) Proxy.newProxyInstance(
			TestWorld.class.getClassLoader(),
			new Class<?>[]{MinecraftAccessor.class},
			(proxy, method, args) -> switch (method.getName()) {
				case "getSkinVariantList" -> new SkinVariantList() {
					@Override public String getSkinReference(String user, String model, int variant) { return "0"; }
					@Override public int nextSkinVariant(String user, int current) { return 0; }
				};
				case "getMinecraftDir" -> new File(".");
				case "getMinecraftVersion" -> "test";
				case "getAutosaveTimer" -> 0;
				default -> null;
			});
	}

	@Override public void setLightningFlicker(int ticks) {}

	@Override protected ChunkProvider createChunkProvider(LevelStorage storage) {
		Map<Long, Chunk> chunks = new HashMap<>();
		return new ChunkProvider() {
			@Override public boolean isChunkLoaded(ChunkPosc pos) { return true; }
			@Override public Chunk provideChunk(ChunkPosc pos, boolean load) {
				long key = (((long) pos.x()) << 32) ^ (pos.z() & 0xffffffffL);
				return chunks.computeIfAbsent(key, k -> new Chunk(TestWorld.this, pos.x(), pos.z()));
			}
			@Override public Chunk prepareChunk(ChunkPosc pos, boolean load) { return provideChunk(pos, load); }
			@Override public void regenerateChunk(ChunkPosc pos) {}
			@Override public void populate(ChunkPosc pos) {}
			@Override public void setCurrentChunkOver(ChunkPosc pos) {}
			@Override public boolean saveChunks(boolean save, ProgressListener listener) { return true; }
			@Override public boolean tick() { return true; }
			@Override public boolean canSave() { return false; }
			@Override public String getInfoString() { return "test"; }
			@Override public void unloadAllChunks() {}
		};
	}

	private static final class MemoryStorage implements LevelStorage, PlayerIO {
		final WorldConfiguration config = new WorldConfiguration();

		MemoryStorage() {
			initGame();
		}

		@Override public LevelData getLevelData() { return new LevelData(0L, "test"); }
		@Override public CompoundTag getLevelDataRaw() { return new CompoundTag(); }
		@Override public void checkSessionLock() {}
		@Override public net.minecraft.core.world.chunk.ChunkLoader getChunkLoader(Dimension dimension) { return null; }
		@Override public void saveLevelDataAndPlayerData(LevelData data, List<Player> players) {}
		@Override public void saveLevelData(LevelData data) {}
		@Override public void saveLevelDataRaw(CompoundTag tag) {}
		@Override public DimensionData getDimensionData(Dimension dimension) { return new DimensionData(dimension, config); }
		@Override public DimensionData getDimensionDataOrDefault(Dimension dimension) { return getDimensionData(dimension); }
		@Override public CompoundTag getDimensionDataRaw(Dimension dimension) { return new CompoundTag(); }
		@Override public void saveDimensionData(int id, DimensionData data) {}
		@Override public void saveDimensionDataRaw(int id, CompoundTag tag) {}
		@Override public PlayerIO getPlayerFileData() { return this; }
		@Override public CompoundTag getPlayerData(String name, UUID uuid) { return new CompoundTag(); }
		@Override public File getDataFile(String name) { return new File(name); }
		@Override public SavedDataStorage getSavedDataStorage() { return null; }
		@Override public void save(Player player) {}
		@Override public void load(Player player) {}
	}
}
