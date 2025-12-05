package com.kill3rbyte.onDutyPlugin;

import org.bukkit.plugin.java.JavaPlugin;

public final class OnDutyPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        // Plugin startup logic
        System.out.println("Test Enabling Plugin");

    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        System.out.println("Test Disabling Plugin");
    }
}
