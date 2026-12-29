package dev.blockphone;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.fabricmc.fabric.api.resource.conditions.v1.*;
import com.mojang.serialization.MapCodec;

public final class Phones {
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static Consumer<String> open = color -> {};
    static final ResourceConditionType<Crafting> CRAFT = ResourceConditionType.create(
        id("crafting"), MapCodec.unit(new Crafting()));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("blockphone", path);
    }

    static void register() {
        ResourceConditions.register(CRAFT);
        for (String color : List.of("black","white","purple","blue","silver")) {
            var key = ResourceKey.create(Registries.ITEM, id("phone_" + color));
            Item phone = new Item(new Item.Properties().setId(key).stacksTo(1)) {
                @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
                    if (level.isClientSide()) open.accept(color);
                    return InteractionResult.SUCCESS;
                }
            };
            ITEMS.put(color, Registry.register(BuiltInRegistries.ITEM, key, phone));
        }
    }
}
