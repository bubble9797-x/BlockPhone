package dev.blockphone.client;

import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import dev.blockphone.Phones;

public final class GameSmoke implements FabricClientGameTest {
    public void runTest(ClientGameTestContext context) {
        try (var world=context.worldBuilder().create()) {
            context.waitFor(mc -> mc.player!=null && mc.level!=null && Platform.screen()==null,600);
            world.getServer().runOnServer(server -> {
                var player=server.getPlayerList().getPlayers().getFirst();
                player.addItem(new net.minecraft.world.item.ItemStack(Phones.ITEMS.get("purple")));
            });
            context.waitTicks(22);
            context.takeScreenshot("handset");
            context.runOnClient(mc -> mc.gameMode.useItem(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND));
            context.waitForScreen(PhoneScreen.class);
            exercise(context);
        }
        if (!Boolean.getBoolean("blockphone.test.dedicated")) return;
        var options=new java.util.Properties();
        options.setProperty("server-ip","127.0.0.1");
        options.setProperty("view-distance","4");
        options.setProperty("simulation-distance","4");
        try (var server=context.worldBuilder().createServer(options); var connection=server.connect()) {
            context.waitFor(mc -> mc.player!=null && mc.level!=null && Platform.screen()==null,600);
            context.waitTicks(24);
            context.getInput().holdKeyFor(80,3);
            context.waitForScreen(PhoneScreen.class);
            exercise(context);
        }
    }

    private static void exercise(ClientGameTestContext c) {
        c.waitTicks(25);
        c.waitFor(mc -> PhoneClient.phone!=null,200);
        c.waitForScreen(PhoneScreen.class);
        c.waitFor(mc -> PhoneClient.phone.online(),400);
        c.waitTicks(16);
        c.takeScreenshot("lock");
        c.runOnClient(mc -> {
            var phone=PhoneClient.phone;
            phone.press(175,650);
            phone.release(175,650);
            if (!phone.page.equals(Shell.HOME)) throw new AssertionError("Unlock failed");
        });
        c.waitTicks(20);
        c.takeScreenshot("home");
        for (String app : Art.BUILTINS) {
            c.runOnClient(mc -> PhoneClient.phone.open(app));
            c.waitTicks(9);
            if (app.equals("Calculator") || app.equals("Settings") || app.equals("Maps")) c.takeScreenshot(app);
        }
        c.runOnClient(mc -> {
            var p=PhoneClient.phone;
            p.act("create",null,"Aurora");
            p.open("Teams");
        });
        c.waitFor(mc -> PhoneClient.phone.v.team!=null,200);
        c.waitTicks(10);
        c.takeScreenshot("teams");
        c.runOnClient(mc -> {
            PhoneClient.phone.open("Camera");
            PhoneClient.phone.bridge.capture();
        });
        c.waitFor(mc -> !PhoneClient.phone.bridge.photos().isEmpty(),300);
        c.runOnClient(mc -> Platform.screen(null));
        c.waitTicks(6);
        c.runOnClient(mc -> Phones.open.accept("blue"));
        c.waitTicks(16);
        c.runOnClient(mc -> Platform.screen(null));
    }
}
