package dev.blockphone.api;

import java.util.*;
import java.util.function.*;

/** Register during mod initialization. Providers run on the game server thread. */
public final class BlockPhoneApi {
    public record Strength(int level, int max, List<String> history) {}
    private static Function<UUID,Strength> strength;
    private static final Map<String,Function<UUID,String>> STATS = new LinkedHashMap<>();
    private static final Map<String,Supplier<String>> INFO = new LinkedHashMap<>();
    private static BiConsumer<UUID,String> sink = (id, text) -> {};
    public static void provideStrength(Function<UUID,Strength> provider) { strength = provider; }
    public static Strength strength(UUID player) { return strength == null ? null : strength.apply(player); }
    public static void statistic(String name, Function<UUID,String> stat) { STATS.put(name,stat); }
    public static void serverInfo(String name, Supplier<String> value) { INFO.put(name,value); }
    public static Map<String,String> stats(UUID player) {
        Map<String,String> out = new LinkedHashMap<>();
        STATS.forEach((key,fn) -> out.put(key,fn.apply(player)));
        return out;
    }
    public static Map<String,String> info() {
        Map<String,String> out = new LinkedHashMap<>();
        INFO.forEach((key,fn) -> out.put(key,fn.get()));
        return out;
    }
    public static void notify(UUID player, String message) { sink.accept(player,message); }
    public static void bind(BiConsumer<UUID,String> target) { sink = target; }
}
