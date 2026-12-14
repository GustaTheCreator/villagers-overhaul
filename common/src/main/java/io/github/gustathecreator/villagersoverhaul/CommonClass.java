package io.github.gustathecreator.villagersoverhaul;

import io.github.gustathecreator.villagersoverhaul.platform.Services;

public class CommonClass {

    public static void init() {
        Constants.LOG.info("Villagers Overhaul loaded on {} ({})", Services.PLATFORM.getPlatformName(), Services.PLATFORM.getEnvironmentName());
    }
}
