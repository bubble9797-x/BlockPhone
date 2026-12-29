package dev.blockphone.client;

import java.util.*;
import java.util.List;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.awt.*;
import java.awt.image.BufferedImage;
import dev.blockphone.Data.*;
import static dev.blockphone.client.Art.*;

final class Phone extends Shell {
    final Local.Calculator calc=new Local.Calculator();
    Local.Note note;
    String folder="", photo="", query="",thread="",topic="";
    UUID selected;
    Set<UUID> members=new LinkedHashSet<>();
    long watchStart,elapsed,deadline;
    Phone(Local l,Bridge bridge) { super(l,bridge); }

    void resetApp() {
        selected=null; query=""; members.clear();
        note=null; photo=folder=thread=topic="";
    }
    void backApp() {
        if(section.equals("note") && !folder.isEmpty()) sub("folder");
        else if(section.equals("chat") && page.equals("Contacts")) sub("person");
        else sub("");
    }
    void onTick() {
        if (deadline>0 && deadline<=now()) { deadline=0; notifyUser("Timer complete"); }
    }
    String timer() { return deadline>0?duration(deadline-now()+999):""; }
    static String duration(long ms) {
        long sec=Math.max(0,ms)/1000;
        return String.format(Locale.ROOT,"%02d:%02d:%02d",sec/3600,sec/60%60,sec%60);
    }
    void app() {
        if (section.equals("chat") && online()) { chat(); return; }
        switch(page) {
            case "Settings", CONTROL -> settings();
            case "App Store" -> store();
            case "Calculator" -> calculator();
            case "Clock" -> clock();
            case "Notes" -> notes();
            case "Maps" -> maps();
            case "Camera" -> camera();
            case "Strength" -> strength();
            case "Teams" -> teams();
            case "Server" -> server();
            case "Messages" -> messages();
            case "Contacts" -> contacts();
            case RECENT -> {
                if (recent.isEmpty()) text("Open an app to find it here.");
                for(String item:recent) if (!l.hidden.contains(item)) button(item,()->open(item));
                if (!recent.isEmpty()) button("Clear recent apps",recent::clear);
            }
            case ALERTS -> {
                if (notices.isEmpty()) text("No new notifications");
                for (String message:notices) text(message);
                if (!notices.isEmpty()) button("Clear notifications",notices::clear);
            }
            default -> { if(PhoneApps.apps.containsKey(page)) PhoneApps.apps.get(page).render().accept(this); }
        }
    }

    static String cycle(String selected,Collection<String> choices) {
        var list=new ArrayList<>(choices);
        return list.get((list.indexOf(selected)+1)%list.size());
    }
    void settings() {
        toggle("Dark appearance",l.dark,()->l.dark=!l.dark);
        toggle("Do not disturb",l.quiet,()->l.quiet=!l.quiet);
        row("Volume",l.volume+"%",()->{l.volume=(l.volume+20)%120; bridge.alert("Volume "+l.volume+"%");});
        if (page.equals(CONTROL)) {
            button("Lock phone",()->open(LOCK));
            if (permitted("Camera")) button("Open camera",()->open("Camera"));
            button("All settings",()->open("Settings"));
            return;
        }
        row("Alert sound",l.sound,()->{l.sound=l.sound.equals("tap")?"drop":"tap"; bridge.alert("Alert preview");});
        var backs=new ArrayList<>(BACKS); backs.addAll(PhoneApps.wallpapers.keySet());
        row("Wallpaper",l.wallpaper,()->l.wallpaper=cycle(l.wallpaper,backs));
        row("Case",l.color,()->l.color=cycle(l.color,List.of("black","white","purple","blue","silver")));
        row("Accent",l.theme,()->l.theme=cycle(l.theme,PhoneApps.themes.keySet()));
        toggle("Tint glass",l.tint,()->l.tint=!l.tint);
        toggle("Start locked",l.lock,()->l.lock=!l.lock);
        heading("ACCESSIBILITY");
        row("Screen height",l.scale+"%",()->l.scale=l.scale>=98?70:l.scale+4);
        toggle("Reduce motion",l.reduced,()->l.reduced=!l.reduced);
        toggle("Transitions",l.transitions,()->l.transitions=!l.transitions);
        heading("PERMISSIONS");
        for(String app:List.of("Camera","Maps","Contacts","Messages","Strength","Teams")) {
            toggle(app,!l.denied.contains(app),()->{
                if (!l.denied.remove(app)) {
                    l.denied.add(app);
                    if (online() && v.sharing && (app.equals("Teams") || app.equals("Maps"))) act("unshare");
                }
            });
        }
        if (online()) {
            heading("SERVER PRIVACY");
            toggle("Contacts-only messages",v.self.privateInbox,()->act("inbox"));
            toggle("Hide online status",v.self.hideStatus,()->act("status"));
            toggle("List my strength",v.self.listStrength,()->act("leader"));
            if (v.sharing) button("Stop location sharing",()->act("unshare"));
        }
    }
    void store() {
        text("Manage built-in apps and extensions from your installed mods. Nothing is downloaded.");
        List<String> apps=new ArrayList<>(BUILTINS);
        apps.addAll(PhoneApps.apps.keySet());
        apps.removeAll(List.of("Settings","App Store"));
        for(String app:apps) row(app,!allowed(app)?"Server disabled":l.hidden.contains(app)?"Install":"Installed · Tap to remove",
            !allowed(app)?null:()->{
                if (!l.hidden.remove(app)) {
                    l.hidden.add(app);
                    if (online() && v.sharing && (app.equals("Teams") || app.equals("Maps"))) act("unshare");
                }
            });
    }
    void calculator() {
        a.round(22,y,316,98,24,alpha(INK,189));
        a.text(calc.op,41,y+32,20,true,WHITE,240);
        a.font(35,true);
        String result=a.fit(calc.display,275);
        a.text(result,320-a.length(result),y+76,35,true,WHITE,279);
        y+=114;
        String[] keys={"AC","±","%","÷","7","8","9","×","4","5","6","−","1","2","3","+","0",".","="};
        for (int i=0;i<keys.length;i++) {
            String key=keys[i];
            int col=i%4+(i>=17?1:0),xx=25+79*col,yy=y+i/4*70,w=i==16?150:70;
            a.round(xx,yy,w,61,28,col==3?rgb(0xf18d20):i<3?rgb(0x768097):rgb(0x373745));
            a.center(key,xx+w/2,yy+39,24,true,WHITE,w);
            hit(xx,Math.max(yy,106),w,Math.min(690,yy+61)-Math.max(106,yy),()->calc.press(key,l.history));
        }
        y+=357;
        heading("HISTORY");
        for(String entry:l.history) text(entry);
        if(!l.history.isEmpty()) button("Clear history",l.history::clear);
    }
    void clock() {
        long t=(bridge.worldTime()+6000)%24000;
        row("Local time",LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),null);
        row("World time",String.format(Locale.ROOT,"%02d:%02d",t/1000,t%1000*60/1000),null);
        heading("STOPWATCH");
        long total=elapsed+(watchStart==0?0:now()-watchStart);
        a.center(duration(total)+"."+total/100%10,180,y+48,38,true,a.fg,300);
        y+=70;
        button(watchStart==0?"Start":"Pause",()->{
            if (watchStart==0) watchStart=now();
            else { elapsed+=now()-watchStart; watchStart=0; }
        });
        button("Reset",()->{watchStart=0; elapsed=0;});
        heading("TIMER");
        if (deadline>0) row(timer(),"Cancel timer",()->deadline=0);
        else button("Set timer",()->ask("Time in seconds","60",s->{
            try { deadline=now()+1000L*Math.clamp(Integer.parseInt(s),1,86400); }
            catch (NumberFormatException e) { toast("Enter a number of seconds"); }
        }));
    }

    void edit() {
        ask("Edit note",note.body,s->{ note.body=s; note.checked.clear(); });
        autosave=s->{note.body=s; note.checked.clear();};
    }
    void notes() {
        if (section.equals("note")) {
            title(note.folder);
            button("Edit",this::edit);
            if (note.checklist) {
                String[] lines=note.body.split("\n");
                for (int i=0;i<lines.length;i++) {
                    int n=i;
                    button((note.checked.contains(i)?"✓  ":"○  ")+lines[i],()->{
                        if (!note.checked.remove(n)) note.checked.add(n);
                    });
                }
            } else text(note.body);
            toggle("Checklist",note.checklist,()->note.checklist=!note.checklist);
            if (locationAllowed()) button("Insert coordinates",()->{
                String value=note.body+"\n"+bridge.here().label();
                if(value.length()<=2048) note.body=value;
            });
            row("Folder",note.folder,()->ask("Folder name",note.folder,s->{
                if (!s.isBlank()) note.folder=s; folder="";
            }));
            button("Delete note",()->sub("delete"));
        } else if(section.equals("delete")) {
            button("Confirm deletion",()->{l.notes.remove(note); sub("");});
        } else {
            if (section.isEmpty()) folder="";
            button("+  New note",()->{
                note=new Local.Note();
                if(!folder.isEmpty()) note.folder=folder;
                l.notes.addFirst(note); sub("note"); edit();
            });
            if (folder.isEmpty()) {
                l.notes.stream().map(n->n.folder).distinct().forEach(f->button(f,()->{folder=f; sub("folder");}));
                heading("ALL NOTES");
            } else title(folder);
            for(var n:l.notes) if (folder.isEmpty() || folder.equals(n.folder))
                row(n.body.isBlank()?"Untitled":n.body.split("\n",-1)[0],n.checklist?"Checklist":n.folder,()->{note=n;sub("note");});
        }
    }
    boolean locationAllowed() {
        return !l.denied.contains("Maps") && allowed("Maps") && (v==null || v.policy.dimensions.contains(bridge.here().dimension()));
    }
    void maps() {
        Place p=bridge.here();
        if (!locationAllowed()) { text("Mapping is unavailable in this dimension."); return; }
        row("Your position",p.label(),null);
        a.round(22,y,316,226,20,rgb(0x18202c));
        for(int i=-15;i<=15;i++) a.line(180+i*10,y+10,180+i*10,y+216,rgb(0x232f3c),1);
        var cells=l.terrain.getOrDefault(p.dimension(),Map.of());
        for(int z=-10;z<=10;z++) for(int x=-15;x<=15;x++) {
            Integer c=cells.get((p.x()+x)+","+(p.z()+z));
            if(c!=null) a.round(175+x*10,y+108+z*10,10,10,0,rgb(c));
        }
        for(Place mark:l.pins.values()) if(mark.dimension().equals(p.dimension()) && Math.abs(mark.x()-p.x())<=15 && Math.abs(mark.z()-p.z())<=10)
            a.dot(176+10*(mark.x()-p.x()),y+109+10*(mark.z()-p.z()),9,rgb(0xffc14a));
        a.dot(173,y+106,14,WHITE); a.dot(176,y+109,8,a.accent);
        a.text("N",34,y+25,14,true,WHITE,25); y+=234;
        button("Save waypoint",()->ask("Waypoint name","",s->{if (!s.isBlank()) l.pins.put(s,p);}));
        if (online() && v.team!=null && v.policy.teamSharing)
            button("Share current waypoint",()->ask("Send to team chat","Meet here",s->act("pin",null,s)));
        heading("SAVED · TAP TO REMOVE");
        l.pins.forEach((n,m)->row(n,m.label(),()->l.pins.remove(n)));
    }
    void camera() {
        if (section.equals("photo")) {
            BufferedImage image=bridge.photo(photo);
            if (image!=null) {
                int h=Math.min(330,312*image.getHeight()/image.getWidth());
                int w=image.getWidth()*h/image.getHeight();
                a.g.drawImage(image,180-w/2,y,w,h,null); y+=h+12;
            } else text("Photo unavailable");
            toggle("Favourite",l.stars.contains(photo),()->{ if (!l.stars.remove(photo)) l.stars.add(photo); });
            button("Delete photo",()->sub("delete"));
        } else if (section.equals("delete")) {
            button("Confirm deletion",()->{ bridge.delete(photo); l.stars.remove(photo); sub(""); });
        } else {
            button("Take a photo",bridge::capture);
            toggle("Viewfinder overlay",l.overlay,()->l.overlay=!l.overlay);
            heading("ON THIS DEVICE");
            var photos=new ArrayList<>(bridge.photos());
            photos.sort(Comparator.comparing(n->!l.stars.contains(n)));
            for(String name:photos) button((l.stars.contains(name)?"★  ":"")+name,()->{photo=name; sub("photo");});
            if(photos.isEmpty()) text("Your photos will appear here.");
        }
    }

    void strength() {
        Profile p=v.self;
        if (v.external || v.policy.standaloneStrength) {
            row("Strength     "+v.level+" / "+v.maximum,v.external?"Server integration":"Standalone progression",null);
            a.round(29,y+4,302,10,5,a.glass);
            a.round(29,y+4,(int)Math.clamp(302.*v.level/Math.max(v.maximum,1),0,302),10,5,a.accent);
            y+=30;
        } else text("Strength progression is off. This server has no active strength provider.");
        row(p.kills+" kills     "+p.deaths+" deaths","K/D  "+String.format(Locale.ROOT,"%.2f",p.kills/(double)Math.max(1,p.deaths)),null);
        v.stats.forEach((k,s)->row(k,s,null));
        if (v.policy.leaderboard && (v.external || v.policy.standaloneStrength)) {
            toggle("Join leaderboard",p.listStrength,()->act("leader"));
            heading("LEADERBOARD");
            v.leaders.forEach((id,score)->row(name(id),score+" strength",id,null));
        }
        if (!v.history.isEmpty()) {heading("RECENT CHANGES"); v.history.forEach(this::text);}
    }
    void server() {
        row(v.policy.name,v.count+" online",null);
        if (v.policy.serverStats) row("Visible directory",v.names.size()+" players",null);
        info("ANNOUNCEMENTS",v.announcement);
        info("EVENTS",v.policy.events);
        info("RULES",v.policy.rules);
        info("STAFF",v.policy.staff);
        info("LINKS",v.policy.links);
        v.info.forEach(this::info);
    }
    void info(String title,String value) {
        if (value!=null && !value.isBlank()) { heading(title); text(value); }
    }
    void person(UUID id,Runnable run) {
        String label=(page.equals("Messages")?unreadLabel(id.toString()):"")+name(id);
        row((v.self.favourites.contains(id)?"★  ":"")+label,v.online.contains(id)?"Online":"Offline or private",id,run);
    }
    void contacts() {
        Profile p=v.self;
        if (section.equals("person")) {
            UUID id=selected;
            title(name(id));
            if (!p.blocked.contains(id)) {
                if (p.requests.contains(id)) {
                    button("Accept contact",()->act("approve",id,""));
                    button("Decline",()->act("reject",id,""));
                } else if (!p.contacts.contains(id)) button("Request contact",()->act("request",id,""));
                else {
                    toggle("Favourite",p.favourites.contains(id),()->act("favourite",id,""));
                    row("Nickname",name(id),()->ask("Nickname",name(id),s->act("nickname",id,s)));
                    button("Remove contact",()->act("remove",id,""));
                }
                if (v.policy.messaging && permitted("Messages")) button("Message",()->conversation(id.toString(),name(id)));
                toggle("Mute",p.silent.contains(id),()->act("silent",id,""));
            }
            toggle("Block",p.blocked.contains(id),()->act("block",id,""));
            button("Report player",()->ask("Reason for staff","",s->act("report",id,s)));
            return;
        }
        row("Search",query.isBlank()?"Username":query,()->ask("Search by username",query,s->query=s));
        if (!p.requests.isEmpty()) heading("REQUESTS");
        for(UUID id:p.requests) person(id,()->{ selected=id; sub("person"); });
        heading("CONTACTS & DIRECTORY");
        v.names.keySet().stream().filter(id->!id.equals(v.id) && (v.names.get(id)+" "+name(id)).toLowerCase(Locale.ROOT)
            .contains(query.toLowerCase(Locale.ROOT))).sorted(Comparator.comparingInt(id->p.favourites.contains(id)?0:p.contacts.contains(id)?1:2))
            .forEach(id->person(id,()->{selected=id;sub("person");}));
    }
    boolean permitted(String name) { return allowed(name) && !l.denied.contains(name) && !l.hidden.contains(name); }
    long unread(String id) {
        return v.self.messages.stream().filter(m->m.thread().equals(id) && v.self.unread(m,v.id)).count();
    }
    String unreadLabel(String id) {
        long count=unread(id);
        return count==0?"":"● "+count+"  ";
    }
    void conversation(String id,String label) {
        thread=id; topic=label; sub("chat");
        if (unread(id)>0) act("read",null,id);
    }
    void chat() {
        title(topic);
        if (!permitted("Messages") || !v.policy.messaging) { text("Messaging is disabled."); return; }
        boolean team=thread.startsWith("t:"),group=thread.startsWith("g:");
        UUID id=UUID.fromString(team || group?thread.substring(2):thread);
        if ((team && !id.equals(v.self.team)) || (group && !v.groups.containsKey(id))) {
            text("You are no longer in this conversation."); return;
        }
        button("Write a message",()->ask("Message · 240 characters","",s->{
            if (!s.isBlank() && s.length()<=240) act(team?"teamChat":group?"groupChat":"dm",id,s);
            else toast("Enter 1–240 characters");
        }));
        if(group) button(v.groups.get(id).owner.equals(v.id)?"Disband group":"Leave group",()->{act("quitGroup",id,"");sub("");});
        for(Message m:v.self.messages.reversed()) if (m.thread().equals(thread)) {
            heading((m.from().equals(v.id)?"You":name(m.from()))+"   ·   "+time(m.time()));
            text(m.text());
        }
    }
    void messages() {
        if (!v.policy.messaging) { text("Messaging is disabled on this server."); return; }
        if (section.equals("group")) {
            title("New group");
            if (v.self.contacts.isEmpty()) text("First add a contact in Contacts.");
            else {
                if (!members.isEmpty()) button("Create with "+members.size()+" contacts",()->ask("Group name","",s->{
                    act("group",null,s+"|"+String.join(",",members.stream().map(UUID::toString).toList())); sub("");
                }));
                for(UUID id:v.self.contacts) toggle(name(id),members.contains(id),()->{if(!members.remove(id)) members.add(id);});
            }
            return;
        }
        button("+  New group",()->{members.clear(); sub("group");});
        if (v.team!=null && permitted("Teams")) button(unreadLabel("t:"+v.self.team)+v.team.name,()->conversation("t:"+v.self.team,v.team.name));
        v.groups.forEach((id,g)->row(unreadLabel("g:"+id)+g.name,g.people.size()+" members",()->conversation("g:"+id,g.name)));
        heading("DIRECT");
        var threads=new LinkedHashSet<UUID>();
        for(Message m:v.self.messages.reversed()) if(!m.thread().contains(":")) {
            try { threads.add(UUID.fromString(m.thread())); } catch(IllegalArgumentException ignored) {}
        }
        threads.addAll(v.self.contacts); threads.addAll(v.names.keySet());
        for(UUID id:threads) if (!id.equals(v.id) && !v.self.blocked.contains(id))
            person(id,()->conversation(id.toString(),name(id)));
        if (threads.size()<=1) text("Players appear after joining this server.");
    }
    void teams() {
        Group g=v.team;
        if (g==null) {
            button("Create team",()->ask("Team name","",s->act("create",null,s)));
            v.invites.forEach((id,n)->{
                heading(n); button("Accept",()->act("accept",id,"")); button("Decline",()->act("decline",id,""));
            });
            return;
        }
        title(g.name);
        if (section.equals("invite")) {
            title("Invite player");
            v.names.keySet().stream().filter(id->!g.people.contains(id))
                .forEach(id->person(id,()->{act("invite",id,""); sub("");}));
            if(v.names.size()==g.people.size()) text("No other players in the directory.");
            return;
        }
        if (section.equals("leave")) { button("Confirm "+(g.owner.equals(v.id)?"disband":"leave"),()->{act("leave");sub("");}); return; }
        row(g.people.size()+" / "+v.policy.teamLimit+" members",v.teamKills+" kills · "+v.teamDeaths+" deaths",null);
        info("ANNOUNCEMENT",g.announcement);
        if (permitted("Messages") && v.policy.messaging) button("Team chat",()->conversation("t:"+v.self.team,g.name));
        if (g.manages(v.id)) {
            button("Post announcement",()->ask("Announcement",g.announcement,s->act("bulletin",null,s)));
            button("Invite player",()->sub("invite"));
        }
        if (v.policy.teamSharing && permitted("Maps")) {
            toggle("Share my live position",v.sharing,()->act(v.sharing?"unshare":"share"));
            v.locations.forEach((id,p)->row(name(id),p.label(),id,null));
        }
        heading("ROSTER");
        for(UUID id:g.people) {
            boolean owner=g.owner.equals(id),officer=g.officers.contains(id);
            row(name(id),owner?"Owner":officer?"Officer":"Member",id,null);
            if (g.owner.equals(v.id) && !owner) {
                button(officer?"Demote":"Promote",()->act("officer",id,""));
                button("Remove "+name(id),()->act("kick",id,""));
            }
        }
        button(g.owner.equals(v.id)?"Disband team":"Leave team",()->sub("leave"));
    }
}
