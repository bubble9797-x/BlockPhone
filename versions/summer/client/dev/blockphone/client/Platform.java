package dev.blockphone.client;

import net.minecraft.client.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.blockphone.Phones;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

abstract class Platform extends Screen {
    private static final Minecraft MC=Minecraft.getInstance();
    private static final Identifier TEXTURE=Phones.id("desktop");
    private DynamicTexture texture;
    Platform() { super(Component.literal("BlockPhone")); }
    static KeyMapping bind() {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.blockphone.open",80,
            KeyMapping.Category.register(Phones.id("phone"))));
    }
    static Screen screen() { return MC.gui.screen(); }
    static void screen(Screen s) { MC.gui.setScreen(s); }
    static RenderTarget target() { return MC.gameRenderer.mainRenderTarget(); }
    static long time() { return MC.level.getDefaultClockTime(); }
    static void notice(Component message) { MC.player.sendOverlayMessage(message); }
    static void sound(SoundEvent sound,float volume) {
        MC.getSoundManager().play(SimpleSoundInstance.forUI(sound,1f,volume));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        if (PhoneClient.shutter==0) super.extractBackground(g,mx,my,delta);
    }
    void dispose() {
        if(texture==null) return;
        MC.getTextureManager().release(TEXTURE);
        texture=null;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        var s=(PhoneScreen)this;
        if (PhoneClient.shutter>0) {
            if (PhoneClient.shutter>5) {
                for(int i=1;i<3;i++) {
                    g.fill(width*i/3,0,width*i/3+1,height,0x55ffffff);
                    g.fill(0,height*i/3,width,height*i/3+1,0x55ffffff);
                }
            }
            return;
        }
        boolean changed=s.frame();
        if (texture==null) {
            texture=new DynamicTexture("BlockPhone",720,1480,false);
            MC.getTextureManager().register(TEXTURE,texture);
            changed=true;
        }
        if (changed) { s.pixels(texture.getPixels()); texture.upload(); }
        g.fill(0,0,width,height,0x49202a40);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,TEXTURE,
            s.x,s.y,0f,0f,s.w,s.h,720,1480,720,1480);
        for(var f:s.phone().heads) {
            var player=MC.getConnection()==null?null:MC.getConnection().getPlayerInfo(f.id());
            if(player!=null) PlayerFaceExtractor.extractRenderState(g,player.getSkin(),
                s.x+f.x()*s.w/360,s.y+(f.y()+s.phone().slide)*s.h/740,35*s.w/360);
        }
    }
}
