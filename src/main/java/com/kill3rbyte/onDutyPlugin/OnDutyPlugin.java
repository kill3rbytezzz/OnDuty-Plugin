package com.kill3rbyte.onDutyPlugin;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.plugin.RegisteredServiceProvider;
import java.io.File;
import java.util.Arrays;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class OnDutyPlugin extends JavaPlugin {
    private FileConfiguration messagesConfig;
    private File messagesFile;
    private final Set<UUID> onDutyPlayers = new HashSet<>();
    private static Permission perms = null;
    private boolean groupFunctionalityEnabled = false;
    private String dutyGroupName = "";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        createMessagesConfig();
        validateGroupConfig();

        getLogger().info("Plugin enabled succesfully");

        // Create the command handler instance
        OnDutyCommand onDutyCommand = new OnDutyCommand(this);

        // Register the executor and the tab completer
        Objects.requireNonNull(getCommand("duty"), "Command duty not registered").setExecutor(onDutyCommand);
        Objects.requireNonNull(getCommand("duty")).setTabCompleter(onDutyCommand);
    }

    @Override
    public void onDisable() {
        getLogger().info("Plugin disabled succesfully");
    }

    public void reload() {
        reloadConfig();
        createMessagesConfig();
        validateGroupConfig();
    }

    private void validateGroupConfig() {
        if (!setupPermissions()) {
            getLogger().warning("Vault not found. Group functionality is disabled.");
            this.groupFunctionalityEnabled = false;
            return;
        }

        this.dutyGroupName = getConfig().getString("group", "none").trim();

        if (!dutyGroupName.equalsIgnoreCase("none") && !dutyGroupName.isEmpty()) {
            if (Arrays.asList(perms.getGroups()).contains(dutyGroupName)) {
                this.groupFunctionalityEnabled = true;
                getLogger().info("Successfully hooked into Vault. Group functionality enabled for group '" + dutyGroupName + "'.");
            } else {
                getLogger().severe("The group '" + dutyGroupName + "' specified in config.yml does not exist!");
                getLogger().severe("Group functionality will be DISABLED.");
                this.groupFunctionalityEnabled = false;
            }
        } else {
            getLogger().info("No duty group specified in config.yml. Group functionality is disabled.");
            this.groupFunctionalityEnabled = false;
        }
    }

    public void modifyGroup(Player player, String action) {
        if (!groupFunctionalityEnabled) {
            return;
        }
        if (action.equalsIgnoreCase("add")) {
            perms.playerAddGroup(null, player, this.dutyGroupName);
        } else if (action.equalsIgnoreCase("remove")) {
            perms.playerRemoveGroup(null, player, this.dutyGroupName);
        }
    }

    private boolean setupPermissions() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Permission> rsp = getServer().getServicesManager().getRegistration(Permission.class);
        if (rsp == null) {
            return false;
        }
        perms = rsp.getProvider();
        return perms != null;
    }

    public void createMessagesConfig(){
        messagesFile = new File(getDataFolder(), "messages.yml");
        if (!messagesFile.exists()){
            saveResource("messages.yml", false);
        }
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
    }

    public FileConfiguration getMessagesConfig() {
        return this.messagesConfig;
    }

    public boolean isPlayerOnDuty(UUID playerUUID) {
        return onDutyPlayers.contains(playerUUID);
    }

    public void setPlayerOnDuty(UUID playerUUID) {
        onDutyPlayers.add(playerUUID);
    }

    public void removePlayerFromDuty(UUID playerUUID) {
        onDutyPlayers.remove(playerUUID);
    }
}
