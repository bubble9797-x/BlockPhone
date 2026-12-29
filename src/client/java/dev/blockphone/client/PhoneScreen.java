package dev.blockphone.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import java.awt.image.DataBufferInt;
import com.mojang.blaze3d.platform.NativeImage;

final class PhoneScreen extends Platform {
    private final Phone ui;
    int x,y,w,h;
    PhoneScreen(Phone ui) { this.ui=ui; ui.dirty=true; }

    boolean frame() {
        h=Math.max(1,Math.min(height*ui.l.scale/100,width*Art.H/Art.W));
        w=Math.max(1,h*Art.W/Art.H);
        x=(width-w)/2; y=(height-h)/2;
        return ui.draw();
    }
    void pixels(NativeImage target) {
        int[] argb=((DataBufferInt)ui.a.image.getRaster().getDataBuffer()).getData();
        for (int row=0,i=0;row<1480;row++) for (int col=0;col<720;col++) target.setPixel(col,row,argb[i++]);
    }
    Phone phone() { return ui; }
    private int px(double v) { return (int)Math.floor((v-x)*Art.W/w); }
    private int py(double v) { return (int)Math.floor((v-y)*Art.H/h); }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button()==1) ui.back(); else ui.press(px(e.x()),py(e.y()));
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if(e.button()==0) ui.release(px(e.x()),py(e.y()));
        return true;
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy) { ui.wheel(dy); return true; }
    @Override public boolean keyPressed(KeyEvent e) {
        return ui.key(e.key(),(e.modifiers()&10)!=0,(e.modifiers()&1)!=0) || super.keyPressed(e);
    }
    @Override public boolean charTyped(CharacterEvent e) {
        if (!Character.isISOControl(e.codepoint())) ui.type(e.codepointAsString());
        return true;
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() {
        try {
            ui.act("close");
            ui.l.save();
        } finally { dispose(); super.removed(); }
    }
}
