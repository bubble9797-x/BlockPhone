package dev.blockphone.example;

import dev.blockphone.api.BlockPhoneApi;
import net.fabricmc.api.ModInitializer;

public final class Sunrise implements ModInitializer {
    @Override public void onInitialize() {
        BlockPhoneApi.serverInfo("Sunrise",() -> "Sunrise integration active");
        BlockPhoneApi.statistic("Day of year",id -> Integer.toString(java.time.LocalDate.now().getDayOfYear()));
    }
}
