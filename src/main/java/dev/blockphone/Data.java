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
        public Map<String,Place> pins = new LinkedHashMap<>();
        public boolean sharing, external;
        public int level, maximum, teamKills, teamDeaths, count;
        public List<String> history = new ArrayList<>();
    }
}
