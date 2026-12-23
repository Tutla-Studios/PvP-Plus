package net.tutla.pvpPlus.kit;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class Kit {
    private String name;private ItemStack icon;
    private final boolean playerMade;
    private ItemStack[] contents;    // 36 slots
    private ItemStack[] armor;       // 4 slots [boots, legs, chest, helmet]
    private ItemStack offhand;
    private int defaultRounds = 3;
    private UUID owner; // null for server kits

    public Kit(String name, boolean playerMade) {
        this.name = name;
        this.playerMade = playerMade;
    }

    /** A copy that later changes to this kit don't affect. */
    public Kit copy() {
        return copy(name, playerMade);
    }

    public Kit copy(String newName, boolean playerMade) {
        Kit copy = new Kit(newName, playerMade);
        KitLayout.write(copy, KitLayout.read(this));
        if (icon != null) copy.setIcon(icon);
        copy.defaultRounds = defaultRounds;
        copy.owner = owner;
        return copy;
    }

    public UUID getOwner() { return owner; }
    public void setOwner(UUID owner) { this.owner = owner; }
    public void setName(String name) { this.name = name; }

    public boolean hasItems() {
        for (ItemStack item : KitLayout.read(this)) if (item != null) return true;
        return false;
    }

    public String getName() { return name; }
    public ItemStack getIcon() { return icon; }
    public boolean isPlayerMade() { return playerMade; }

    public ItemStack[] getContents() { return contents; }
    public ItemStack[] getArmor() { return armor; }
    public ItemStack getOffhand() { return offhand; }
    public int getDefaultRounds() { return defaultRounds; }


    public void setContents(ItemStack[] contents) { this.contents = contents; }
    public void setIcon(ItemStack icon) { this.icon = icon.clone(); }
    public void setArmor(ItemStack[] armor) { this.armor = armor; }
    public void setOffhand(ItemStack offhand) { this.offhand = offhand; }
    public void setDefaultRounds(int rounds) { this.defaultRounds = rounds; }


    public boolean hasIcon() {
        return icon != null;
    }
    public boolean isEmpty() {
        return contents != null;
    }
}