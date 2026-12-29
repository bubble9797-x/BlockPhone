package dev.blockphone;

import dev.blockphone.Data.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ServiceTest {
    @TempDir Path dir;
    final UUID a=UUID.randomUUID(),b=UUID.randomUUID(),c=UUID.randomUUID();
    final AtomicLong time=new AtomicLong(1800000000000L);
    final Place pos=new Place("minecraft:overworld",31,84,-9);
    final Policy rules=new Policy();
    Service s;
    @BeforeEach void start() {
        s=new Service(dir.resolve("data.json"),rules,time::get);
        s.join(a,"A"); s.join(b,"B"); s.join(c,"C");
    }
    void restart() {
        s.saveNow();
        s=new Service(dir.resolve("data.json"),rules,time::get);
    }
    boolean doAs(UUID sender,String op,UUID target,String body) {
        time.addAndGet(800);
        return "Saved".equals(s.act(sender,new Action(op,target==null?"":target.toString(),body),pos));
    }
    View read(UUID id) { return s.view(id,Set.of(a,b,c),u->pos); }
    @Test void offlineMessagesArePrivateAndSurviveRestartAndDeath() {
        s.logout(b);
        assertTrue(doAs(a,"dm",b,"violet sunrise"));
        s.death(b,a);
        restart();
        assertEquals("violet sunrise",read(b).self.messages.getFirst().text());
        assertEquals(a,read(b).self.messages.getFirst().from());
        assertFalse(FilesStore.JSON.toJson(read(c)).contains("violet sunrise"));
        assertEquals(0,read(a).level);
        assertEquals(1,read(a).self.kills);
        assertTrue(doAs(b,"block",a,""));
        assertFalse(doAs(a,"dm",b,"hello"));
        assertFalse(doAs(a,"request",b,""));
        time.addAndGet(31L*86400000);
        s.prune(); assertTrue(read(b).self.messages.isEmpty());
    }
    @Test void groupMembershipCannotBeForged() {
        assertFalse(doAs(a,"group",null,"Private|"+b));
        assertTrue(doAs(a,"request",b,""));
        assertTrue(doAs(b,"approve",a,""));
        assertTrue(doAs(a,"group",null,"Private|"+b));
        UUID id=read(a).groups.keySet().iterator().next();
        assertFalse(doAs(c,"groupChat",id,"intrusion"));
        assertTrue(doAs(b,"groupChat",id,"hello"));
        assertTrue(read(c).groups.isEmpty());
        assertTrue(read(c).self.messages.isEmpty());
        assertEquals("hello",read(a).self.messages.getFirst().text());
    }
    @Test void roleChecksAndExplicitLocationConsent() {
        assertTrue(doAs(a,"create",null,"Aurora"));
        UUID team=read(a).self.team;
        assertFalse(doAs(c,"accept",team,""));
        assertTrue(doAs(a,"invite",b,""));
        assertTrue(doAs(b,"accept",team,""));
        assertFalse(doAs(b,"officer",b,""));
        assertFalse(doAs(b,"kick",a,""));
        assertFalse(doAs(b,"bulletin",null,"forged"));
        assertTrue(doAs(a,"officer",b,""));
        assertTrue(doAs(b,"bulletin",null,"hey"));
        assertFalse(doAs(b,"share",null,""));
        rules.teamSharing=true;
        assertTrue(read(a).locations.isEmpty());
        assertTrue(doAs(b,"share",null,""));
        assertEquals(pos,read(a).locations.get(b));
        assertTrue(s.view(a,Set.of(a,b),u->null).locations.isEmpty());
        assertTrue(read(c).locations.isEmpty());
        assertNull(read(c).team);
        restart();
        assertEquals("hey",read(a).team.announcement);
        assertTrue(read(a).locations.isEmpty());
        assertTrue(doAs(a,"kick",b,""));
        assertFalse(doAs(b,"teamChat",team,"unauthorized"));
    }
    @Test void malformedRequestsLimitsAndModeration() {
        for (int i=0;i<rules.actionsPerSecond;i++) assertTrue(s.allow(a));
        assertFalse(s.allow(a));
        assertFalse(doAs(a,"dm",b,"\n"));
        assertFalse(doAs(a,"dm",b,"a".repeat(241)));
        assertFalse(doAs(a,"op",a,""));
        assertFalse(doAs(a,"request",null,""));
        assertFalse(doAs(a,"dm",null,"oops"));
        assertTrue(doAs(a,"dm",b,"first"));
        assertNotEquals("Saved",s.act(a,new Action("dm",b.toString(),"second"),pos));
        s.admin("mute",a,"");
        assertFalse(doAs(a,"dm",b,"third"));
        s.admin("reset",a,"");
        assertFalse(doAs(a,"dm",b,"fourth"));
        rules.disabledApps.add("Messages");
        assertFalse(doAs(b,"dm",a,"disabled"));
    }
    @Test void schemaMigrationAndUnknownFutureSchemas() throws Exception {
        Path file=dir.resolve("data.json");
        Files.writeString(file,"{\"schema\":1,\"users\":{\""+a+"\":{\"name\":\"A\"}}}");
        var migrated=new Service(file,rules,time::get);
        assertEquals(2,migrated.db.schema);
        assertEquals(100,migrated.db.users.get(a).battery);
        assertTrue(Files.exists(dir.resolve("schema-1.backup.json")));
        Files.writeString(file,"{\"schema\":100}");
        assertThrows(IllegalStateException.class,()->new Service(file,rules,time::get));
    }
    @Test void readMarkersAreScopedAndPersistAcrossRestarts() {
        assertTrue(doAs(a,"dm",b,"Hello"));
        assertTrue(doAs(c,"dm",b,"World"));
        assertTrue(doAs(b,"read",null,a.toString()));
        restart();
        var user=read(b).self;
        assertFalse(user.unread(user.messages.getFirst(),b));
        assertTrue(user.unread(user.messages.getLast(),b));
        assertFalse(doAs(b,"read",null,UUID.randomUUID().toString()));
    }
    @Test void invalidRepliesAndRevokedConsentAreRejected() {
        var view=FilesStore.JSON.fromJson(FilesStore.JSON.toJson(read(a)),View.class);
        assertTrue(view.validFor(a));
        assertFalse(view.validFor(b));
        view.locations.put(c,pos);
        assertFalse(view.validFor(a));
        doAs(a,"create",null,"Cloud");
        doAs(a,"invite",b,"");
        doAs(b,"accept",read(a).self.team,"");
        rules.teamSharing=true;
        doAs(b,"share",null,"");
        assertTrue(read(a).validFor(a));
        assertTrue(read(a).locations.containsKey(b));
        rules.battery=true;
        read(b).self.battery=0;
        assertEquals("Location sharing off",s.act(b,new Action("unshare","",""),pos));
        assertTrue(read(a).locations.isEmpty());
    }
    @Test void progressionCapsAndNeverAppliesToVanillaAttributes() {
        rules.standaloneStrength=true;
        rules.strengthMax=3;
        for(int i=0;i<6;i++) s.death(b,a);
        assertEquals(3,read(a).level);
        assertEquals(0,read(b).level);
        assertEquals(3,read(a).history.size());
        assertTrue(read(b).leaders.isEmpty());
        doAs(a,"leader",null,"");
        assertEquals(3,read(b).leaders.get(a));
    }
}
