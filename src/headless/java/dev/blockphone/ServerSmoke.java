package dev.blockphone;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

public final class ServerSmoke implements DedicatedServerModInitializer {
    @Override public void onInitializeServer() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!server.isDedicatedServer()) throw new AssertionError("Expected dedicated server");
            for (String color:Phones.ITEMS.keySet()) {
                var key=ResourceKey.create(Registries.RECIPE,Phones.id("phone_"+color));
                if (server.getRecipeManager().byKey(key).isPresent()!=BlockPhone.rules.crafting)
                    throw new AssertionError("Recipe visibility mismatch for "+color);
            }
            if (Phones.ITEMS.size()!=5) throw new AssertionError("Unexpected handset count");
            System.out.println("BlockPhone headless startup and recipe checks passed");
            server.halt(false);
        });
    }
}
