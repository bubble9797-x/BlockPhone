package dev.blockphone;

import java.util.*;

public final class Data {
    public record Action(String op, String target, String body) {}
    public record Message(UUID from, String thread, String text, long time) {}
    public record Place(String dimension, int x, int y, int z) {
        public String label() { return x + ", " + y + ", " + z + " · " + dimension.replace("minecraft:", ""); }
    }
    public record Report(UUID reporter, UUID subject, String reason, long time) {}
    public static class Profile {
        public String name = "";
        public boolean muted, privateInbox, hideStatus, listStrength;
        public int strength, kills, deaths, battery = 100;
        public long lastRead;
        public Map<String,Long> seen = new HashMap<>();
        public boolean unread(Message m, UUID me) {
            return !me.equals(m.from()) && m.time()>Math.max(lastRead,seen.getOrDefault(m.thread(),0L));
        }
        public List<String> history = new ArrayList<>();
        public List<Message> messages = new ArrayList<>();
        public Set<UUID> contacts = new HashSet<>(), requests = new HashSet<>(), favourites = new HashSet<>(),
                blocked = new HashSet<>(), silent = new HashSet<>(), invites = new HashSet<>();
        public Map<UUID,String> nicknames = new HashMap<>();
        public UUID team;
    }
    public static class Group {
        public String name, announcement = "";
        public UUID owner;
        public Set<UUID> people = new LinkedHashSet<>(), officers = new HashSet<>();
        public Group(String name, UUID owner) {
            this.name = name;
            this.owner = owner;
            people.add(owner);
        }
        public boolean manages(UUID id) { return owner.equals(id) || officers.contains(id); }
    }
    public static class Database {
        public int schema = 1;
        public Map<UUID,Profile> users = new LinkedHashMap<>();
        public Map<UUID,Group> teams = new HashMap<>(), groups = new HashMap<>();
        public List<Report> reports = new ArrayList<>();
        public String announcement = "";
    }

    /** Recipient-specific projection. No other user's Profile is sent. */
    public static class View {
        public UUID id;
        public Profile self;
        public Policy policy = new Policy();
        public String notice = "", announcement = "";
        public Map<UUID,String> names = new LinkedHashMap<>(), invites = new LinkedHashMap<>();
        public Set<UUID> online = new HashSet<>();
        public Map<UUID,Group> groups = new LinkedHashMap<>();
        public Group team;
        public Map<UUID,Place> locations = new HashMap<>();
        public Map<UUID,Integer> leaders = new LinkedHashMap<>();
        public Map<String,String> stats = new LinkedHashMap<>(), info = new LinkedHashMap<>();

        public boolean sharing, external;
        public int level, maximum, teamKills, teamDeaths, count;
        public List<String> history = new ArrayList<>();

        /** Reject malformed or unexpectedly large server projections before they reach a screen. */
        public boolean validFor(UUID recipient) {
            if (!recipient.equals(id) || self==null || policy==null || names.size()>2200 || self.messages.size()>250
                || groups.size()>12 || locations.size()>32 || invites.size()>16 || leaders.size()>20
                || self.requests.size()>64 || self.contacts.size()>128 || self.seen.size()>250
                || self.blocked.size()>128 || self.silent.size()>128 || self.battery<0 || self.battery>100
                || policy.disabledApps==null || policy.dimensions==null || policy.name==null
                || notice==null || announcement==null || self.name==null || online==null
                || self.favourites==null || self.nicknames==null || history.size()>256
                || history.stream().anyMatch(Objects::isNull) || names.containsValue(null)
                || self.nicknames.containsValue(null) || self.seen.containsValue(null)
                || stats.containsValue(null) || info.containsValue(null) || invites.containsValue(null)) return false;
            if (team!=null && (!validGroup(team) || self.team==null)) return false;
            for (Group g : groups.values()) if (!validGroup(g)) return false;
            for (var e : locations.entrySet()) {
                if (team==null || !team.people.contains(e.getKey()) || !policy.teamSharing
                    || e.getValue()==null || !policy.dimensions.contains(e.getValue().dimension())) return false;
            }
            for (Message m : self.messages) {
                if (m==null || m.from()==null || m.text()==null || m.text().length()>640 || m.thread()==null
                    || m.thread().length()>38) return false;
            }
            return true;
        }
        private boolean validGroup(Group g) {
            return g!=null && g.name!=null && g.owner!=null && g.officers!=null && g.people!=null
                && g.people.size()<=32 && g.people.contains(id) && g.people.contains(g.owner)
                && !g.people.contains(null) && g.people.containsAll(g.officers);
        }
    }
}
