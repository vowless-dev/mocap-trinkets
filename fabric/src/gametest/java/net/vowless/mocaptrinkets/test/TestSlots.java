package net.vowless.mocaptrinkets.test;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.emi.trinkets.api.SlotAttributes;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketItem;
import dev.emi.trinkets.api.TrinketsApi;
import dev.emi.trinkets.api.client.TrinketRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Items and slots of Trinkets for the test. */
public class TestSlots
{
	static final String HEAD = "head/hat", BACK = "chest/back", RING = "hand/ring", SPECIAL = "chest/special";
	static final boolean COSMETICS = false; // Trinkets has no cosmetic slots and can't hide them
	static final List<String> DRAWN = List.of("[head/hat0]", "[chest/back0, head/hat0]", "[chest/back0]");
	static Item CROWN, PACK;
	static final Map<Integer, TreeSet<String>> rendered = new ConcurrentHashMap<>();
	static volatile int actorTicks = 0, playerTicks = 0;

	static void register()
	{
		CROWN = Registry.register(BuiltInRegistries.ITEM, new ResourceLocation("mocap_trinkets_test:crown"), new TestTrinket());
		PACK = Registry.register(BuiltInRegistries.ITEM, new ResourceLocation("mocap_trinkets_test:pack"), new TestTrinket());
		for (Item item : new Item[] {CROWN, PACK})
		{
			TrinketRendererRegistry.registerRenderer(item, (stack, slot, model, poses, buffers, light, entity, limbAngle, limbDistance, tickDelta, animation, headYaw, headPitch) ->
			{
				rendered.computeIfAbsent(entity.getId(), (id) -> new TreeSet<>()).add(slot.inventory().getSlotType().getGroup() + "/" + slot.inventory().getSlotType().getName() + slot.index());
				draw(stack.getItem() == CROWN, poses, buffers, light);
			});
		}
	}

	static Map<String, ItemStack> worn(Player player)
	{
		Map<String, ItemStack> map = new TreeMap<>();
		TrinketsApi.getTrinketComponent(player).ifPresent((component) -> component.getInventory().forEach((group, slots) -> slots.forEach((slot, inventory) ->
		{
			for (int i = 0; i < inventory.getContainerSize(); i++)
			{
				if (!inventory.getItem(i).isEmpty()) { map.put(group + "/" + slot + i, inventory.getItem(i)); }
			}
		})));
		return map;
	}

	static boolean hasSlot(Player player, String slot)
	{
		String[] names = slot.split("/");
		return TrinketsApi.getTrinketComponent(player).orElseThrow().getInventory().getOrDefault(names[0], Map.of()).containsKey(names[1]);
	}

	static void put(ServerPlayer player, String slot, int index, boolean cosmetic, ItemStack stack)
	{
		String[] names = slot.split("/");
		TrinketsApi.getTrinketComponent(player).orElseThrow().getInventory().get(names[0]).get(names[1]).setItem(index, stack);
	}

	static void toggleFromClient(String slot, int index) {}

	static Map<String, String> dataPack()
	{
		return Map.of("data/trinkets/slots/chest/special.json", "{ \"icon\": \"trinkets:gui/slots/ring\" }",
				"data/trinkets/entities/special.json", "{ \"entities\": [\"player\"], \"slots\": [\"chest/special\"] }");
	}

	/** Gives health and two more rings. */
	static class TestTrinket extends TrinketItem implements Trinket
	{
		TestTrinket() { super(new Item.Properties().stacksTo(1)); }

		@Override public void tick(ItemStack stack, SlotReference slot, LivingEntity entity)
		{
			if (entity.level().isClientSide()) { return; }
			if (entity.getClass() == ServerPlayer.class) { playerTicks++; }
			else { actorTicks++; }
		}

		@Override public Multimap<Attribute, AttributeModifier> getModifiers(ItemStack stack, SlotReference slot, LivingEntity entity, UUID id)
		{
			Multimap<Attribute, AttributeModifier> map = HashMultimap.create();
			if (this != CROWN) { return map; }
			map.put(Attributes.MAX_HEALTH, new AttributeModifier(id, "test", 4.0, AttributeModifier.Operation.ADDITION));
			SlotAttributes.addSlotModifier(map, RING, id, 2.0, AttributeModifier.Operation.ADDITION);
			return map;
		}
	}

	/** Gold on the head, diamond on the back. */
	static void draw(boolean crown, PoseStack poses, MultiBufferSource buffers, int light)
	{
		poses.pushPose();
		poses.translate(0.0f, crown ? -0.75f : 0.3f, crown ? 0.0f : 0.35f);
		poses.mulPose(Axis.XP.rotationDegrees(180.0f));
		poses.scale(0.8f, 0.8f, 0.8f);
		Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(crown ? Items.GOLD_BLOCK : Items.DIAMOND_BLOCK), ItemDisplayContext.FIXED,
				light, OverlayTexture.NO_OVERLAY, poses, buffers, Minecraft.getInstance().level, 0);
		poses.popPose();
	}
}
