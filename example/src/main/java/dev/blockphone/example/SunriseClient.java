package dev.blockphone.example;

import dev.blockphone.client.PhoneApps;
import net.fabricmc.api.ClientModInitializer;
import java.awt.*;

public final class SunriseClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        PhoneApps.theme("Citrus",0xbf4e08);
        PhoneApps.wallpaper("Dawn",g -> {
            g.setPaint(new GradientPaint(0,0,new Color(0x202b56),0,720,new Color(0xdb5a32)));
            g.fillRect(0,0,360,740);
            g.setColor(new Color(0xffd69a));
            g.fillOval(105,300,150,150);
        });
        PhoneApps.register(new PhoneApps.App("Sunrise",0xe06339,ui -> {
            ui.title("Sunrise");
            ui.text("Today is " + java.time.LocalDate.now().getDayOfWeek().toString().toLowerCase(java.util.Locale.ROOT));
            ui.button("Send a reminder",() -> ui.ask("Reminder","",ui::notifyUser));
        }));
    }
}
