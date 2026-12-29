package dev.blockphone.client;

import java.awt.Graphics2D;
import java.util.*;
import java.util.function.Consumer;

/** Client entry point. All callbacks run on the client thread. */
public final class PhoneApps {
    public interface Page {
        void title(String value);
        void text(String value);
        void button(String label,Runnable action);
        void ask(String title, String initial, Consumer<String> onSave);
        void notifyUser(String message);
    }
    public record App(String name, int color, Consumer<Page> render) {}
    static final Map<String,App> apps = new LinkedHashMap<>();
    static final Map<String,Consumer<Graphics2D>> wallpapers = new LinkedHashMap<>();
    static final Map<String,Integer> themes = new LinkedHashMap<>(Map.of("Ocean",0x137AFF));
    public static void register(App app) {
        if (app.name().isBlank() || app.name().length()>18 || app.render()==null || Art.BUILTINS.contains(app.name())
            || Set.of(Shell.HOME,Shell.LOCK,Shell.CONTROL,Shell.RECENT,Shell.ALERTS).contains(app.name())
            || apps.putIfAbsent(app.name(),app)!=null)
            throw new IllegalArgumentException("Invalid app name");
    }
    public static void wallpaper(String name, Consumer<Graphics2D> paint) { wallpapers.put(name,paint); }
    public static void theme(String name, int accentRGB) { themes.put(name,accentRGB); }
}
