package net.tutla.pvpPlus.fight;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;

/**
 * Everything a fight changes about a player, captured before they enter it so it can be
 * given back afterwards: inventory (storage, armor and off hand), game mode, health, hunger,
 * XP, potion effects, fire, flight and where they were standing.
 */
public final class PlayerSnapshot {

    private final ItemStack[] inventory;
    private final GameMode gameMode;
    private final double health;
    private final int foodLevel;
    private final float saturation;
    private final float exhaustion;
    private final int level;
    private final float exp;
    private final int fireTicks;
    private final boolean allowFlight;
    private final boolean flying;
    private final Collection<PotionEffect> effects;
    private final Location location;

    private PlayerSnapshot(ItemStack[] inventory, GameMode gameMode, double health, int foodLevel,
                           float saturation, float exhaustion, int level, float exp, int fireTicks,
                           boolean allowFlight, boolean flying, Collection<PotionEffect> effects,
                           Location location) {
        this.inventory = inventory;
        this.gameMode = gameMode;
        this.health = health;
        this.foodLevel = foodLevel;
        this.saturation = saturation;
        this.exhaustion = exhaustion;
        this.level = level;
        this.exp = exp;
        this.fireTicks = fireTicks;
        this.allowFlight = allowFlight;
        this.flying = flying;
        this.effects = effects;
        this.location = location;
    }

    public static PlayerSnapshot capture(Player p) {
        ItemStack[] contents = p.getInventory().getContents();
        ItemStack[] copy = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            copy[i] = contents[i] == null ? null : contents[i].clone();
        }
        return new PlayerSnapshot(
                copy,
                p.getGameMode(),
                p.getHealth(),
                p.getFoodLevel(),
                p.getSaturation(),
                p.getExhaustion(),
                p.getLevel(),
                p.getExp(),
                p.getFireTicks(),
                p.getAllowFlight(),
                p.isFlying(),
                new ArrayList<>(p.getActivePotionEffects()),
                p.getLocation().clone()
        );
    }

    /** Gives the player back everything except their position (the caller decides where they go). */
    public void apply(Player p) {
        p.getInventory().clear();
        ItemStack[] copy = new ItemStack[inventory.length];
        for (int i = 0; i < inventory.length; i++) {
            copy[i] = inventory[i] == null ? null : inventory[i].clone();
        }
        p.getInventory().setContents(copy);

        p.setGameMode(gameMode);
        AttributeInstance maxHealth = p.getAttribute(Attribute.MAX_HEALTH);
        double max = maxHealth != null ? maxHealth.getValue() : 20.0;
        p.setHealth(Math.max(0.5, Math.min(health, max)));
        p.setFoodLevel(foodLevel);
        p.setSaturation(saturation);
        p.setExhaustion(exhaustion);
        p.setLevel(level);
        p.setExp(exp);
        p.setFireTicks(fireTicks);

        for (PotionEffect active : p.getActivePotionEffects()) {
            p.removePotionEffect(active.getType());
        }
        p.addPotionEffects(effects);

        // Creative and spectator always allow flight; only restore it where it is a choice.
        if (gameMode == GameMode.SURVIVAL || gameMode == GameMode.ADVENTURE) {
            p.setAllowFlight(allowFlight);
            if (allowFlight) p.setFlying(flying);
        }
        p.updateInventory();
    }

    public Location getLocation() { return location; }

    // -------------------------------------------------------------------------
    // Disk format (YAML). Items are stored with Paper's serializeAsBytes so all
    // item data (shulker contents, enchantments, custom data) survives.
    // -------------------------------------------------------------------------

    public YamlConfiguration toYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("format", 1);
        List<String> items = new ArrayList<>(inventory.length);
        for (ItemStack item : inventory) {
            items.add(item == null || item.getType().isAir()
                    ? ""
                    : Base64.getEncoder().encodeToString(item.serializeAsBytes()));
        }
        yaml.set("inventory", items);
        yaml.set("game-mode", gameMode.name());
        yaml.set("health", health);
        yaml.set("food-level", foodLevel);
        yaml.set("saturation", (double) saturation);
        yaml.set("exhaustion", (double) exhaustion);
        yaml.set("level", level);
        yaml.set("exp", (double) exp);
        yaml.set("fire-ticks", fireTicks);
        yaml.set("allow-flight", allowFlight);
        yaml.set("flying", flying);
        yaml.set("effects", new ArrayList<>(effects));
        if (location != null && location.getWorld() != null) {
            // Stored as plain values: a Location object would fail to load if its world is gone.
            yaml.set("location.world", location.getWorld().getName());
            yaml.set("location.x", location.getX());
            yaml.set("location.y", location.getY());
            yaml.set("location.z", location.getZ());
            yaml.set("location.yaw", (double) location.getYaw());
            yaml.set("location.pitch", (double) location.getPitch());
        }
        return yaml;
    }

    public static PlayerSnapshot fromYaml(YamlConfiguration yaml) {
        List<String> items = yaml.getStringList("inventory");
        ItemStack[] inventory = new ItemStack[items.size()];
        for (int i = 0; i < items.size(); i++) {
            String encoded = items.get(i);
            inventory[i] = encoded == null || encoded.isEmpty()
                    ? null
                    : ItemStack.deserializeBytes(Base64.getDecoder().decode(encoded));
        }

        List<PotionEffect> effects = new ArrayList<>();
        List<?> rawEffects = yaml.getList("effects");
        if (rawEffects != null) {
            for (Object o : rawEffects) {
                if (o instanceof PotionEffect effect) effects.add(effect);
            }
        }

        GameMode gameMode;
        try {
            gameMode = GameMode.valueOf(yaml.getString("game-mode", "SURVIVAL"));
        } catch (IllegalArgumentException e) {
            gameMode = GameMode.SURVIVAL;
        }

        return new PlayerSnapshot(
                inventory,
                gameMode,
                yaml.getDouble("health", 20.0),
                yaml.getInt("food-level", 20),
                (float) yaml.getDouble("saturation", 5.0),
                (float) yaml.getDouble("exhaustion", 0.0),
                yaml.getInt("level", 0),
                (float) yaml.getDouble("exp", 0.0),
                yaml.getInt("fire-ticks", 0),
                yaml.getBoolean("allow-flight", false),
                yaml.getBoolean("flying", false),
                effects,
                readLocation(yaml)
        );
    }

    private static Location readLocation(YamlConfiguration yaml) {
        String worldName = yaml.getString("location.world");
        if (worldName == null) return null;
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;
        return new Location(world,
                yaml.getDouble("location.x"),
                yaml.getDouble("location.y"),
                yaml.getDouble("location.z"),
                (float) yaml.getDouble("location.yaw"),
                (float) yaml.getDouble("location.pitch"));
    }
}
