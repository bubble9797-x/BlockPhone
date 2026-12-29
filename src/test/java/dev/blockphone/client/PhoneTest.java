package dev.blockphone.client;

import dev.blockphone.*;
import dev.blockphone.Data.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PhoneTest implements Bridge {
    @TempDir Path dir;
    public Place here() { return new Place("minecraft:overworld",22,73,47); }
    public void send(Action action) {}
    public long worldTime() { return 1000; }
    public void alert(String s) {}
    public String clipboard() { return ""; }
    public void capture() {}
    public List<String> photos() {return List.of();}
    public void delete(String s) {}
    public BufferedImage photo(String n) {return null;}
    public void close() {}
    @Test void rendersOfflineAndOnlineInBothThemes() throws Exception {
        var l=Local.load(dir);
        l.reduced=true;
        var p=new Phone(l,this);
        p.draw(); p.press(155,520); p.release(155,520);
        assertEquals(Shell.HOME,p.page);
        Path previews=Path.of("build","previews");
        Files.createDirectories(previews);
        for(boolean dark:List.of(true,false)) {
            l.dark=dark;
            var screens=new ArrayList<>(Art.BUILTINS);
            screens.addAll(List.of(Shell.LOCK,Shell.HOME,Shell.ALERTS,Shell.RECENT,Shell.CONTROL));
            for(String name:screens) {
                p.open(name);
                assertTrue(p.draw());
                assertFalse(p.targets.isEmpty());
                ImageIO.write(p.a.image,"png",previews.resolve(name+"-"+dark+".png").toFile());
            }
            Service s=new Service(dir.resolve("test.json"),new Policy(),System::currentTimeMillis);
            UUID id=UUID.randomUUID();
            s.join(id,"Player"); s.join(UUID.randomUUID(),"Contact");
            p.sync(s.view(id,Set.of(),key->null));
        }
    }
    @Test void notesAutosaveAndTimer() {
        Local l=Local.load(dir);
        l.reduced=true;
        var phone=new Phone(l,this);
        phone.open("Notes"); phone.draw();
        phone.press(60,125); phone.release(60,125);
        phone.type("My first note"); l.save();
        assertEquals("My first note",Local.load(dir).notes.getFirst().body);
        phone.deadline=1; phone.tick();
        assertEquals("Timer complete",phone.notices.getFirst());
    }
    @Test void screenReuseDoesNotAccumulateControls() {
        var prefs=Local.load(dir);
        prefs.reduced=true;
        var p=new Phone(prefs,this);
        var buffer=p.a.image;
        for(int i=0;i<12;i++) {
            for(String app:List.of("Settings","Notes","Calculator",Shell.HOME)) {
                p.open(app);
                p.draw();
                assertSame(buffer,p.a.image);
                assertTrue(p.targets.size()<32);
                assertTrue(p.recent.size()<=8);
                assertTrue(p.heads.isEmpty());
            }
        }
        assertEquals(3,p.recent.size());
    }
    @Test void historyAndTerrainAreBounded() {
        Local l=Local.load(dir);
        for(int i=0;i<17000;i++) l.explore(new Place("world",i,60,0),i);
        assertEquals(16384,l.terrain.get("world").size());
        assertFalse(l.terrain.get("world").containsKey("0,0"));
        l.denied.add("Maps");
        l.explore(new Place("world",30000,60,0),1);
        assertFalse(l.terrain.get("world").containsKey("30000,0"));
    }
    @Test void arithmeticAndHistory() {
        var calc=new Local.Calculator();
        var history=new ArrayList<String>();
        for (String key:List.of("1",".","2","+","3","=")) calc.press(key,history);
        assertEquals("4.2",calc.display);
        assertEquals(1,history.size());
        for (String key:List.of("÷","0","=")) calc.press(key,history);
        assertEquals("Error",calc.display);
    }
}
