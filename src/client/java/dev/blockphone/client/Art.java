package dev.blockphone.client;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.util.*;
import java.util.List;

final class Art {
    static final int W=360,H=740;
    static final List<String> BUILTINS=List.of("Strength","Teams","Maps","Server","Notes","Clock","Calculator","App Store","Messages","Contacts","Camera","Settings");
    static final List<String> BACKS=List.of("Lagoon","Solar","Iris","Midnight");
    static final Map<String,Integer> CASES=Map.of("black",0x272831,"white",0xeeeae5,"blue",0x418bdc,"purple",0xb291ec,"silver",0xa5b2c4);
    static final int[] TOP={0xff8465,0xae72ff,0x58e4a0,0x52b5ff,0xffdb4b,0x333440,0x515666,0x5fd9ff,0x66f786,0xffb75f,0xe7ecff,0xa6aec6};
    static final int[] BOTTOM={0xe72d60,0x5c37e9,0x059d89,0x164ce9,0xf6a233,0x070812,0x1f2330,0x0757f5,0x08b656,0xf45b47,0x8890a5,0x4b5065};
    final BufferedImage image=new BufferedImage(720,1480,BufferedImage.TYPE_INT_ARGB);
    private BufferedImage back, frost;
    private String wallpaper;
    Graphics2D g;
    Color fg,muted,glass,accent;
    static final Color WHITE=Color.WHITE, INK=new Color(0x161927);

    static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setStroke(new BasicStroke(1,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
    }
    static Color alpha(Color c,int a) { return new Color(c.getRed(),c.getGreen(),c.getBlue(),a); }
    static Color rgb(int v) { return new Color(v); }
    static GradientPaint gradient(int y,int h,Color a,Color b) { return new GradientPaint(0,y,a,0,y+h,b); }
    void begin(Local l, boolean home) {
        if (!l.wallpaper.equals(wallpaper)) makeBackdrop(l.wallpaper);
        fg=l.dark?WHITE:INK;
        muted=l.dark?rgb(0xc2ccde):rgb(0x475164);
        accent=rgb(PhoneApps.themes.getOrDefault(l.theme,0x147cff));
        glass=alpha(l.dark?rgb(0x353a52):WHITE,l.tint?235:l.dark?153:169);
        g=image.createGraphics();
        smooth(g);
        g.scale(2,2);
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0,0,W,H);
        g.setComposite(AlphaComposite.SrcOver);
        Color bezel=rgb(CASES.getOrDefault(l.color,0x292938));
        round(0,0,W,H,54,gradient(0,H,bezel.brighter(),bezel.darker()));
        round(3,3,W-6,H-6,51,Color.BLACK);
        g.clip(new RoundRectangle2D.Float(8,8,W-16,H-16,90,90));
        g.drawImage(home?back:frost,0,0,W,H,null);
        if (!home) round(0,0,W,H,0,alpha(l.dark?rgb(0x0b0c1c):rgb(0xf4f6ff),l.tint?246:213));
    }

    private void makeBackdrop(String name) {
        wallpaper=name;
        back=new BufferedImage(720,1480,BufferedImage.TYPE_INT_RGB);
        g=back.createGraphics();
        g.scale(2,2);
        smooth(g);
        int[][] palettes={{0x09244b,0x178aab,0xa0fff6,0x04639a,0x191642},{0x421337,0xbc355e,0xffca75,0xef584d,0x421445},
            {0x241053,0x775ad3,0xfdb9ff,0x6b3ec8,0x191343},{0x10121d,0x414866,0xa7b9d0,0x393e57,0x090b19}};
        int[] p=palettes[Math.max(0,BACKS.indexOf(name))];
        g.setPaint(new LinearGradientPaint(0,0,90,700,new float[]{0,.38f,.63f,1},
            new Color[]{rgb(p[0]),rgb(p[1]),rgb(p[2]),rgb(p[4])}));
        g.fillRect(0,0,W,H);
        Random r=new Random(99);
        for (int i=0;i<90;i++) dot(r.nextInt(360),r.nextInt(320),r.nextInt(2)+1,alpha(WHITE,70));
        g.setPaint(new RadialGradientPaint(288,230,150,new float[]{0,1},new Color[]{alpha(rgb(p[2]),222),alpha(WHITE,0)}));
        g.fillRect(100,65,260,330);
        dot(233,172,104,gradient(172,104,alpha(WHITE,212),alpha(WHITE,12)));
        for (int i=0;i<6;i++) {
            int y=218+63*i;
            Path2D path=new Path2D.Float();
            path.moveTo(-40,y);
            path.curveTo(96,y-110+i*40,135,y+258-i*24,405,y-26+i*4);
            path.lineTo(408,760); path.lineTo(-40,760); path.closePath();
            g.setPaint(new LinearGradientPaint(0,y-20,140,y+210,new float[]{0,.36f,1},
                new Color[]{alpha(rgb(p[2]),170),rgb(i<2?p[1]:p[3]),rgb(p[4])}));
            g.fill(path);
            g.setColor(alpha(WHITE,123)); g.draw(path);
        }
        if (PhoneApps.wallpapers.containsKey(name)) PhoneApps.wallpapers.get(name).accept(g);
        g.dispose();
        frost=new BufferedImage(23,47,BufferedImage.TYPE_INT_RGB);
        var small=frost.createGraphics();
        smooth(small);
        small.drawImage(back,0,0,23,47,null);
        small.dispose();
    }

    void round(int x,int y,int w,int h,int r,Paint paint) {
        g.setPaint(paint);
        g.fillRoundRect(x,y,w,h,r*2,r*2);
    }
    void dot(int x,int y,int d,Paint paint) {
        g.setPaint(paint); g.fillOval(x,y,d,d);
    }
    void line(int x,int y,int xx,int yy,Color c,float thickness) {
        g.setStroke(new BasicStroke(thickness,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(c); g.drawLine(x,y,xx,yy);
    }
    void panel(int x,int y,int w,int h,boolean floating) {
        round(x,y+3,w,h,21,alpha(Color.BLACK,27));
        if (floating) {
            Shape clip=g.getClip();
            g.clip(new RoundRectangle2D.Float(x,y,w,h,42,42));
            g.drawImage(frost,0,0,W,H,null);
            g.setClip(clip);
        }
        round(x,y,w,h,21,floating?gradient(y,h,alpha(WHITE,55),alpha(INK,80)):glass);
        g.setPaint(gradient(y,h,alpha(WHITE,130),alpha(WHITE,32)));
        g.setStroke(new BasicStroke(.8f)); g.drawRoundRect(x,y,w,h,42,42);
    }
    void font(int size,boolean bold) {
        g.setFont(new Font(Font.SANS_SERIF,bold?Font.BOLD:Font.PLAIN,size));
    }
    int length(String s) { return g.getFontMetrics().stringWidth(s); }
    String fit(String s,int w) {
        if (length(s)<=w) return s;
        int a=0,b=s.length();
        while (a+1<b) {
            int mid=(a+b)/2;
            if (length(s.substring(0,mid)+"…")<=w) a=mid; else b=mid;
        }
        return s.substring(0,a)+"…";
    }
    void text(String s,int x,int baseline,int size,boolean bold,Color c,int w) {
        font(size,bold); g.setColor(c); g.drawString(fit(s,w),x,baseline);
    }
    void center(String s,int cx,int baseline,int size,boolean bold,Color c,int w) {
        font(size,bold); s=fit(s,w);
        g.setColor(c); g.drawString(s,cx-length(s)/2,baseline);
    }
    void icon(String name,int x,int y,int d) {
        AffineTransform start=g.getTransform();
        g.translate(x,y); g.scale(d/60.,d/60.);
        int i=BUILTINS.indexOf(name);
        Color top=i>=0?rgb(TOP[i]):rgb(PhoneApps.apps.get(name).color());
        Color bottom=i>=0?rgb(BOTTOM[i]):top.darker();
        round(0,3,60,60,16,alpha(INK,48));
        round(0,0,60,60,16,gradient(0,60,top,bottom));
        g.setPaint(gradient(0,60,alpha(WHITE,172),alpha(WHITE,32)));
        g.setStroke(new BasicStroke(1)); g.drawRoundRect(1,1,58,58,31,31);
        switch (name) {
            case "Messages" -> {
                round(9,12,42,33,17,WHITE);
                g.fillPolygon(new int[]{17,13,29},new int[]{38,50,42},3);
                for(int n=0;n<3;n++) dot(19+n*9,26,5,bottom);
            }
            case "Teams","Contacts" -> {
                if (i==1) { dot(29,12,16,alpha(WHITE,165)); round(25,29,26,15,8,alpha(WHITE,164)); }
                int dx=i==1?9:16;
                dot(dx+5,12,18,WHITE); round(dx,32,28,15,8,WHITE);
            }
            case "Strength" -> {
                g.setColor(WHITE);
                g.fillPolygon(new int[]{33,11,26,23,49,35,42},new int[]{7,33,33,54,24,24,7},7);
            }
            case "Maps" -> {
                g.setColor(WHITE); g.fillPolygon(new int[]{8,23,37,52,52,37,23,8},new int[]{17,11,17,11,43,49,43,49},8);
                line(23,12,23,42,top,2); line(37,17,37,48,top,2);
                g.setColor(rgb(0x1274ff)); g.fillPolygon(new int[]{17,42,33,28},new int[]{29,18,42,31},4);
            }
            case "Server" -> {
                for (int n=0;n<3;n++) { round(11,12+13*n,38,10,4,WHITE); dot(38,15+13*n,4,bottom); }
            }
            case "Notes" -> {
                round(12,10,36,41,6,WHITE);
                for(int n=0;n<3;n++) line(19,23+8*n,n==2?32:41,23+8*n,bottom,2);
                line(20,9,20,14,INK,3); line(40,9,40,14,INK,3);
            }
            case "Clock" -> {
                dot(7,7,46,WHITE);
                for(int n=0;n<12;n++) {
                    double t=n*Math.PI/6;
                    dot(29+(int)(19*Math.sin(t)),29+(int)(19*Math.cos(t)),2,INK);
                }
                line(30,30,30,16,INK,3); line(30,30,41,34,INK,3); line(30,30,21,42,Color.RED,1.4f);
            }
            case "Calculator" -> {
                round(10,10,40,8,4,WHITE);
                for(int n=0;n<6;n++) dot(11+n%3*14,24+n/3*14,10,n%3==2?rgb(0xffac32):rgb(0xc9cddb));
            }
            case "Camera" -> {
                round(8,17,44,30,8,INK); round(20,12,19,10,4,INK);
                dot(18,20,24,top); dot(21,23,18,INK); dot(25,25,7,rgb(0x737ac7)); dot(43,20,4,WHITE);
            }
            case "Settings" -> {
                for (int n=0;n<3;n++) {
                    int yy=16+n*14,xx=n==1?36:15;
                    line(11,yy,49,yy,WHITE,3);
                    dot(xx,yy-6,12,WHITE); dot(xx+3,yy-3,6,bottom);
                }
            }
            case "App Store" -> {
                round(12,19,36,30,7,WHITE);
                g.setStroke(new BasicStroke(3)); g.drawArc(22,10,16,20,0,180);
                line(30,27,30,41,bottom,3); line(23,34,37,34,bottom,3);
            }
            default -> center(name.substring(0,1),30,41,28,true,WHITE,48);
        }
        g.setTransform(start);
    }
}
