package dev.blockphone.client;

import java.util.*;
import java.util.List;
import java.nio.file.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import dev.blockphone.*;
import dev.blockphone.Data.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.*;

public final class PhoneClient implements ClientModInitializer, Bridge {
    private static final Minecraft MC=Minecraft.getInstance();
    private KeyMapping open;
    static Phone phone;
    private long ticks;
    private Path images;
    private String cachedName="";
    private BufferedImage cached;
    private List<String> names;
    static int shutter;
    private boolean requested;
    @Override public void onInitializeClient() {
        open=Platform.bind();
        Phones.open=this::show;
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->reset());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->reset());
        ClientPlayNetworking.registerGlobalReceiver(Wire.Reply.TYPE,(reply,ctx)->{
            if (phone==null) return;
            try {
                View view=FilesStore.JSON.fromJson(reply.json(),View.class);
                if (view!=null && view.policy!=null && view.id.equals(MC.player.getUUID()) && view.self!=null &&
                    view.self.messages.size()<=250 && view.names.size()<=2200) phone.sync(view);
            } catch (RuntimeException ignored) { phone.toast("Invalid phone data"); }
        });
    }
    private void reset() {
        if (phone!=null) phone.l.save();
        phone=null;
        requested=false;
        cached=null; cachedName=""; names=null; shutter=0;
    }
    private void init() {
        String world=MC.getSingleplayerServer()!=null ?
            MC.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString() :
            MC.getCurrentServer()==null?"local":MC.getCurrentServer().ip;
        var scope=UUID.nameUUIDFromBytes((MC.player.getUUID()+"@"+world).getBytes(StandardCharsets.UTF_8));
        Path dir=MC.gameDirectory.toPath().resolve("blockphone").resolve(scope.toString());
        images=dir.resolve("photos");
        phone=new Phone(Local.load(dir),this);
        phone.act("sync");
    }
    private void show(String color) {
        if (MC.player==null || MC.level==null) return;
        if (phone==null) init();
        if (color!=null) {
            phone.l.color=color;
            if (phone.animated()) {
                var held=MC.player.getMainHandItem();
                if (held.getItem()!=Phones.ITEMS.get(color)) held=MC.player.getOffhandItem();
                if (held.getItem()==Phones.ITEMS.get(color)) MC.player.getCooldowns().addCooldown(held,10);
            }
        }
        phone.closing=0;
        phone.open(phone.l.lock?Shell.LOCK:Shell.HOME);
        Platform.screen(new PhoneScreen(phone));
        phone.act("sync");
    }
    private void tick(Minecraft client) {
        if (client.player==null || client.level==null) return;
        if (phone==null) init();
        ticks++;
        while (open.consumeClick()) {
            if (Platform.screen()==null) show(null);
            else if (Platform.screen() instanceof PhoneScreen) phone.close();
        }
        if (Platform.screen() instanceof PhoneScreen) {
            if (ticks%80==0) phone.act("sync");
            if (shutter>0 && --shutter==0) snap();
        } else shutter=0;
        if (!requested && ticks%20==0) phone.act("sync");
        if (ticks%4==0 && phone.locationAllowed() && client.player.onGround() && !client.player.isSpectator()) {
            var pos=client.player.blockPosition().below();
            var c=client.level.getBlockState(pos).getMapColor(client.level,pos);
            if (c!=MapColor.NONE) phone.l.explore(here(),c.calculateARGBColor(MapColor.Brightness.NORMAL));
        }
        if (ticks%100==0) phone.l.save();
        phone.tick();
    }

    public Place here() {
        var pos=MC.player.blockPosition();
        return new Place(MC.level.dimension().identifier().toString(),pos.getX(),pos.getY(),pos.getZ());
    }
    public long worldTime() { return Platform.time(); }
    public void send(Action a) {
        if(ClientPlayNetworking.canSend(Wire.Request.TYPE)) {
            ClientPlayNetworking.send(new Wire.Request(a));
            requested=true;
        }
    }
    public void close() { if (Platform.screen() instanceof PhoneScreen) Platform.screen(null); }
    public String clipboard() { return MC.keyboardHandler.getClipboard(); }
    public void alert(String text) {
        if (MC.player==null || phone==null) return;
        if (!(Platform.screen() instanceof PhoneScreen)) Platform.notice(Component.literal("BlockPhone · "+text));
        if (phone.l.volume>0 && !phone.l.quiet) Platform.sound(SoundEvent.createVariableRangeEvent(
            Phones.id(phone.l.sound.equals("tap")?"tap":"drop")),phone.l.volume/100f);
    }
    public void capture() { shutter=phone.l.overlay?28:5; }
    private void snap() {
        Phone current=phone;
        Path dest=images.resolve("Photo-"+System.currentTimeMillis()+".png");
        Screenshot.takeScreenshot(Platform.target(),image->{
            try (image) {
                Files.createDirectories(dest.getParent());
                image.writeToFile(dest);
                MC.execute(()->{
                    if (phone==current) { names=null; phone.toast("Photo saved"); }
                });
            } catch (IOException ex) { MC.execute(()->current.toast("Unable to save photo")); }
        });
    }
    public List<String> photos() {
        if (names!=null) return names;
        if (!Files.isDirectory(images)) return List.of();
        try(var files=Files.list(images)) {
            names=files.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)).map(p->p.getFileName().toString())
                .filter(n->n.matches("Photo-[0-9]+\\.png")).sorted(Comparator.reverseOrder()).toList();
            return names;
        } catch (IOException ex) { return List.of(); }
    }
    public BufferedImage photo(String name) {
        if (cachedName.equals(name)) return cached;
        if (!photos().contains(name)) return null;
        try {
            cached=ImageIO.read(images.resolve(name).toFile());
            cachedName=name; return cached;
        } catch (IOException ex) { return null; }
    }
    public void delete(String name) {
        if (!photos().contains(name)) return;
        try {
            Files.deleteIfExists(images.resolve(name));
            cachedName=""; cached=null; names=null;
        } catch(IOException ex) { phone.toast("Unable to delete photo"); }
    }
}
