package dev.ixpu.leaguemechanics;

import dev.ixpu.leaguemechanics.debuff.DebuffTicker;
import dev.ixpu.leaguemechanics.listener.*;
import dev.ixpu.leaguemechanics.manager.*;
import dev.ixpu.leaguemechanics.placeholder.PlaceholderRegistry;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.item.ItemStatsData;
import dev.ixpu.leaguemechanics.item.shop.ItemShopData;
import dev.ixpu.leaguemechanics.util.ConfigFiles;
import dev.ixpu.leaguemechanics.util.ItemModifier;
import dev.ixpu.leaguemechanics.util.RunePersistence;

import dev.ixpu.leaguemechanics.command.CommandHandler;
import dev.ixpu.leaguemechanics.command.CommandTabCompletions;

import dev.ixpu.leaguemechanics.entity.mob.MobStats;
import dev.ixpu.leaguemechanics.entity.player.abilities.ClassAbilitiesRegistry;
import dev.ixpu.leaguemechanics.entity.player.abilities.assassin.BattleRoar;
import dev.ixpu.leaguemechanics.entity.player.abilities.tank.CosmicRadiance;
import dev.ixpu.leaguemechanics.entity.player.abilities.tank.SeismicBastion;
import dev.ixpu.leaguemechanics.entity.player.abilities.assassin.Meditate;
import dev.ixpu.leaguemechanics.entity.player.abilities.assassin.Paranoia;
import dev.ixpu.leaguemechanics.entity.player.abilities.mage.Riftwalk;
import dev.ixpu.leaguemechanics.entity.player.abilities.tank.ShieldOfDurand;
import dev.ixpu.leaguemechanics.entity.player.abilities.marksman.FinalHour;
import dev.ixpu.leaguemechanics.entity.player.abilities.fighter.UndyingRage;
import dev.ixpu.leaguemechanics.entity.player.abilities.fighter.Ragnarok;
import dev.ixpu.leaguemechanics.entity.player.abilities.fighter.HollowedMist;
import dev.ixpu.leaguemechanics.entity.player.abilities.mage.PetrifyingGaze;
import dev.ixpu.leaguemechanics.entity.player.abilities.mage.SanguinePool;
import dev.ixpu.leaguemechanics.entity.player.abilities.marksman.LambsRespite;
import dev.ixpu.leaguemechanics.entity.player.abilities.support.Wish;
import dev.ixpu.leaguemechanics.entity.player.abilities.support.SurroundSound;
import dev.ixpu.leaguemechanics.entity.player.abilities.support.Inspire;
import dev.ixpu.leaguemechanics.entity.player.abilities.marksman.SprayAndPray;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.configuration.file.FileConfiguration;

import dev.ixpu.leaguemechanics.util.CooldownHandler;
import dev.ixpu.leaguemechanics.util.RuneRegistry;

import dev.ixpu.leaguemechanics.rune.paths.precision.Conqueror;
import dev.ixpu.leaguemechanics.rune.paths.precision.FleetFootwork;
import dev.ixpu.leaguemechanics.rune.paths.precision.LethalTempo;
import dev.ixpu.leaguemechanics.rune.paths.precision.PressTheAttack;

import dev.ixpu.leaguemechanics.rune.paths.domination.DarkHarvest;
import dev.ixpu.leaguemechanics.rune.paths.domination.Electrocute;
import dev.ixpu.leaguemechanics.rune.paths.domination.HailOfBlades;

import dev.ixpu.leaguemechanics.rune.paths.resolve.GraspOfTheUndying;
import dev.ixpu.leaguemechanics.rune.paths.resolve.AfterShock;
import dev.ixpu.leaguemechanics.rune.paths.resolve.Guardian;

import dev.ixpu.leaguemechanics.rune.paths.sorcery.ArcaneComet;
import dev.ixpu.leaguemechanics.rune.paths.sorcery.StormRaiderSurge;
import dev.ixpu.leaguemechanics.rune.paths.sorcery.DeathfireTorch;

import dev.ixpu.leaguemechanics.rune.paths.inspiration.GlacialAugment;
import dev.ixpu.leaguemechanics.rune.paths.inspiration.FirstStrike;

import dev.ixpu.leaguemechanics.rune.slots.domination.CheapShot;
import dev.ixpu.leaguemechanics.rune.slots.domination.SuddenImpact;
import dev.ixpu.leaguemechanics.rune.slots.domination.TasteOfBlood;
import dev.ixpu.leaguemechanics.rune.slots.precision.AbsorbLife;
import dev.ixpu.leaguemechanics.rune.slots.precision.PresenceOfMind;
import dev.ixpu.leaguemechanics.rune.slots.precision.Triumph;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.AxiomArcanist;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.ManaflowBand;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.NimbusCloak;
import dev.ixpu.leaguemechanics.rune.slots.resolve.Demolish;
import dev.ixpu.leaguemechanics.rune.slots.resolve.FontOfLife;
import dev.ixpu.leaguemechanics.rune.slots.resolve.ShieldBash;
import dev.ixpu.leaguemechanics.rune.slots.domination.GrislyMementos;
import dev.ixpu.leaguemechanics.rune.slots.domination.SixthSense;
import dev.ixpu.leaguemechanics.rune.slots.domination.RelentlessHunter;
import dev.ixpu.leaguemechanics.rune.slots.precision.CoupDeGrace;
import dev.ixpu.leaguemechanics.rune.slots.precision.CutDown;
import dev.ixpu.leaguemechanics.rune.slots.precision.LastStand;
import dev.ixpu.leaguemechanics.rune.slots.resolve.Overgrowth;
import dev.ixpu.leaguemechanics.rune.slots.resolve.Revitalize;
import dev.ixpu.leaguemechanics.rune.slots.resolve.Unflinching;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.GatheringStorm;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.Scorch;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.WaterWalking;
import dev.ixpu.leaguemechanics.rune.slots.domination.TreasureHunter;
import dev.ixpu.leaguemechanics.rune.slots.domination.UltimateHunter;
import dev.ixpu.leaguemechanics.rune.slots.precision.LegendAlacrity;
import dev.ixpu.leaguemechanics.rune.slots.precision.LegendBloodline;
import dev.ixpu.leaguemechanics.rune.slots.precision.LegendHaste;
import dev.ixpu.leaguemechanics.rune.slots.resolve.BonePlating;
import dev.ixpu.leaguemechanics.rune.slots.resolve.Conditioning;
import dev.ixpu.leaguemechanics.rune.slots.resolve.SecondWind;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.AbsoluteFocus;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.Celerity;
import dev.ixpu.leaguemechanics.rune.slots.sorcery.Transcendence;

import java.util.Objects;


public class LeagueMechanics extends JavaPlugin {
    private static LeagueMechanics instance;
    private RuneRegistry runeRegistry;
    private RuneManager runeManager;
    private ItemStatsManager itemStatsManager;
    private RunePersistence runePersistence;
    private dev.ixpu.leaguemechanics.dialog.RuneDialogs runeDialogs;
    private MySQLManager mySQLManager;
    private PlayerStatsListener playerStatsListener;
    private PlayerEventListener playerEventListener;
    private PlayerInventoryListener playerInventoryListener;
    private DamageListener damageListener;
    private PlayerSkillListener dashListener;
    private DeathListener deathListener;
    private RuneListener runeListener;
    private CommandHandler commandHandler;
    private boolean debugMode;

    @Override
    public void onEnable() {
        instance = this;
        runeRegistry = RuneRegistry.getInstance();
        runeManager = new RuneManager(this);
        itemStatsManager = new ItemStatsManager();
        runePersistence = new RunePersistence(this);
        mySQLManager = new MySQLManager(this);
        playerStatsListener = new PlayerStatsListener(this);
        damageListener = new DamageListener(this, playerStatsListener);
        playerEventListener = new PlayerEventListener(this, playerStatsListener, damageListener);
        playerInventoryListener = new PlayerInventoryListener(this, playerStatsListener);
        deathListener = new DeathListener(this, playerStatsListener);
        runeListener = new RuneListener(this);
        dashListener = new PlayerSkillListener(this);


        getLogger().info("League Mechanics is starting...");

        saveDefaultConfig();
        ConfigFiles.saveDefaults(this);
        loadConfigs();
        debugMode = getConfig().getBoolean("general-settings.debug", false);
        BuffManager.getInstance().reload(getConfig());

        MobStats.initialize(this);

        ItemModifier.initialize(this);
        ClassAbilitiesRegistry.getInstance().register(new Paranoia(this));
        ClassAbilitiesRegistry.getInstance().register(new Riftwalk(this));
        ClassAbilitiesRegistry.getInstance().register(new ShieldOfDurand(this));
        ClassAbilitiesRegistry.getInstance().register(new CosmicRadiance(this));
        ClassAbilitiesRegistry.getInstance().register(new SeismicBastion(this));
        ClassAbilitiesRegistry.getInstance().register(new FinalHour(this));
        ClassAbilitiesRegistry.getInstance().register(new UndyingRage(this));
        ClassAbilitiesRegistry.getInstance().register(new Wish(this));
        ClassAbilitiesRegistry.getInstance().register(new Ragnarok(this));
        ClassAbilitiesRegistry.getInstance().register(new HollowedMist(this));
        ClassAbilitiesRegistry.getInstance().register(new PetrifyingGaze(this));
        ClassAbilitiesRegistry.getInstance().register(new SanguinePool(this));
        ClassAbilitiesRegistry.getInstance().register(new LambsRespite(this));
        ClassAbilitiesRegistry.getInstance().register(new SprayAndPray(this));
        ClassAbilitiesRegistry.getInstance().register(new SurroundSound(this));
        ClassAbilitiesRegistry.getInstance().register(new Inspire(this));
        ClassAbilitiesRegistry.getInstance().register(new Meditate(this));
        ClassAbilitiesRegistry.getInstance().register(new BattleRoar(this));

        SpellCastingManager summonerSpells = SpellCastingManager.getInstance();
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Flash(this));
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Ghost(this));
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Heal(this));
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Cleanse(this));
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Barrier(this));
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Exhaust(this));
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Smite(this));
        summonerSpells.register(new dev.ixpu.leaguemechanics.entity.player.spells.Ignite(this));
        registerRunes();
        registerCommands();
        registerRegenTask();
        registerHotbarCleanupTask();
        registerDebuffTicker();

        Bukkit.getPluginManager().registerEvents(damageListener, this);
        Bukkit.getPluginManager().registerEvents(deathListener, this);
        Bukkit.getPluginManager().registerEvents(playerEventListener, this);
        Bukkit.getPluginManager().registerEvents(playerInventoryListener, this);
        Bukkit.getPluginManager().registerEvents(runeListener, this);
        Bukkit.getPluginManager().registerEvents(dashListener, this);
        Bukkit.getPluginManager().registerEvents(new dev.ixpu.leaguemechanics.listener.ClassPassiveListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ClassAbilitiesListener(this), this);
        Bukkit.getPluginManager().registerEvents(new SpellCastingListener(this), this);
        Bukkit.getPluginManager().registerEvents(ItemShopManager.getInstance(), this);
        dev.ixpu.leaguemechanics.manager.PartyManager.getInstance().enable(this);

        startRuneTicker();
        registerPlaceholders();

        getLogger().info("League Mechanics has been enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("League Mechanics is shutting down...");

        if (playerEventListener != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                playerEventListener.removeAllAttributeModifiers(player);
            }
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            SanguinePool.cleanup(player);
        }

        dev.ixpu.leaguemechanics.manager.PartyManager.getInstance().disable();

        dev.ixpu.leaguemechanics.entity.player.PlayerKDA.getInstance().saveAll();
        dev.ixpu.leaguemechanics.entity.player.PlayerKDA.getInstance().close();

        CooldownHandler glacial = runeRegistry != null ? runeRegistry.getRune("glacial-augment") : null;
        if (glacial instanceof dev.ixpu.leaguemechanics.rune.paths.inspiration.GlacialAugment glacialAugment) {
            glacialAugment.clearAllSnowBlocks();
        }

        if (runeRegistry != null) {
            runeRegistry.clearRegistry();
        }

        getLogger().info("League Mechanics has been disabled!");
    }

    private void startRuneTicker() {
        Bukkit.getScheduler().scheduleSyncRepeatingTask(this, () -> {
            if (runeManager != null) {
                runeManager.tickAllPlayerRunes();
            }
        }, 0L, 1L);
    }

    public static LeagueMechanics getInstance() {
        return instance;
    }


    public static boolean playerHasVerdantBarrier(Player player) {
        if (player == null) return false;
        for (ItemStack inv : player.getInventory().getContents()) {
            if (inv == null || inv.getType().isAir()) continue;
            if ("verdant-barrier".equals(dev.ixpu.leaguemechanics.util.ItemModifier.getItemId(inv))) {
                return true;
            }
        }
        return false;
    }

    public RuneRegistry getRuneRegistry() {
        return runeRegistry;
    }

    public RuneManager getRuneManager() {
        return runeManager;
    }

    public ItemStatsManager getStatsManager() {
        return itemStatsManager;
    }

    public PlayerEventListener getPlayerEventListener() {
        return playerEventListener;
    }

    public DamageListener getDamageListener() {
        return damageListener;
    }

    public RunePersistence getRunePersistence() {
        return runePersistence;
    }

    /** The rune dialog menu, null when the server has no dialog API (before Paper 1.21.7). */
    public dev.ixpu.leaguemechanics.dialog.RuneDialogs getRuneDialogs() {
        return runeDialogs;
    }

    private static boolean isDialogApiAvailable() {
        try {
            Class.forName("io.papermc.paper.dialog.Dialog");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public CommandHandler getCommandHandler() {
        return commandHandler;
    }

    public MySQLManager getMySQLManager() {
        return mySQLManager;
    }

    private void loadConfigs() {
        reloadConfig();
        ConfigFiles.merge(this, getConfig());
        ItemStatsData.getInstance().applyConfig(getConfig().getConfigurationSection("item-stats"));
        ItemShopData.getInstance().applyPrices(getConfig().getConfigurationSection("item-prices"));
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    public void reloadPlugin() {
        getLogger().info("Reloading LeagueMechanics configuration...");

        loadConfigs();
        debugMode = getConfig().getBoolean("debug", false);
        BuffManager.getInstance().reload(getConfig());

        if (runeRegistry != null) {
            runeRegistry.clearRegistry();
        }
        registerRunes();

        for (Player player : Bukkit.getOnlinePlayers()) {
            runeManager.loadPlayerRunes(player);
            dev.ixpu.leaguemechanics.entity.player.PlayerClass.loadPlayerClass(player);
        }

        getLogger().info("LeagueMechanics reload completed!");
    }

    private void registerCommands() {
        commandHandler = new CommandHandler(this, itemStatsManager, runeManager, runePersistence, playerEventListener);
        CommandTabCompletions tabCompleter = new CommandTabCompletions(runeRegistry);
        Objects.requireNonNull(getCommand("leaguemechanics")).setExecutor(commandHandler);
        Objects.requireNonNull(getCommand("leaguemechanics")).setTabCompleter(tabCompleter);

        if (isDialogApiAvailable()) {
            runeDialogs = new dev.ixpu.leaguemechanics.dialog.RuneDialogs(this);
        } else {
            getLogger().warning("The rune dialog menu needs Paper 1.21.7 or newer, use /lm runes select instead.");
        }
        org.bukkit.command.PluginCommand runeSelectionCommand = getCommand("runeselection");
        if (runeSelectionCommand != null) {
            runeSelectionCommand.setExecutor(new dev.ixpu.leaguemechanics.command.RuneDialogCommand(this));
        }

        org.bukkit.command.PluginCommand partyCommand = getCommand("party");
        if (partyCommand != null) {
            partyCommand.setExecutor((sender, command, label, args) ->
                    commandHandler.onCommand(sender, command, label, prependArg("party", args)));
            partyCommand.setTabCompleter((sender, command, alias, args) ->
                    tabCompleter.onTabComplete(sender, command, alias, prependArg("party", args)));
        }
        org.bukkit.command.PluginCommand forceChannelCommand = getCommand("force-channel");
        if (forceChannelCommand != null) {
            forceChannelCommand.setExecutor((sender, command, label, args) ->
                    commandHandler.onCommand(sender, command, label, prependArg("forcechannel", args)));
            forceChannelCommand.setTabCompleter((sender, command, alias, args) ->
                    tabCompleter.onTabComplete(sender, command, alias, prependArg("forcechannel", args)));
        }
        org.bukkit.command.PluginCommand forceStopChannelCommand = getCommand("force-stop-channel");
        if (forceStopChannelCommand != null) {
            forceStopChannelCommand.setExecutor((sender, command, label, args) ->
                    commandHandler.onCommand(sender, command, label, prependArg("forcestopchannel", args)));
            forceStopChannelCommand.setTabCompleter((sender, command, alias, args) ->
                    tabCompleter.onTabComplete(sender, command, alias, prependArg("forcestopchannel", args)));
        }
        getLogger().info("Commands registered!");
    }

    private static String[] prependArg(String first, String[] args) {
        String[] result = new String[args.length + 1];
        result[0] = first;
        System.arraycopy(args, 0, result, 1, args.length);
        return result;
    }

    public void registerRegenTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                ItemStatsManager itemStatsManager = getStatsManager();

                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.isDead() || player.getHealth() <= 0) {
                        continue;
                    }

                    double healthRegen = PlayerStats.getOrCreate(player).getPlayerHR(player);
                    double saturationRegen = itemStatsManager.getItemSR(player) + BuffManager.getInstance().getBonus(player, BuffManager.Stat.SR);

                    dev.ixpu.leaguemechanics.entity.player.PlayerStats ps = dev.ixpu.leaguemechanics.entity.player.PlayerStats.getOrCreate(player);
                    double effectiveHR = ps.getEffectiveHealthRegen(player, healthRegen);

                    if (effectiveHR > 0 && !UndyingRage.isActive(player)) {
                        double newHealth = Math.min(player.getHealth() + effectiveHR, player.getMaxHealth());
                        player.setHealth(newHealth);
                    }

                    if (saturationRegen > 0) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION, 1, (int) saturationRegen, false, false));
                    }
                }
            }
        }.runTaskTimer(this, 0, 100);
    }

    public void registerHotbarCleanupTask() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    ItemStack[] inventoryContents = player.getInventory().getContents();
                    for (int i = 0; i < 9; i++) {
                        ItemStack item = inventoryContents[i];
                        if (item != null && !item.getType().isAir() && ItemModifier.getItemId(item) != null) {
                            playerEventListener.removeFromHotbar(player, i);
                        }
                    }
                    if (inventoryContents[40] != null && !inventoryContents[40].getType().isAir() && ItemModifier.getItemId(inventoryContents[40]) != null) {
                        playerEventListener.removeFromHotbar(player, 40);
                    }
                }
            }
        }.runTaskTimer(this, 0, 0L);
    }

    public void registerDebuffTicker() {
        DebuffManager.getInstance();
        DebuffTicker ticker = new DebuffTicker();
        new BukkitRunnable() {
            @Override
            public void run() {
                DebuffManager.getInstance().tickAll();
                BuffManager.getInstance().tickAll();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    ticker.tick(player, null);
                }
            }
        }.runTaskTimer(this, 0, 1L);
    }

    private void registerPlaceholders() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderRegistry(this).register();
            getLogger().info("PlaceholderAPI placeholders registered!");
        } else {
            getLogger().warning("PlaceholderAPI not found! Placeholders will not work.");
        }
    }

    private void registerRunes() {
        FileConfiguration config = getConfig();

        PressTheAttack pressTheAttack = new PressTheAttack(config, playerEventListener);
        loadRuneCooldown(pressTheAttack, "runes.keystones.precision.press-the-attack.cooldown");
        runeRegistry.registerRune(pressTheAttack);

        LethalTempo lethalTempo = new LethalTempo(config, playerEventListener);
        loadRuneCooldown(lethalTempo, "runes.keystones.precision.lethal-tempo.cooldown");
        runeRegistry.registerRune(lethalTempo);

        Conqueror conqueror = new Conqueror(config, playerEventListener);
        loadRuneCooldown(conqueror, "runes.keystones.precision.conqueror.cooldown");
        runeRegistry.registerRune(conqueror);

        FleetFootwork fleetFootwork = new FleetFootwork(config);
        loadRuneCooldown(fleetFootwork, "runes.keystones.precision.fleet-footwork.cooldown");
        runeRegistry.registerRune(fleetFootwork);

        Electrocute electrocute = new Electrocute(config, playerEventListener);
        loadRuneCooldown(electrocute, "runes.keystones.domination.electrocute.cooldown");
        runeRegistry.registerRune(electrocute);

        DarkHarvest darkHarvest = new DarkHarvest(config, playerEventListener);
        loadRuneCooldown(darkHarvest, "runes.keystones.domination.dark-harvest.cooldown");
        runeRegistry.registerRune(darkHarvest);

        HailOfBlades hailOfBlades = new HailOfBlades(config, playerEventListener);
        loadRuneCooldown(hailOfBlades, "runes.keystones.domination.hail-of-blades.cooldown");
        runeRegistry.registerRune(hailOfBlades);

        GraspOfTheUndying grasp = new GraspOfTheUndying(config, playerEventListener);
        loadRuneCooldown(grasp, "runes.keystones.resolve.grasp-of-the-undying.cooldown");
        runeRegistry.registerRune(grasp);

        AfterShock aftershock = new AfterShock(config, playerEventListener);
        loadRuneCooldown(aftershock, "runes.keystones.resolve.aftershock.cooldown");
        runeRegistry.registerRune(aftershock);

        Guardian guardian = new Guardian(config);
        loadRuneCooldown(guardian, "runes.keystones.resolve.guardian.cooldown");
        runeRegistry.registerRune(guardian);

        ArcaneComet arcaneComet = new ArcaneComet(config, this, playerEventListener);
        loadRuneCooldown(arcaneComet, "runes.keystones.sorcery.arcane-comet.cooldown");
        runeRegistry.registerRune(arcaneComet);

        StormRaiderSurge stormRaiderSurge = new StormRaiderSurge(config, playerEventListener);
        loadRuneCooldown(stormRaiderSurge, "runes.keystones.sorcery.storm-raider-surge.cooldown");
        runeRegistry.registerRune(stormRaiderSurge);

        DeathfireTorch deathfireTorch = new DeathfireTorch(config, playerEventListener);
        runeRegistry.registerRune(deathfireTorch);

        GlacialAugment glacialAugment = new GlacialAugment(config, this);
        loadRuneCooldown(glacialAugment, "runes.keystones.inspiration.glacial-augment.cooldown");
        runeRegistry.registerRune(glacialAugment);

        FirstStrike firstStrike = new FirstStrike(config, this, playerEventListener);
        loadRuneCooldown(firstStrike, "runes.keystones.inspiration.first-strike.cooldown");
        runeRegistry.registerRune(firstStrike);

        // Primary slot 1 - Domination
        runeRegistry.registerRune(new CheapShot(config, playerEventListener));
        runeRegistry.registerRune(new TasteOfBlood(config, playerEventListener));
        runeRegistry.registerRune(new SuddenImpact(config, playerEventListener));

        // Primary slot 1 - Precision
        runeRegistry.registerRune(new AbsorbLife(config, playerEventListener));
        runeRegistry.registerRune(new Triumph(config, playerEventListener));
        runeRegistry.registerRune(new PresenceOfMind(config, playerEventListener));

        // Primary slot 1 - Sorcery
        runeRegistry.registerRune(new AxiomArcanist(config, playerEventListener));
        runeRegistry.registerRune(new ManaflowBand(config, playerEventListener));
        runeRegistry.registerRune(new NimbusCloak(config, playerEventListener));

        // Primary slot 1 - Resolve
        runeRegistry.registerRune(new Demolish(config, playerEventListener));
        runeRegistry.registerRune(new FontOfLife(config, playerEventListener));
        runeRegistry.registerRune(new ShieldBash(config, playerEventListener));

        // Primary slot 2 - Domination
        runeRegistry.registerRune(new SixthSense(config, playerEventListener));
        runeRegistry.registerRune(new GrislyMementos(config, playerEventListener));

        // Primary slot 3 - Domination
        runeRegistry.registerRune(new TreasureHunter(config, playerEventListener));
        runeRegistry.registerRune(new RelentlessHunter(config, playerEventListener));
        runeRegistry.registerRune(new UltimateHunter(config, playerEventListener));

        // Primary slot 3 - Precision
        runeRegistry.registerRune(new CoupDeGrace(config, playerEventListener));
        runeRegistry.registerRune(new CutDown(config, playerEventListener));
        runeRegistry.registerRune(new LastStand(config, playerEventListener));

        // Primary slot 3 - Sorcery
        runeRegistry.registerRune(new Scorch(config, playerEventListener));
        runeRegistry.registerRune(new WaterWalking(config, playerEventListener));
        runeRegistry.registerRune(new GatheringStorm(config, playerEventListener));

        // Primary slot 3 - Resolve
        runeRegistry.registerRune(new Overgrowth(config, playerEventListener));
        runeRegistry.registerRune(new Revitalize(config, playerEventListener));
        runeRegistry.registerRune(new Unflinching(config, playerEventListener));

        // Primary slot 2 - Precision
        runeRegistry.registerRune(new LegendAlacrity(config, playerEventListener));
        runeRegistry.registerRune(new LegendHaste(config, playerEventListener));
        runeRegistry.registerRune(new LegendBloodline(config, playerEventListener));

        // Primary slot 2 - Sorcery
        runeRegistry.registerRune(new Transcendence(config, playerEventListener));
        runeRegistry.registerRune(new Celerity(config, playerEventListener));
        runeRegistry.registerRune(new AbsoluteFocus(config, playerEventListener));

        // Primary slot 2 - Resolve
        runeRegistry.registerRune(new Conditioning(config, playerEventListener));
        runeRegistry.registerRune(new SecondWind(config, playerEventListener));
        runeRegistry.registerRune(new BonePlating(config, playerEventListener));

        getLogger().info(() -> "Registered " + runeRegistry.getAllRunes().size() + " runes");
    }

    private void loadRuneCooldown(CooldownHandler rune, String configPath) {
        if (getConfig().contains(configPath)) {
            double cooldown = getConfig().getDouble(configPath);
            rune.setCooldownSeconds(cooldown);
            getLogger().info(() -> "Loaded cooldown for " + rune.getId() + ": " + cooldown + "s");
        }
    }
}