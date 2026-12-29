package dev.blockphone;

import java.util.*;
import java.nio.file.Path;
import com.google.gson.GsonBuilder;

public final class Policy {
    public boolean crafting = true, messaging = true, contactsOnly = false, teamSharing = false;
    public boolean notifications = true, standaloneStrength = false, leaderboard = true, serverStats = true;
    public boolean battery = false;
    public int batteryMinutes = 90, teamLimit = 8, groupLimit = 8, maxMessages = 100, maxProfiles = 2000;
    public int retentionDays = 30, cooldownMillis = 700, actionsPerSecond = 8, maxReports = 300;
    public int strengthStart = 0, strengthMax = 10, gain = 1, loss = 1;
    public Set<String> disabledApps = new HashSet<>();
    public Set<String> dimensions = new HashSet<>(List.of("minecraft:overworld","minecraft:the_nether","minecraft:the_end"));
    public String name = "BlockPhone", rules = "", events = "", staff = "", links = "", announcement = "";

    public static Policy load(Path path) {
        Policy p = FilesStore.read(path, Policy.class, new Policy());
        p.maxMessages = Math.clamp(p.maxMessages, 1, 250);
        p.teamLimit = Math.clamp(p.teamLimit, 2, 32);
        p.groupLimit = Math.clamp(p.groupLimit, 2, 16);
        p.retentionDays = Math.clamp(p.retentionDays, 1, 3650);
        p.maxProfiles = Math.clamp(p.maxProfiles, 2, 100000);
        p.maxReports = Math.clamp(p.maxReports, 1, 5000);
        p.cooldownMillis = Math.clamp(p.cooldownMillis, 100, 60000);
        p.actionsPerSecond = Math.clamp(p.actionsPerSecond, 1, 30);
        p.strengthMax = Math.clamp(p.strengthMax, 1, 10000);
        p.strengthStart = Math.clamp(p.strengthStart, 0, p.strengthMax);
        p.gain = Math.clamp(p.gain, 0, p.strengthMax);
        p.loss = Math.clamp(p.loss, 0, p.strengthMax);
        p.batteryMinutes = Math.clamp(p.batteryMinutes, 1, 10080);
        Objects.requireNonNull(p.disabledApps);
        Objects.requireNonNull(p.dimensions);
        if (java.nio.file.Files.notExists(path))
            FilesStore.write(path, new GsonBuilder().setPrettyPrinting().create().toJson(p));
        return p;
    }

    public boolean enabled(String app) { return !disabledApps.contains(app); }
}
