package dev.blockphone;

import java.util.*;
import java.util.function.*;
import java.nio.file.*;
import dev.blockphone.Data.*;
import dev.blockphone.api.BlockPhoneApi;
import static dev.blockphone.FilesStore.*;

public final class Service {
    public final Database db;
    public Policy policy;
    private final Path file;
    private final Set<UUID> sharing = new HashSet<>();
    private final Map<UUID,Long> lastPost = new HashMap<>();
    private final Map<UUID,Budget> limits = new HashMap<>();
    private final LongSupplier clock;
    public final Set<UUID> refresh = new HashSet<>();
    private boolean dirty;

    static class Budget {
        long start;
        int used;
    }

    public Service(Path file, Policy policy, LongSupplier clock) {
        this.file = file;
        this.policy = policy;
        this.clock = clock;
        db = read(file, Database.class, new Database());
        if (db.schema > 2 || db.schema < 1) throw new IllegalStateException("Unknown BlockPhone schema");
        if (db.schema == 1) {
            if (Files.exists(file)) save(file.resolveSibling("schema-1.backup.json"), db);
            db.users.values().forEach(p -> p.battery = 100);
            db.schema = 2;
            dirty = true;
        }
        prune();
    }

    public void saveNow() {
        if (dirty) { save(file,db); dirty = false; }
    }

    public void prune() {
        long cutoff = clock.getAsLong() - policy.retentionDays * 86400000L;
        db.users.values().forEach(p -> {
            if (p.messages.removeIf(m -> m.time() < cutoff)) dirty = true;
            trimReads(p);
            while (p.messages.size() > policy.maxMessages) { p.messages.removeFirst(); dirty = true; }
        });
        if (db.reports.removeIf(r -> r.time() < cutoff)) dirty = true;
    }

    public Profile join(UUID id, String name) {
        if (!db.users.containsKey(id) && db.users.size() >= policy.maxProfiles) return null;
        Profile me = db.users.computeIfAbsent(id, key -> {
            Profile p = new Profile();
            p.strength = policy.strengthStart;
            return p;
        });
        me.name = name;
        dirty = true;
        return me;
    }

    public void reload(Policy next) {
        policy=next;
        sharing.clear();
        prune();
    }

    public void logout(UUID id) {
        sharing.remove(id);
        limits.remove(id);
        lastPost.remove(id);
        refresh.remove(id);
    }

    public boolean allow(UUID id) {
        Budget bucket = limits.computeIfAbsent(id, key -> new Budget());
        long now = clock.getAsLong();
        if (now - bucket.start >= 1000) { bucket.start = now; bucket.used = 0; }
        return ++bucket.used <= policy.actionsPerSecond;
    }

    public void admin(String op, UUID id, String value) {
        Profile p = db.users.get(id);
        dirty = true;
        switch (op) {
            case "mute","unmute" -> p.muted = op.equals("mute");
            case "announce" -> db.announcement = clean(value,300);
            case "reset" -> {
                leave(id,p);
                for (Profile other : db.users.values()) {
                    unlink(other,id);
                    other.requests.remove(id);
                }
                db.groups.values().removeIf(g -> {
                    g.people.remove(id);
                    return g.owner.equals(id) || g.people.size() < 2;
                });
                boolean muted = p.muted;
                db.users.remove(id);
                sharing.remove(id);
                join(id,p.name).muted = muted;
            }
            default -> throw new IllegalArgumentException();
        }
    }

    public void death(UUID victim, UUID killer) {
        if (!policy.enabled("Strength")) return;
        Profile p = db.users.get(victim), k = db.users.get(killer);
        if (p != null) { p.deaths++; change(victim,p,-policy.loss); }
        if (k != null && !killer.equals(victim)) { k.kills++; change(killer,k,policy.gain); }
        dirty = true;
    }

    private void change(UUID id, Profile p, int delta) {
        if (!policy.standaloneStrength || BlockPhoneApi.strength(id) != null) return;
        int old = p.strength;
        p.strength = Math.clamp(old + delta,0,policy.strengthMax);
        if (old == p.strength) return;
        p.history.addFirst(java.time.Instant.ofEpochMilli(clock.getAsLong()).toString().substring(0,16)
            .replace('T',' ') + " UTC   " + old + " → " + p.strength);
        if (p.history.size() > 32) p.history.removeLast();
        refresh.add(id);
    }

    public void battery(UUID id, int delta) {
        Profile p = db.users.get(id);
        if (policy.battery && p != null) {
            p.battery = Math.clamp(p.battery + delta,0,100);
            dirty = true;
            refresh.add(id);
        }
    }

    private static void require(boolean ok) {
        if (!ok) throw new IllegalArgumentException("Action unavailable");
    }
    private static String clean(String text, int limit) {
        require(text != null && !text.isBlank() && text.length() <= limit &&
            text.codePoints().noneMatch(c -> Character.isISOControl(c) || Character.getType(c)==Character.FORMAT));
        return text.strip();
    }
    private static void toggle(Set<UUID> set, UUID id) {
        if (!set.remove(id)) { require(set.size()<128); set.add(id); }
    }
    private static void unlink(Profile p, UUID id) {
        p.contacts.remove(id);
        p.favourites.remove(id);
        p.nicknames.remove(id);
    }
    private boolean related(UUID id, UUID target) {
        Profile a = db.users.get(id), b = db.users.get(target);
        return a!=null && b!=null && !target.equals(id) && !a.blocked.contains(target) && !b.blocked.contains(id);
    }
    private boolean accepts(UUID to, UUID from) {
        Profile p = db.users.get(to);
        return related(from,to) && (!(policy.contactsOnly || p.privateInbox) || p.contacts.contains(from));
    }
    private void leave(UUID id, Profile p) {
        sharing.remove(id);
        if (p.team == null) return;
        Group team = db.teams.get(p.team);
        if (team != null) {
            refresh.addAll(team.people);
            if (team.owner.equals(id)) {
                db.teams.remove(p.team);
                UUID key = p.team;
                db.users.values().forEach(other -> other.invites.remove(key));
                team.people.forEach(member -> { db.users.get(member).team = null; sharing.remove(member); });
            } else {
                team.people.remove(id);
                team.officers.remove(id);
            }
        }
        p.team = null;
    }

    private void trimReads(Profile p) {
        if (!p.seen.isEmpty()) {
            Set<String> kept = new HashSet<>();
            for (Message m:p.messages) kept.add(m.thread());
            if (p.seen.keySet().retainAll(kept)) dirty=true;
        }
    }

    private void deliver(UUID from, UUID to, String thread, String text, long now) {
        Profile p = db.users.get(to);
        p.messages.add(new Message(from,thread,text,now));
        while (p.messages.size() > policy.maxMessages) p.messages.removeFirst();
        if (p.seen.size()>=policy.maxMessages) trimReads(p);
        refresh.add(to);
    }
    private void checkPost(UUID id, Profile p, long now) {
        require(!p.muted && now - lastPost.getOrDefault(id,0L) >= policy.cooldownMillis);
        lastPost.put(id,now);
    }

    /** Caller supplies authenticated identity and server-observed position. */
    public String act(UUID id, Action action, Place place) {
        try {
            Profile p = db.users.get(id);
            if ("unshare".equals(action.op())) {
                sharing.remove(id);
                if (p!=null && db.teams.containsKey(p.team)) refresh.addAll(db.teams.get(p.team).people);
                return "Location sharing off";
            }
            require(p!=null && (!policy.battery || p.battery>0));
            String op = action.op(), text = action.body();
            UUID key = action.target().isEmpty() ? null : UUID.fromString(action.target());
            Profile other = db.users.get(key);
            Group team = db.teams.get(p.team);
            long now = clock.getAsLong();
            String app = switch (op) {
                case "dm","group","groupChat","quitGroup","read","inbox" -> "Messages";
                case "create","invite","accept","decline","leave","officer","kick","bulletin","teamChat","share","pin" -> "Teams";
                case "leader" -> "Strength";
                default -> "Contacts";
            };
            require(policy.enabled(app));
            if (Set.of("dm","groupChat","teamChat","group").contains(op)) {
                require(policy.messaging && policy.enabled("Messages"));
                checkPost(id,p,now);
            }
            switch (op) {
                case "dm" -> {
                    require(accepts(key,id));
                    text = clean(text,240);
                    deliver(id,key,id.toString(),text,now);
                    deliver(id,id,key.toString(),text,now);
                }
                case "group" -> {
                    String[] spec = text.split("\\|",2);
                    require(spec.length==2);
                    Group g = new Group(clean(spec[0],24),id);
                    for (String token : spec[1].split(",")) {
                        UUID member = UUID.fromString(token);
                        require(p.contacts.contains(member) && accepts(member,id));
                        g.people.add(member);
                    }
                    require(g.people.size()>=2 && g.people.size()<=policy.groupLimit);
                    for (UUID member : g.people) require(db.groups.values().stream()
                        .filter(x -> x.people.contains(member)).count()<12);
                    db.groups.put(UUID.randomUUID(),g);
                    refresh.addAll(g.people);
                }
                case "groupChat","teamChat" -> {
                    boolean isTeam = op.equals("teamChat");
                    Group g = isTeam ? team : db.groups.get(key);
                    require(g!=null && g.people.contains(id));
                    text = clean(text,240);
                    for (UUID to : g.people) if (id.equals(to) || accepts(to,id))
                        deliver(id,to,(isTeam?"t:"+p.team:"g:"+key),text,now);
                }
                case "quitGroup" -> {
                    Group g = db.groups.get(key);
                    require(g!=null && g.people.remove(id));
                    refresh.addAll(g.people);
                    if (g.owner.equals(id) || g.people.size()<2) db.groups.remove(key);
                }
                case "read" -> {
                    String thread=clean(text,38);
                    require(p.messages.stream().anyMatch(m -> m.thread().equals(thread)));
                    trimReads(p);
                    p.seen.put(thread,now);
                }
                case "inbox" -> p.privateInbox = !p.privateInbox;
                case "status" -> {
                    p.hideStatus = !p.hideStatus;
                    if (p.hideStatus) sharing.remove(id);
                }
                case "leader" -> p.listStrength = !p.listStrength;
                case "create" -> {
                    require(team==null && !p.muted);
                    Group fresh = new Group(clean(text,24),id);
                    p.team = UUID.randomUUID();
                    db.teams.put(p.team,fresh);
                    p.invites.clear();
                }
                case "invite" -> {
                    require(team!=null && team.manages(id) && related(id,key) && !p.muted && other.team==null
                        && other.invites.size()<16 && team.people.size()<policy.teamLimit);
                    other.invites.add(p.team);
                    refresh.add(key);
                }
                case "accept","decline" -> {
                    Group g = db.teams.get(key);
                    require(team==null && g!=null && p.invites.contains(key));
                    if (op.equals("accept")) {
                        require(g.people.size()<policy.teamLimit && related(id,g.owner));
                        p.team = key;
                        g.people.add(id);
                        refresh.addAll(g.people);
                        p.invites.clear();
                    } else p.invites.remove(key);
                }
                case "leave" -> leave(id,p);
                case "officer","kick" -> {
                    require(team!=null && team.owner.equals(id) && !id.equals(key) && team.people.contains(key));
                    if (op.equals("kick")) leave(key,other);
                    else toggle(team.officers,key);
                    refresh.addAll(team.people);
                }
                case "bulletin" -> {
                    require(team!=null && team.manages(id));
                    checkPost(id,p,now);
                    team.announcement = clean(text,200);
                    refresh.addAll(team.people);
                }
                case "share","pin" -> {
                    require(team!=null && policy.teamSharing && policy.enabled("Maps") && place!=null
                        && policy.dimensions.contains(place.dimension()));
                    if (op.equals("share")) {
                        require(!p.hideStatus);
                        sharing.add(id);
                    } else {
                        checkPost(id,p,now);
                        require(policy.messaging && policy.enabled("Messages"));
                        String label = clean(text,32) + " · " + place.label();
                        for (UUID to : team.people) if (to.equals(id) || accepts(to,id))
                            deliver(id,to,"t:"+p.team,label,now);
                    }
                    refresh.addAll(team.people);
                }
                default -> {
                    require(other!=null && !id.equals(key));
                    switch (op) {
                        case "request" -> {
                            require(related(id,key) && !p.muted && !p.contacts.contains(key) && other.requests.size()<64);
                            other.requests.add(id);
                        }
                        case "approve" -> {
                            require(related(id,key) && p.contacts.size()<128 && other.contacts.size()<128 && p.requests.remove(key));
                            other.requests.remove(id);
                            p.contacts.add(key);
                            other.contacts.add(id);
                        }
                        case "reject" -> p.requests.remove(key);
                        case "remove" -> { unlink(p,key); unlink(other,id); }
                        case "favourite" -> { require(p.contacts.contains(key)); toggle(p.favourites,key); }
                        case "nickname" -> {
                            require(p.contacts.contains(key));
                            if (text.isBlank()) p.nicknames.remove(key);
                            else p.nicknames.put(key,clean(text,24));
                        }
                        case "block" -> {
                            toggle(p.blocked,key);
                            unlink(p,key); unlink(other,id);
                            p.requests.remove(key); other.requests.remove(id);
                        }
                        case "silent" -> toggle(p.silent,key);
                        case "report" -> {
                            checkPost(id,p,now);
                            db.reports.add(new Report(id,key,clean(text,200),now));
                            while (db.reports.size()>policy.maxReports) db.reports.removeFirst();
                        }
                        default -> throw new IllegalArgumentException();
                    }
                    refresh.add(key);
                }
            }
            dirty = true;
            refresh.add(id);
            return "Saved";
        } catch (IllegalArgumentException ex) { return "Action unavailable or too fast"; }
    }

    public View view(UUID id, Set<UUID> online, Function<UUID,Place> visible) {
        View v = new View();
        v.id = id;
        Profile p = db.users.get(id);
        v.self = p;
        v.policy = policy;
        if (p == null) return v;
        v.count = online.size();
        if (policy.enabled("Server")) {
            v.announcement = db.announcement.isBlank() ? policy.announcement : db.announcement;
            v.info = BlockPhoneApi.info();
        }
        if (policy.enabled("Teams")) {
            v.team = db.teams.get(p.team);
            for (UUID team : p.invites) if (db.teams.containsKey(team)) v.invites.put(team,db.teams.get(team).name);
            if (v.team!=null) for (UUID member : v.team.people) {
                Profile m = db.users.get(member);
                v.teamKills += m.kills;
                v.teamDeaths += m.deaths;
                if (policy.teamSharing && policy.enabled("Maps") && sharing.contains(member) &&
                    online.contains(member) && (id.equals(member) || related(id,member))) {
                    Place loc = visible.apply(member);
                    if (loc!=null && policy.dimensions.contains(loc.dimension())) v.locations.put(member,loc);
                }
            }
        }
        v.sharing = sharing.contains(id);
        if (policy.enabled("Messages")) db.groups.forEach((key,g) -> {
            if (g.people.contains(id)) v.groups.put(key,g);
        });
        for (var entry : db.users.entrySet()) {
            UUID key = entry.getKey();
            Profile user = entry.getValue();
            if (id.equals(key) || p.contacts.contains(key) || p.blocked.contains(key) || p.requests.contains(key)
                || (v.team!=null && v.team.people.contains(key)) || (v.names.size()<512 && related(id,key) && !user.hideStatus))
                v.names.put(key,user.name);
            if (!user.hideStatus && online.contains(key) && v.names.containsKey(key) && related(id,key)) v.online.add(key);
        }
        if (policy.enabled("Strength")) {
            var strength = BlockPhoneApi.strength(id);
            v.external = strength!=null;
            v.level = v.external ? strength.level() : p.strength;
            v.maximum = v.external ? strength.max() : policy.strengthMax;
            v.history = v.external ? strength.history() : p.history;
            v.stats = BlockPhoneApi.stats(id);
            if (policy.leaderboard) v.names.keySet().stream().filter(k -> db.users.get(k).listStrength)
                .map(k -> {
                    var s = BlockPhoneApi.strength(k);
                    return Map.entry(k,s==null?db.users.get(k).strength:s.level());
                }).sorted(Map.Entry.<UUID,Integer>comparingByValue().reversed()).limit(20)
                .forEach(e -> v.leaders.put(e.getKey(),e.getValue()));
        }
        return v;
    }
}
