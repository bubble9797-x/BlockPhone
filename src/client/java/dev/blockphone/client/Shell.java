package dev.blockphone.client;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import dev.blockphone.Data.*;
import static dev.blockphone.client.Art.*;

abstract class Shell implements PhoneApps.Page {
    static final String HOME="Home", LOCK="Lock", CONTROL="Control Centre", RECENT="Recent", ALERTS="Notifications";
    static final Set<String> ONLINE=Set.of("Messages","Contacts","Server","Teams","Strength");
    record Target(Rectangle rect,Runnable action) {}
    record Face(UUID id,int x,int y) {}
    final List<Target> targets=new ArrayList<>();
    final List<Face> heads=new ArrayList<>();
    final List<String> recent=new ArrayList<>(), notices=new ArrayList<>();
    final Art a=new Art();
    final Local l;
    final Bridge bridge;
    View v;
    String page, section="", toast="", prompt="", draft="";
    Consumer<String> submit,autosave;
    long toastUntil, transition, closing, lastFrame, nextFrame;
    int scroll,maxScroll,y,downX,downY,slide,homePage;
    boolean dirty=true, locked, dragging;
    String header;
    Shell(Local local,Bridge bridge) {
        this.l=local; this.bridge=bridge;
        locked=l.lock;
        page=locked?LOCK:HOME;
        transition=System.currentTimeMillis();
    }
    abstract void app();
    abstract void resetApp();
    abstract void onTick();
    abstract String timer();
    abstract void backApp();
    static long now() { return System.currentTimeMillis(); }
    static String time(long ms) {
        return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"));
    }
    static String date() { return LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.ENGLISH)); }
    boolean allowed(String app) { return v==null || v.policy.enabled(app); }
    boolean online() { return v!=null && v.self!=null; }
    void act(String op,UUID key,String text) {
        bridge.send(new Action(op,key==null?"":key.toString(),text));
    }
    void act(String op) { act(op,null,""); }
    void sync(View data) {
        View old=v;
        v=data;
        if (online()) {
            if (!v.notice.isBlank()) toast(v.notice);
            if (old!=null && old.self!=null && v.policy.notifications) {
                long since=old.self.messages.isEmpty()?old.self.lastRead:old.self.messages.getLast().time();
                for (Message m:v.self.messages) if (m.time()>since && !v.id.equals(m.from()) && !v.self.silent.contains(m.from()) && !l.denied.contains("Messages") && !l.hidden.contains("Messages"))
                    notifyUser("Message from "+name(m.from()));
                if (!old.announcement.equals(v.announcement) && !v.announcement.isBlank()) notifyUser(v.announcement);
                if (!old.self.requests.containsAll(v.self.requests)) notifyUser("New contact request");
                if (!old.invites.keySet().containsAll(v.invites.keySet())) notifyUser("Team invitation");
            }
        }
        dirty=true;
    }
    String name(UUID id) { return v.self.nicknames.getOrDefault(id,v.names.getOrDefault(id,"Player")); }
    void toast(String text) { toast=text; toastUntil=now()+2200; dirty=true; }
    public void notifyUser(String text) {
        notices.addFirst(text);
        if (notices.size()>30) notices.removeLast();
        if (!l.quiet) { toast(text); bridge.alert(text); }
    }
    void open(String next) {
        if (!next.equals(page)) resetApp();
        page=next;
        locked=page.equals(LOCK);
        section=""; scroll=0; submit=null; autosave=null;
        if (BUILTINS.contains(next) || PhoneApps.apps.containsKey(next)) {
            recent.remove(next); recent.addFirst(next);
            if (recent.size()>8) recent.removeLast();
        }
        transition=now(); dirty=true;
    }
    void sub(String value) { section=value; scroll=0; dirty=true; transition=now(); }
    void back() {
        if (submit!=null) { submit=null; autosave=null; dirty=true; }
        else if (!section.isEmpty()) backApp();
        else if (page.equals(HOME) || locked) close();
        else open(HOME);
    }
    void close() {
        l.save();
        if (!animated()) bridge.close(); else closing=now();
    }
    boolean animated() { return l.transitions && !l.reduced; }
    void press(int x,int y) { downX=x; downY=y; dragging=true; }
    void release(int x,int y) {
        if (!dragging || closing>0) return;
        dragging=false;
        int dx=x-downX,dy=y-downY;
        if (submit==null && (Math.abs(dx)>45 || Math.abs(dy)>37)) {
            if (dy< -38 && (locked || downY>640)) open(!locked && dy< -186?RECENT:HOME);
            else if (!locked && dy>45 && downY<85) open(downX<180?ALERTS:CONTROL);
            else if (!locked && Math.abs(dx)>Math.abs(dy)) {
                if (page.equals(HOME)) { homePage=Math.max(0,homePage+(dx<0?1:-1)); dirty=true; }
                else if (dx>0) back();
            } else wheel(dy/35.);
            return;
        }
        for (int i=targets.size()-1;i>=0;i--) {
            Target t=targets.get(i);
            if (t.rect.contains(x,y)) {
                t.action.run();
                dirty=true; l.dirty=true; return;
            }
        }
        if (x<0 || x>=W || y<0 || y>=H) close();
    }
    void wheel(double amount) {
        scroll=Math.clamp(scroll-(int)(amount*40),0,maxScroll);
        dirty=true;
    }
    void type(String s) {
        if (submit!=null && draft.length()+s.length()<=2048) {
            draft+=s;
            if (autosave!=null) autosave.accept(draft);
            dirty=l.dirty=true;
        }
    }
    boolean key(int key,boolean control,boolean shift) {
        if (key==256) { back(); return true; }
        if (submit==null) return false;
        if (key==259 && !draft.isEmpty()) {
            draft=draft.substring(0,draft.offsetByCodePoints(draft.length(),-1));
            type("");
        } else if (key==257 || key==335) { if (shift) type("\n"); else commit(); }
        else if (control && key==86) type(bridge.clipboard());
        else if (control && key==65) { draft=""; type(""); }
        return true;
    }
    public void ask(String title,String initial,Consumer<String> accept) {
        prompt=title; draft=initial; submit=accept; autosave=null; dirty=true;
    }
    void commit() {
        var fn=submit; submit=null; autosave=null;
        if (fn!=null) fn.accept(draft.strip());
        dirty=l.dirty=true;
    }
    void hit(int x,int y,int w,int h,Runnable run) { targets.add(new Target(new Rectangle(x,y,w,h),run)); }
    public void title(String value) { header=value; }
    void heading(String s) {
        a.text(s,31,y+21,13,true,a.muted,294); y+=32;
    }
    public void button(String label,Runnable action) { row(label,"",action); }
    void row(String label,String detail,Runnable action) { row(label,detail,null,action); }
    void row(String label,String detail,UUID face,Runnable action) {
        int h=detail.isEmpty()?45:61;
        if (y+h>105 && y<694) {
            a.panel(21,y,318,h,false);
            int x=37;
            if (face!=null) {
                a.round(34,y+11,35,35,9,a.accent);
                a.center(label.isBlank()?"?":label.substring(0,1),51,y+35,16,true,WHITE,30);
                if (y>=102 && y+48<691) heads.add(new Face(face,34,y+11));
                x=80;
            }
            a.text(label,x,y+(detail.isEmpty()?28:25),16,true,a.fg,307-x);
            if (!detail.isEmpty()) a.text(detail,x,y+45,13,false,a.muted,315-x);
            if (action!=null) {
                a.text("›",314,y+(h/2)+7,23,false,a.muted,18);
                hit(21,Math.max(y,106),318,Math.min(y+h,690)-Math.max(106,y),action);
            }
        }
        y+=h+7;
    }
    List<String> lines(String s,int width,int size) {
        a.font(size,false);
        List<String> out=new ArrayList<>();
        for (String part:s.split("\n",-1)) {
            while (a.length(part)>width) {
                int idx=Math.max(1,a.fit(part,width).length()-1);
                int space=part.lastIndexOf(' ',idx);
                if (space>idx/2) idx=space;
                out.add(part.substring(0,idx)); part=part.substring(idx).stripLeading();
            }
            out.add(part);
        }
        return out;
    }
    public void text(String value) {
        var lines=lines(value,280,15);
        int h=lines.size()*21+23;
        if(y+h>=106 && y<690) {
            a.panel(21,y,318,h,false);
            int pos=y+26;
            for (String line:lines) { if (pos>=100 && pos<712) a.text(line,37,pos,15,false,a.fg,281); pos+=21; }
        }
        y+=h+7;
    }
    void toggle(String label,boolean state,Runnable run) { row(label,state?"On":"Off",run); }
    void pill(String label,int x,int y,int w,Runnable run) {
        a.round(x,y,w,39,20,a.accent); a.center(label,x+w/2,y+25,15,true,WHITE,w-14);
        hit(x,y,w,39,run);
    }
    void tick() {
        onTick();
        if (closing>0 && now()-closing>160) { closing=0; bridge.close(); }
        if (toastUntil!=0 && now()>toastUntil) { toastUntil=0; dirty=true; }
    }
    boolean draw() {
        long t=now();
        boolean moving=animated() && (t-transition<205 || closing>0);
        if (!dirty && t<nextFrame && !moving) return false;
        if (!dirty && t-lastFrame<29) return false;
        lastFrame=t; nextFrame=t+(moving?30:page.equals("Clock")?100:1000);
        dirty=false;
        targets.clear(); heads.clear();
        boolean home=locked || page.equals(HOME);
        a.begin(l,home);
        if (moving) {
            float delta=Math.clamp((t-transition)/200f,0,1);
            slide=closing!=0?(int)(H*Math.pow((t-closing)/180.,2)):(int)(48*Math.pow(1-delta,3));
            a.g.translate(0,slide);
        } else slide=0;
        if (locked) lock();
        else if (home) home();
        else content();
        bar(home?WHITE:a.fg);
        a.round(121,716,118,5,3,home?WHITE:a.fg);
        hit(70,695,220,41,()->open(HOME));
        if (submit!=null) dialog();
        a.g.dispose();
        return true;
    }

    void content() {
        Shape clip=a.g.getClip();
        a.g.clipRect(12,106,336,584);
        y=110-scroll;
        header=page;
        if (!allowed(page) && !page.equals("Settings") && !page.equals("App Store")) text("This app is disabled by the server.");
        else if (l.denied.contains(page)) text("Permission is off. Open Settings to allow this app.");
        else if (ONLINE.contains(page) && !online()) text("Unavailable here. This app needs a server running BlockPhone with space for your profile.");
        else if (online() && v.policy.battery && v.self.battery<=0 && !page.equals("Settings"))
            text("Battery empty. Close your phone to recharge.");
        else app();
        maxScroll=Math.max(0,y+scroll-683);
        if (scroll>maxScroll) { scroll=maxScroll; dirty=true; }
        a.g.setClip(clip);
        if (maxScroll>0) a.round(343,117+(int)(483.*scroll/maxScroll),3,78,2,a.muted);
        a.round(22,59,40,38,20,a.glass);
        a.center("‹",42,86,29,false,a.fg,33);
        hit(14,53,54,49,this::back);
        a.text(header,74,86,24,true,a.fg,260);
    }
    void bar(Color color) {
        boolean banner=toastUntil>now();
        if (!banner) {
            a.text(time(now()),38,37,14,true,color,68);
            for (int i=0;i<4;i++) a.round(260+i*5,34-i*3,3,4+i*3,1,online()?color:alpha(color,90));
            a.round(286,25,28,13,4,alpha(color,100));
            int power=online() && v.policy.battery?v.self.battery:100;
            a.round(288,27,power*24/100,9,3,power<20?Color.RED:color);
            a.round(315,29,2,5,1,color);
            a.round(120,18,120,27,15,Color.BLACK);
            String status=timer();
            a.dot(131,28,7,online()?rgb(0x47ebab):rgb(0xffac42));
            a.center(status.isEmpty()?"BlockPhone":status,186,36,11,true,WHITE,90);
        } else {
            a.round(25,15,310,37,18,Color.BLACK);
            a.center(toast,180,39,14,true,WHITE,284);
        }
        if (!locked) {
            hit(10,8,224,44,()->open(ALERTS));
            hit(234,8,116,44,()->open(CONTROL));
        }
    }
    void lock() {
        a.center(date(),180,144,19,true,WHITE,300);
        a.center(time(now()),180,226,79,true,WHITE,315);
        a.panel(43,526,274,72,true);
        a.center(online()?"Connected":"Local mode",180,554,17,true,WHITE,250);
        a.center(notices.size()+" notifications",180,579,14,false,WHITE,250);
        a.center("Tap or swipe up to unlock",180,681,15,true,WHITE,300);
        hit(10,52,340,650,()->open(HOME));
    }
    void home() {
        a.panel(26,68,308,131,true);
        a.text(date().toUpperCase(Locale.ROOT),45,98,14,true,WHITE,260);
        a.text(time(now()),42,157,51,true,WHITE,216);
        a.text(online()?v.policy.name:"Local mode",46,181,14,false,WHITE,251);
        a.icon("Clock",250,101,60);
        if (!l.hidden.contains("Clock")) hit(26,68,308,131,()->open("Clock"));
        var list=new ArrayList<>(BUILTINS.subList(0,8));
        list.addAll(PhoneApps.apps.keySet());
        list.removeAll(l.hidden);
        homePage=Math.clamp(homePage,0,Math.max(0,(list.size()-1)/12));
        for(int i=0;i<12 && homePage*12+i<list.size();i++) tile(list.get(homePage*12+i),i%4,225+i/4*100,true);
        a.panel(26,531,308,49,true);
        String[] nav={"Recent","Alerts","Controls"};
        for (int i=0;i<3;i++) {
            String dest=List.of(RECENT,ALERTS,CONTROL).get(i);
            a.center(nav[i],79+i*101,561,14,true,WHITE,93);
            hit(26+i*102,531,102,49,()->open(dest));
            if(i<2) a.line(128+i*101,546,128+i*101,565,alpha(WHITE,100),1);
        }
        List<String> dock=new ArrayList<>(BUILTINS.subList(8,12));
        dock.removeAll(l.hidden);
        a.panel(22,607,316,88,true);
        for(int i=0;i<dock.size();i++) tile(dock.get(i),i,621,false);
    }
    void tile(String name,int col,int top,boolean label) {
        int x=34+col*78;
        a.icon(name,x,top,58);
        if(label) {
            a.center(name,x+29,top+78,13,true,alpha(INK,190),78);
            a.center(name,x+29,top+77,13,true,WHITE,78);
        }
        hit(x-7,top-6,72,label?91:71,()->open(name));
        if (name.equals("Messages") && online()) {
            long n=v.self.messages.stream().filter(m -> v.self.unread(m,v.id)).count();
            if (n>0) { a.dot(x+42,top-5,23,rgb(0xf02c55)); a.center(""+n,x+53,top+11,12,true,WHITE,22); }
        }
    }
    void dialog() {
        heads.clear(); targets.clear();
        a.round(0,0,W,H,0,alpha(INK,152));
        a.round(21,160,318,397,31,l.dark?rgb(0x202433):rgb(0xf4f7ff));
        a.text(prompt,42,202,18,true,a.fg,279);
        a.round(38,220,284,222,14,a.glass);
        var lines=lines(draft+"│",258,16);
        int pos=246;
        for(int i=Math.max(0,lines.size()-9);i<lines.size();i++) {
            a.text(lines.get(i),51,pos,16,false,a.fg,259); pos+=22;
        }
        a.center("Shift + Enter for a new line",180,467,13,false,a.muted,281);
        pill(autosave==null?"Cancel":"Close",40,488,132,this::back);
        pill("Done",187,488,132,this::commit);
    }
}
