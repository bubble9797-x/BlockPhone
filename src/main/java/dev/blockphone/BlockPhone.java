package dev.blockphone;

import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import dev.blockphone.api.BlockPhoneApi;
import dev.blockphone.Data.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.commands.arguments.EntityArgument;
import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.StringArgumentType.*;

public final class BlockPhone implements ModInitializer {
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("blockphone.json");
    public static volatile Policy rules = Policy.load(CONFIG);
    private static Service service;
    private static final Map<UUID,Long> active = new HashMap<>();
    private static final Map<UUID,String> alerts = new HashMap<>();
    private static long ticks;

    @Override public void onInitialize() {
        Phones.register();
        Crafting.networking();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            service = new Service(server.getWorldPath(LevelResource.ROOT).resolve("blockphone/data.json"),
                rules,System::currentTimeMillis);
            BlockPhoneApi.bind((id,text) -> server.execute(() -> {
                if (server.getPlayerList().getPlayer(id)!=null) {
                    alerts.put(id,text);
                    service.refresh.add(id);
                }
            }));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            BlockPhoneApi.bind((id,text) -> {});
            service.saveNow();
            service = null;
            alerts.clear();
            active.clear();
        });
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server) -> {
            var player = handler.getPlayer();
            service.join(player.getUUID(),player.getGameProfile().name());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server) -> {
            UUID id = handler.getPlayer().getUUID();
            if (service==null) return;
            service.logout(id);
            active.remove(id);
            alerts.remove(id);
            service.saveNow();
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity,source) -> {
            if (entity instanceof ServerPlayer victim)
                service.death(victim.getUUID(),source.getEntity() instanceof ServerPlayer killer ? killer.getUUID() : null);
        });
        ServerPlayNetworking.registerGlobalReceiver(Wire.Request.TYPE,(packet,context) -> {
            ServerPlayer player = context.player();
            UUID id = player.getUUID();
            if (!service.allow(id) || context.server().getPlayerList().getPlayer(id)!=player) return;
            Action a = packet.action();
            if ("sync".equals(a.op()) || "hello".equals(a.op())) {
                if ("sync".equals(a.op())) active.put(id,ticks);
                service.refresh.add(id);
            } else if ("close".equals(a.op())) active.remove(id);
            else {
                String result = service.act(id,a,position(player));
                service.refresh.add(id);
                alerts.put(id,result);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(BlockPhone::tick);
        commands();
    }

    private static Place position(ServerPlayer p) {
        var pos = p.blockPosition();
        return new Place(p.level().dimension().identifier().toString(),pos.getX(),pos.getY(),pos.getZ());
    }

    private static void tick(MinecraftServer server) {
        ticks++;
        if (ticks%1200==0) service.prune();
        if (ticks%100==0) service.saveNow();
        if (ticks%4!=0) return;
        if (rules.battery) for (var p : server.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            if (active.getOrDefault(id,-200L)+150>=ticks) {
                if (ticks%(12L*rules.batteryMinutes)==0) service.battery(id,-1);
            } else if (ticks%100==0 && service.db.users.containsKey(id) && service.db.users.get(id).battery<100)
                service.battery(id,1);
        }
        for (UUID id : service.refresh) {
            var p = server.getPlayerList().getPlayer(id);
            if (p==null || !ServerPlayNetworking.canSend(p,Wire.Reply.TYPE)) continue;
            Set<UUID> online = server.getPlayerList().getPlayers().stream()
                .filter(o -> o==p || (!o.isSpectator() && !o.isInvisibleTo(p) && o.broadcastToPlayer(p)))
                .map(ServerPlayer::getUUID).collect(Collectors.toSet());
            View v = service.view(id,online,other -> {
                var o = server.getPlayerList().getPlayer(other);
                return o==null || (o!=p && !PlayerLookup.tracking(o).contains(p)) ? null : position(o);
            });
            v.notice = alerts.getOrDefault(id,"");
            alerts.remove(id);
            String json = FilesStore.JSON.toJson(v);
            if (json.length()<=Wire.Reply.LIMIT) ServerPlayNetworking.send(p,new Wire.Reply(json));
        }
        service.refresh.clear();
    }

    private static void commands() {
        CommandRegistrationCallback.EVENT.register((dispatcher,access,env) -> {
            var root = literal("blockphone").requires(hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
            root.then(literal("help").executes(c -> {
                c.getSource().sendSuccess(() -> Component.literal("/blockphone give <player> [colour] · reload · announce <text> · reset|mute|unmute <player> · debug · reports"),false);
                return 1;
            }));
            root.then(literal("reload").executes(c -> {
                rules = Policy.load(CONFIG);
                service.reload(rules);
                c.getSource().getServer().getPlayerList().getPlayers().forEach(p -> service.refresh.add(p.getUUID()));
                c.getSource().sendSuccess(() -> Component.literal("BlockPhone reloaded. Use /reload for recipes."),true);
                return 1;
            }));
            root.then(literal("announce").then(argument("text",Crafting.text(true)).executes(c -> {
                String message = getString(c,"text");
                if (message.isBlank() || message.length()>300) return 0;
                service.admin("announce",null,message);
                for (var p : c.getSource().getServer().getPlayerList().getPlayers())
                    BlockPhoneApi.notify(p.getUUID(),message);
                return 1;
            })));
            for (String op : List.of("reset","mute","unmute")) {
                root.then(literal(op).then(argument("player",EntityArgument.player()).executes(c -> {
                    var target = EntityArgument.getPlayer(c,"player");
                    if (!service.db.users.containsKey(target.getUUID())) return 0;
                    service.admin(op,target.getUUID(),"");
                    service.refresh.add(target.getUUID());
                    c.getSource().sendSuccess(() -> Component.literal(op+" · "+target.getGameProfile().name()),true);
                    return 1;
                })));
            }
            root.then(literal("give").then(argument("player",EntityArgument.player())
                .executes(c -> give(EntityArgument.getPlayer(c,"player"),"black"))
                .then(argument("colour",Crafting.text(false)).executes(c -> give(EntityArgument.getPlayer(c,"player"),getString(c,"colour"))))));
            root.then(literal("debug").executes(c -> {
                c.getSource().sendSuccess(() -> Component.literal("Schema "+service.db.schema+" · "+service.db.users.size()
                    +" profiles · "+service.db.teams.size()+" teams · "+service.db.reports.size()+" reports"),false);
                return 1;
            }));
            root.then(literal("reports").executes(c -> {
                service.db.reports.reversed().stream().limit(10).forEach(r -> c.getSource().sendSuccess(
                    () -> Component.literal(r.reporter()+" → "+r.subject()+" · "+r.reason()),false));
                return 1;
            }));
            dispatcher.register(root);
        });
    }
    private static int give(ServerPlayer target, String color) {
        var item = Phones.ITEMS.get(color);
        if (item==null) return 0;
        ItemStack stack = new ItemStack(item);
        if (!target.addItem(stack)) return 0;
        return 1;
    }
}
