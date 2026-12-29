package dev.blockphone;

import net.fabricmc.fabric.api.resource.conditions.v1.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

record Crafting() implements ResourceCondition {
    public ResourceConditionType<?> getType() { return Phones.CRAFT; }
    public boolean test(net.minecraft.resources.RegistryOps.RegistryInfoLookup lookup) {
        return BlockPhone.rules.crafting;
    }
    static com.mojang.brigadier.arguments.ArgumentType<String> text(boolean greedy) {
        return greedy ? com.mojang.brigadier.arguments.StringArgumentType.greedyString() : com.mojang.brigadier.arguments.StringArgumentType.word();
    }
    static void networking() {
        PayloadTypeRegistry.serverboundPlay().register(Wire.Request.TYPE, Wire.Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Wire.Reply.TYPE, Wire.Reply.CODEC);
    }
}
