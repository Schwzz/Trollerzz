package com.swartzz.troll;

import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.XMaterial;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.WeatherType;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class TrollManager {

    private final TrollPlugin plugin;
    private final Map<UUID, TrollData> playerData = new HashMap<>();
    private final Map<UUID, BukkitTask> soundTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> tntTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> hauntTasks = new HashMap<>();
    private final Map<UUID, Integer> hotbarSwitches = new HashMap<>();
    private final Map<UUID, BukkitTask> fakeDeathTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> gravityTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> phantomLootTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> fakeThreatTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> chickenTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> rainTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> fakeThreatHideTasks = new HashMap<>();
    private final Map<UUID, TNTPrimed> activeTnt = new HashMap<>();
    private final Map<UUID, UUID> phantomLootItems = new HashMap<>();
    private final Map<UUID, BossBar> fakeThreatBars = new HashMap<>();
    private final Map<UUID, UUID> hauntVillagers = new HashMap<>();
    private final Map<UUID, List<Chicken>> stalkerChickens = new HashMap<>();
    private final Map<UUID, WeatherType> previousWeather = new HashMap<>();
    private final Set<UUID> hauntCooldowns = new HashSet<>();
    private final Random random = new Random();

    private static final String[] AMBIENT_SOUNDS = {
            "ENTITY_ENDERMAN_AMBIENT",
            "ENTITY_GHAST_AMBIENT",
            "ENTITY_WITHER_AMBIENT",
            "AMBIENT_CAVE",
            "ENTITY_ELDER_GUARDIAN_AMBIENT",
            "ENTITY_WITCH_AMBIENT",
            "ENTITY_ZOMBIE_AMBIENT",
            "ENTITY_SKELETON_AMBIENT"
    };

    private static final String[] DEATH_REASONS = {
            "%s was slain by a Zombie",
            "%s was shot by a Skeleton",
            "%s was fireballed by a Blaze",
            "%s tried to swim in lava",
            "%s fell from a high place",
            "%s was killed by a Creeper",
            "%s was blown up by a Creeper",
            "%s went up in flames",
            "%s suffocated in a wall",
            "%s was slain by a Witch"
    };

    public TrollManager(TrollPlugin plugin) {
        this.plugin = plugin;
    }

    public TrollData getData(UUID uuid) {
        return playerData.computeIfAbsent(uuid, TrollData::new);
    }

    public boolean isActive(UUID uuid, TrollType type) {
        TrollData data = playerData.get(uuid);
        return data != null && data.isActive(type);
    }

    public void toggleTroll(Player target, TrollType type) {
        if (isActive(target.getUniqueId(), type)) {
            disableTroll(target, type);
        } else {
            enableTroll(target, type);
        }
    }

    public void enableTroll(Player target, TrollType type) {
        getData(target.getUniqueId()).enable(type);
        switch (type) {
            case SOUND -> startSoundTask(target);
            case TNT -> startTNTTask(target);
            case HAUNT -> startHauntTask(target);
            case FAKE_DEATH -> startFakeDeathTask(target);
            case GRAVITY_FLIP -> startGravityFlipTask(target);
            case PHANTOM_LOOT -> startPhantomLootTask(target);
            case FAKE_THREAT -> startFakeThreatTask(target);
            case CHICKEN_STALKER -> startChickenTask(target);
            case PERSONAL_RAIN -> startRainTask(target);
            default -> {}
        }
    }

    public void disableTroll(Player target, TrollType type) {
        getData(target.getUniqueId()).disable(type);
        switch (type) {
            case SOUND -> cancelTask(soundTasks, target.getUniqueId());
            case TNT -> {
                cancelTask(tntTasks, target.getUniqueId());
                removeTnt(target.getUniqueId());
            }
            case HAUNT -> {
                cancelTask(hauntTasks, target.getUniqueId());
                removeHauntVillager(target.getUniqueId());
                hauntCooldowns.remove(target.getUniqueId());
            }
            case HOTBAR_SHUFFLE -> hotbarSwitches.remove(target.getUniqueId());
            case FAKE_DEATH -> cancelTask(fakeDeathTasks, target.getUniqueId());
            case GRAVITY_FLIP -> cancelTask(gravityTasks, target.getUniqueId());
            case PHANTOM_LOOT -> {
                cancelTask(phantomLootTasks, target.getUniqueId());
                removePhantomLoot(target.getUniqueId());
            }
            case FAKE_THREAT -> {
                cancelTask(fakeThreatTasks, target.getUniqueId());
                clearFakeThreatDisplay(target.getUniqueId());
            }
            case CHICKEN_STALKER -> {
                cancelTask(chickenTasks, target.getUniqueId());
                removeStalkerChicken(target.getUniqueId());
            }
            case PERSONAL_RAIN -> stopRainTask(target);
            default -> {}
        }
    }

    public void resetTrolls(Player target) {
        UUID uuid = target.getUniqueId();
        TrollData data = playerData.get(uuid);
        if (data == null) return;
        Set<TrollType> activeCopy = data.getActiveTrolls().isEmpty()
                ? EnumSet.noneOf(TrollType.class)
                : EnumSet.copyOf(data.getActiveTrolls());
        for (TrollType type : activeCopy) {
            disableTroll(target, type);
        }
        playerData.remove(uuid);
    }

    public void onPlayerQuit(Player player) {
        resetTrolls(player);
    }

    public void onPlayerJoin(Player player) {
        TrollData data = playerData.get(player.getUniqueId());
        if (data == null || data.getActiveTrolls().isEmpty()) return;
        for (TrollType type : EnumSet.copyOf(data.getActiveTrolls())) {
            switch (type) {
                case SOUND -> startSoundTask(player);
                case TNT -> startTNTTask(player);
                case HAUNT -> startHauntTask(player);
                case FAKE_DEATH -> startFakeDeathTask(player);
                case GRAVITY_FLIP -> startGravityFlipTask(player);
                case PHANTOM_LOOT -> startPhantomLootTask(player);
                case FAKE_THREAT -> startFakeThreatTask(player);
                case CHICKEN_STALKER -> startChickenTask(player);
                case PERSONAL_RAIN -> startRainTask(player);
                default -> {}
            }
        }
    }

    private void startSoundTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(soundTasks, uuid);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) {
                cancelTask(soundTasks, uuid);
                return;
            }
            String soundName = AMBIENT_SOUNDS[random.nextInt(AMBIENT_SOUNDS.length)];
            XSound.matchXSound(soundName).ifPresent(s -> s.play(p));
        }, 600L, 600L);
        soundTasks.put(uuid, task);
    }

    private void startTNTTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(tntTasks, uuid);
        removeTnt(uuid);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) {
                cancelTask(tntTasks, uuid);
                removeTnt(uuid);
                return;
            }
            Location spawnLoc = p.getLocation().clone().add(
                    random.nextInt(7) - 3,
                    3 + random.nextInt(3),
                    random.nextInt(7) - 3
            );
            TNTPrimed tnt = p.getWorld().spawn(spawnLoc, TNTPrimed.class);
            tnt.setFuseTicks(60);
            tnt.setYield(0);
            tnt.setIsIncendiary(false);
            tnt.setMetadata("trollTNT", new FixedMetadataValue(plugin, true));
            activeTnt.put(uuid, tnt);
            XSound.matchXSound("ENTITY_TNT_PRIMED").ifPresent(s -> s.play(p));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (tnt.isValid() && p.isOnline() && isActive(uuid, TrollType.TNT)) {
                    XSound.matchXSound("ENTITY_TNT_PRIMED").ifPresent(s -> s.play(p));
                }
            }, 40L);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (tnt.isValid()) tnt.remove();
                activeTnt.remove(uuid, tnt);
            }, 58L);
        }, 200L, 200L);
        tntTasks.put(uuid, task);
    }

    private void removeTnt(UUID uuid) {
        TNTPrimed tnt = activeTnt.remove(uuid);
        if (tnt != null) tnt.remove();
    }

    private void startHauntTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(hauntTasks, uuid);
        removeHauntVillager(uuid);

        Player p = Bukkit.getPlayer(uuid);
        if (p == null) return;

        Location spawnLoc = getRandomNearbyLocation(p.getLocation(), 8, 12);
        Villager villager = p.getWorld().spawn(spawnLoc, Villager.class, v -> {
            v.setSilent(true);
            v.setAI(false);
            v.setInvulnerable(true);
            v.setCustomNameVisible(false);
            v.setRemoveWhenFarAway(false);
        });
        hauntVillagers.put(uuid, villager.getUniqueId());

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player pl = Bukkit.getPlayer(uuid);
            UUID villagerUID = hauntVillagers.get(uuid);
            if (pl == null || !pl.isOnline() || villagerUID == null) {
                cancelTask(hauntTasks, uuid);
                removeHauntVillager(uuid);
                return;
            }
            Entity v = Bukkit.getEntity(villagerUID);
            if (v == null || v.isDead()) {
                hauntVillagers.remove(uuid);
                cancelTask(hauntTasks, uuid);
                return;
            }
            if (!hauntCooldowns.contains(uuid) && isLookingAt(pl, v)) {
                XSound.matchXSound("ENTITY_ENDERMAN_SCREAM").ifPresent(s -> s.play(pl));
                Location farLoc = getRandomNearbyLocation(pl.getLocation(), 25, 35);
                v.teleport(farLoc);
                hauntCooldowns.add(uuid);
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    hauntCooldowns.remove(uuid);
                    Player returnTarget = Bukkit.getPlayer(uuid);
                    UUID returnVillagerUID = hauntVillagers.get(uuid);
                    if (returnTarget == null || !returnTarget.isOnline() || returnVillagerUID == null) return;
                    Entity returnVillager = Bukkit.getEntity(returnVillagerUID);
                    if (returnVillager == null || returnVillager.isDead()) return;
                    Location returnLoc = getRandomNearbyLocation(returnTarget.getLocation(), 6, 10);
                    returnVillager.teleport(returnLoc);
                }, 60L);
            } else if (!hauntCooldowns.contains(uuid)) {
                double dist = v.getLocation().distance(pl.getLocation());
                if (dist > 6) {
                    Vector dir = pl.getLocation().getDirection().normalize();
                    Location behind = pl.getLocation().clone().subtract(dir.multiply(3));
                    behind.setY(pl.getLocation().getY());
                    v.teleport(behind);
                }
            }
        }, 10L, 10L);
        hauntTasks.put(uuid, task);
    }

    private void startRainTask(Player target) {
        UUID uuid = target.getUniqueId();
        stopRainTask(target);
        previousWeather.put(uuid, target.getPlayerWeather());
        target.setPlayerWeather(WeatherType.DOWNFALL);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                cancelTask(rainTasks, uuid);
                previousWeather.remove(uuid);
                return;
            }
            String sound = random.nextBoolean() ? "ENTITY_LIGHTNING_BOLT_THUNDER" : "ENTITY_LIGHTNING_BOLT_IMPACT";
            XSound.matchXSound(sound).ifPresent(s -> s.play(player));
        }, 100L, 160L);
        rainTasks.put(uuid, task);
    }

    private void stopRainTask(Player player) {
        UUID uuid = player.getUniqueId();
        cancelTask(rainTasks, uuid);
        if (!previousWeather.containsKey(uuid)) return;
        WeatherType weather = previousWeather.remove(uuid);
        if (weather == null) player.resetPlayerWeather();
        else player.setPlayerWeather(weather);
    }

    private void startChickenTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(chickenTasks, uuid);
        removeStalkerChicken(uuid);
        stalkerChickens.put(uuid, new ArrayList<>());
        addStalkerChicken(target);
        int[] ticks = {0};
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                cancelTask(chickenTasks, uuid);
                removeStalkerChicken(uuid);
                return;
            }
            List<Chicken> chickens = stalkerChickens.get(uuid);
            if (chickens == null) return;
            ticks[0]++;
            for (int i = 0; i < chickens.size(); i++) {
                Chicken chicken = chickens.get(i);
                if (!chicken.isValid() || chicken.isDead()) {
                    chicken.remove();
                    chicken = spawnStalkerChicken(player);
                    chickens.set(i, chicken);
                }
                if (!chicken.getWorld().equals(player.getWorld())
                        || chicken.getLocation().distanceSquared(player.getLocation()) > 9.0) {
                    Vector direction = player.getLocation().getDirection().setY(0);
                    if (direction.lengthSquared() < 0.01) direction = new Vector(0, 0, 1);
                    Location behind = player.getLocation().clone().subtract(direction.normalize().multiply(2));
                    chicken.teleport(behind);
                }
                if ((ticks[0] + i) % 4 == 0) {
                    XSound.matchXSound("ENTITY_CHICKEN_AMBIENT").ifPresent(sound -> sound.play(player));
                }
            }
        }, 1L, 10L);
        chickenTasks.put(uuid, task);
    }

    public void addStalkerChicken(Player player) {
        if (!isActive(player.getUniqueId(), TrollType.CHICKEN_STALKER)) return;
        List<Chicken> chickens = stalkerChickens.get(player.getUniqueId());
        if (chickens == null || chickens.size() >= 10) return;
        chickens.add(spawnStalkerChicken(player));
    }

    private Chicken spawnStalkerChicken(Player player) {
        return player.getWorld().spawn(player.getLocation(), Chicken.class, chicken -> {
            chicken.setAI(false);
            chicken.setSilent(true);
            chicken.setInvisible(true);
            chicken.setInvulnerable(true);
            chicken.setCollidable(false);
            chicken.setPersistent(false);
            chicken.setRemoveWhenFarAway(false);
        });
    }

    private void removeStalkerChicken(UUID playerUUID) {
        List<Chicken> chickens = stalkerChickens.remove(playerUUID);
        if (chickens != null) chickens.forEach(Chicken::remove);
    }

    public void onHotbarSwitch(Player player) {
        UUID uuid = player.getUniqueId();
        if (!isActive(uuid, TrollType.HOTBAR_SHUFFLE)) return;
        int switches = hotbarSwitches.merge(uuid, 1, Integer::sum);
        if (switches < 4) return;
        hotbarSwitches.remove(uuid);
        ItemStack[] hotbar = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            hotbar[i] = player.getInventory().getItem(i);
        }
        ArrayList<ItemStack> items = new ArrayList<>(Arrays.asList(hotbar));
        Collections.shuffle(items, random);
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, items.get(i));
        }
        player.updateInventory();
    }

    private void startFakeDeathTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(fakeDeathTasks, uuid);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) {
                cancelTask(fakeDeathTasks, uuid);
                return;
            }
            String template = DEATH_REASONS[random.nextInt(DEATH_REASONS.length)];
            String message = String.format(template, p.getName());
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!online.getUniqueId().equals(uuid)) {
                    online.sendMessage("§c" + message);
                }
            }
        }, 600L, 600L);
        fakeDeathTasks.put(uuid, task);
    }

    private void startGravityFlipTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(gravityTasks, uuid);
        // Launch every 7-12 seconds (140-240 ticks), using a fixed 8s interval
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) {
                cancelTask(gravityTasks, uuid);
                return;
            }
            // Only launch if the player is on the ground to avoid stacking launches
            if (p.isOnGround()) {
                p.setVelocity(new Vector(
                        (random.nextDouble() - 0.5) * 0.4,
                        1.1 + random.nextDouble() * 0.4,
                        (random.nextDouble() - 0.5) * 0.4
                ));
            }
        }, 160L, 160L);
        gravityTasks.put(uuid, task);
    }

    private void startPhantomLootTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(phantomLootTasks, uuid);
        removePhantomLoot(uuid);
        int[] intervals = {0};
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                cancelTask(phantomLootTasks, uuid);
                removePhantomLoot(uuid);
                return;
            }

            UUID itemUUID = phantomLootItems.get(uuid);
            if (itemUUID != null) {
                Entity entity = Bukkit.getEntity(itemUUID);
                if (!(entity instanceof Item item) || item.isDead()) {
                    phantomLootItems.remove(uuid);
                } else if (item.getWorld().equals(player.getWorld())
                        && item.getLocation().distanceSquared(player.getLocation()) <= 2.25) {
                    removePhantomLoot(uuid);
                }
            }

            if (++intervals[0] >= 40) {
                intervals[0] = 0;
                if (!phantomLootItems.containsKey(uuid)) spawnPhantomLoot(player);
            }
        }, 10L, 10L);
        phantomLootTasks.put(uuid, task);
    }

    private void spawnPhantomLoot(Player player) {
        String materialName = random.nextBoolean() ? "DIAMOND" : "EMERALD";
        ItemStack loot = XMaterial.matchXMaterial(materialName)
                .map(XMaterial::parseItem)
                .orElse(null);
        if (loot == null) return;

        Location location = player.getLocation().clone().add(
                random.nextDouble() * 8 - 4,
                0.4,
                random.nextDouble() * 8 - 4
        );
        Item item = player.getWorld().dropItem(location, loot);
        item.setPickupDelay(0);
        item.setTicksLived(5900);
        item.setMetadata("trollPhantomLoot", new FixedMetadataValue(plugin, true));
        phantomLootItems.put(player.getUniqueId(), item.getUniqueId());
    }

    private void startFakeThreatTask(Player target) {
        UUID uuid = target.getUniqueId();
        cancelTask(fakeThreatTasks, uuid);
        clearFakeThreatDisplay(uuid);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                cancelTask(fakeThreatTasks, uuid);
                clearFakeThreatDisplay(uuid);
                return;
            }
            showFakeThreat(player);
        }, 600L, 600L);
        fakeThreatTasks.put(uuid, task);
    }

    private void showFakeThreat(Player player) {
        UUID uuid = player.getUniqueId();
        clearFakeThreatDisplay(uuid);
        boolean raid = random.nextBoolean();
        BossBar bar = Bukkit.createBossBar(
                raid ? "§c§lRAID INCOMING" : "§5§lWITHER APPROACHING",
                raid ? BarColor.RED : BarColor.PURPLE,
                raid ? BarStyle.SEGMENTED_10 : BarStyle.SOLID
        );
        bar.setProgress(1.0);
        bar.addPlayer(player);
        fakeThreatBars.put(uuid, bar);
        XSound.matchXSound("ENTITY_WITHER_SPAWN").ifPresent(sound -> sound.play(player));

        BukkitTask hideTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            fakeThreatHideTasks.remove(uuid);
            BossBar activeBar = fakeThreatBars.remove(uuid);
            if (activeBar != null) activeBar.removeAll();
        }, 100L);
        fakeThreatHideTasks.put(uuid, hideTask);
    }

    private void clearFakeThreatDisplay(UUID uuid) {
        cancelTask(fakeThreatHideTasks, uuid);
        BossBar bar = fakeThreatBars.remove(uuid);
        if (bar != null) bar.removeAll();
    }

    private void removePhantomLoot(UUID playerUUID) {
        UUID itemUUID = phantomLootItems.remove(playerUUID);
        if (itemUUID == null) return;
        Entity entity = Bukkit.getEntity(itemUUID);
        if (entity != null) entity.remove();
    }

    public void onPhantomLootPickup(Item item) {
        phantomLootItems.entrySet().removeIf(entry -> entry.getValue().equals(item.getUniqueId()));
        item.remove();
    }

    private boolean isLookingAt(Player player, Entity entity) {
        Vector toEntity = entity.getLocation().add(0, 1, 0).toVector()
                .subtract(player.getEyeLocation().toVector());
        if (toEntity.lengthSquared() == 0) return false;
        toEntity.normalize();
        double dot = toEntity.dot(player.getEyeLocation().getDirection());
        return dot > 0.95;
    }

    private Location getRandomNearbyLocation(Location base, int minDist, int maxDist) {
        double angle = random.nextDouble() * 2 * Math.PI;
        double dist = minDist + random.nextDouble() * (maxDist - minDist);
        double x = base.getX() + dist * Math.cos(angle);
        double z = base.getZ() + dist * Math.sin(angle);
        return new Location(base.getWorld(), x, base.getY(), z);
    }

    private void cancelTask(Map<UUID, BukkitTask> taskMap, UUID uuid) {
        BukkitTask task = taskMap.remove(uuid);
        if (task != null) task.cancel();
    }

    private void removeHauntVillager(UUID playerUUID) {
        UUID villagerUUID = hauntVillagers.remove(playerUUID);
        if (villagerUUID != null) {
            Entity entity = Bukkit.getEntity(villagerUUID);
            if (entity != null) entity.remove();
        }
    }

    public void cleanup() {
        soundTasks.values().forEach(BukkitTask::cancel);
        tntTasks.values().forEach(BukkitTask::cancel);
        hauntTasks.values().forEach(BukkitTask::cancel);
        fakeDeathTasks.values().forEach(BukkitTask::cancel);
        gravityTasks.values().forEach(BukkitTask::cancel);
        phantomLootTasks.values().forEach(BukkitTask::cancel);
        fakeThreatTasks.values().forEach(BukkitTask::cancel);
        chickenTasks.values().forEach(BukkitTask::cancel);
        rainTasks.values().forEach(BukkitTask::cancel);
        fakeThreatHideTasks.values().forEach(BukkitTask::cancel);
        soundTasks.clear();
        tntTasks.clear();
        hauntTasks.clear();
        hotbarSwitches.clear();
        fakeDeathTasks.clear();
        gravityTasks.clear();
        phantomLootTasks.clear();
        fakeThreatTasks.clear();
        chickenTasks.clear();
        rainTasks.clear();
        fakeThreatHideTasks.clear();
        activeTnt.values().forEach(Entity::remove);
        activeTnt.clear();
        phantomLootItems.values().forEach(itemUUID -> {
            Entity entity = Bukkit.getEntity(itemUUID);
            if (entity != null) entity.remove();
        });
        phantomLootItems.clear();
        fakeThreatBars.values().forEach(BossBar::removeAll);
        fakeThreatBars.clear();
        hauntVillagers.forEach((playerUUID, villagerUUID) -> {
            Entity e = Bukkit.getEntity(villagerUUID);
            if (e != null) e.remove();
        });
        hauntVillagers.clear();
        stalkerChickens.values().forEach(chickens -> chickens.forEach(Chicken::remove));
        stalkerChickens.clear();
        previousWeather.forEach((uuid, weather) -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                if (weather == null) player.resetPlayerWeather();
                else player.setPlayerWeather(weather);
            }
        });
        previousWeather.clear();
        hauntCooldowns.clear();
        playerData.clear();
    }
}