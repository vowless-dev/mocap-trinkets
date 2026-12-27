package net.vowless.mocaptrinkets.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class TestEvents implements ClientModInitializer
{
	@Override public void onInitializeClient()
	{
		TestSlots.register();
		ClientTickEvents.END_CLIENT_TICK.register((minecraft) -> SlotTest.clientTick());
		ServerTickEvents.END_SERVER_TICK.register(SlotTest::serverTick);
	}
}
