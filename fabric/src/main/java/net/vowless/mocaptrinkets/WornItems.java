package net.vowless.mocaptrinkets;

import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.mt1006.mocap.api.v1.extension.MocapRecordingData;
import net.mt1006.mocap.api.v1.extension.actions.MocapActionContext;
import net.mt1006.mocap.api.v1.extension.actions.MocapStateAction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Everything a player wears in these slots. Empty ones aren't saved. */
public class WornItems implements MocapStateAction
{
	private static final Map<Player, Snapshot> cache = new WeakHashMap<>();
	private final List<Entry> entries;

	private WornItems(List<Entry> entries)
	{
		this.entries = entries;
	}

	public WornItems(Reader reader)
	{
		int size = reader.readPackedInt();
		entries = new ArrayList<>(size);
		for (int i = 0; i < size; i++)
		{
			entries.add(new Entry(reader.readString(), reader.readPackedInt(), reader.readString()));
		}
	}

	/** Called every tick, so items are encoded only after something changed. */
	public static @Nullable WornItems fromEntity(Entity entity)
	{
		if (!(entity instanceof Player player)) { return null; }

		List<WornItem> items = SlotAccess.get(player);
		Snapshot last = cache.get(player);
		if (last != null && last.matches(items)) { return last.state; }

		WornItems state = new WornItems(new ArrayList<>(items.size()));
		for (WornItem item : items)
		{
			String data = encode(player, item.itemStack());
			if (data != null) { state.entries.add(new Entry(item.slot(), item.index(), data)); }
		}
		cache.put(player, new Snapshot(items.stream().map(WornItem::copy).toList(), state));
		return state;
	}

	@Override public boolean differs(MocapStateAction previousAction)
	{
		return previousAction != this && !entries.equals(((WornItems)previousAction).entries);
	}

	@Override public void write(Writer writer, MocapRecordingData recordingData)
	{
		writer.addPackedInt(entries.size());
		for (Entry entry : entries)
		{
			writer.addString(entry.slot);
			writer.addPackedInt(entry.index);
			writer.addString(entry.item);
		}
	}

	@Override public Result execute(MocapActionContext ctx)
	{
		if (!(ctx.getEntity() instanceof Player actor)) { return Result.IGNORED; }

		List<WornItem> items = new ArrayList<>(entries.size());
		for (Entry entry : entries)
		{
			ItemStack itemStack = decode(actor, entry.item);
			if (!itemStack.isEmpty()) { items.add(new WornItem(entry.slot, entry.index, itemStack)); }
		}
		SlotAccess.set(actor, items);
		return Result.OK;
	}

	private static @Nullable String encode(Player player, ItemStack itemStack)
	{
		return ItemStack.CODEC.encodeStart(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), itemStack)
				.resultOrPartial((error) -> MocapTrinkets.LOGGER.warn("Failed to save item: {}", error)).map(String::valueOf).orElse(null);
	}

	/** Empty if the item is from a mod that isn't installed. */
	private static ItemStack decode(Player actor, String data)
	{
		try
		{
			return ItemStack.CODEC.parse(actor.registryAccess().createSerializationContext(NbtOps.INSTANCE), TagParser.parseTag(data)).getOrThrow();
		}
		catch (Exception e)
		{
			MocapTrinkets.LOGGER.warn("Skipped item that can't be loaded: {}", e.getMessage());
			return ItemStack.EMPTY;
		}
	}

	private record Entry(String slot, int index, String item) {}

	private record Snapshot(List<WornItem> items, WornItems state)
	{
		private boolean matches(List<WornItem> current)
		{
			if (items.size() != current.size()) { return false; }
			for (int i = 0; i < items.size(); i++)
			{
				if (!items.get(i).matches(current.get(i))) { return false; }
			}
			return true;
		}
	}
}
