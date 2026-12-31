package com.ayodhya.chakra;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Set;

public class ChakraAddonPlugin extends JavaPlugin implements Listener {

    private NamespacedKey tierKey;
    private NamespacedKey killsKey;

    private static final Set<Material> DISCS = Set.of(
            Material.MUSIC_DISC_RELIC,
            Material.MUSIC_DISC_WAIT,
            Material.MUSIC_DISC_PIGSTEP,
            Material.MUSIC_DISC_CAT,
            Material.MUSIC_DISC_5
    );

    private static final String[] NAMES = {
            "SUDARSHAN CHAKRA",
            "SUDARSHAN CHAKRA I",
            "SUDARSHAN CHAKRA II",
            "SUDARSHAN CHAKRA III",
            "SUDARSHAN CHAKRA IV"
    };

    private static final int[] KILLS_NEEDED = {3, 6, 10, 15, 999999};

    @Override
    public void onEnable() {
        tierKey = new NamespacedKey(this, "chakra_tier");
        killsKey = new NamespacedKey(this, "chakra_kills");
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    public void applyVisuals(ItemStack item, int tier, int kills) {
        if (item == null || !DISCS.contains(item.getType())) return;
        tier = Math.max(0, Math.min(4, tier));

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        meta.getPersistentDataContainer().set(tierKey, PersistentDataType.INTEGER, tier);
        meta.getPersistentDataContainer().set(killsKey, PersistentDataType.INTEGER, kills);

        meta.displayName(Component.text(NAMES[tier]));
        meta.lore(List.of(
                Component.text("Tier: " + tier + " / 4"),
                Component.text("Kills: " + kills)
        ));

        CustomModelDataComponent cmd = meta.getCustomModelDataComponent();
        cmd.setFloats(List.of(100.0f + tier));
        meta.setCustomModelDataComponent(cmd);

        item.setItemMeta(meta);
    }

    @EventHandler
    public void onCraftPrepare(PrepareItemCraftEvent e) {
        CraftingInventory inv = e.getInventory();
        ItemStack result = inv.getResult();
        if (result != null && DISCS.contains(result.getType())) {
            ItemStack clone = result.clone();
            applyVisuals(clone, 0, 0);
            inv.setResult(clone);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        ItemStack item = e.getItem();
        if (item == null || !DISCS.contains(item.getType())) return;
        var pdc = item.getItemMeta().getPersistentDataContainer();
        if (!pdc.has(tierKey, PersistentDataType.INTEGER)) {
            applyVisuals(item, 0, 0);
        }
    }

    @EventHandler
    public void onKill(EntityDeathEvent e) {
    if (!(e.getEntity() instanceof Player victim)) {
        return;
    }
    Player killer = victim.getKiller();
    if (killer == null || killer.equals(victim)) {
        return;
    }

        ItemStack hand = killer.getInventory().getItemInMainHand();
        if (!DISCS.contains(hand.getType())) return;

        ItemMeta meta = hand.getItemMeta();
        if (meta == null) return;
        var pdc = meta.getPersistentDataContainer();

        int tier = pdc.getOrDefault(tierKey, PersistentDataType.INTEGER, 0);
        int kills = pdc.getOrDefault(killsKey, PersistentDataType.INTEGER, 0) + 1;

        while (tier < 4 && kills >= KILLS_NEEDED[tier]) {
            tier++;
        }

        applyVisuals(hand, tier, kills);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        if (args.length >= 2 && args[0].equalsIgnoreCase("give")) {
            int tier = Math.max(0, Math.min(4, Integer.parseInt(args[1])));
            Material mat = switch (tier) {
                case 0 -> Material.MUSIC_DISC_RELIC;
                case 1 -> Material.MUSIC_DISC_WAIT;
                case 2 -> Material.MUSIC_DISC_PIGSTEP;
                case 3 -> Material.MUSIC_DISC_CAT;
                default -> Material.MUSIC_DISC_5;
            };
            ItemStack item = new ItemStack(mat);
            applyVisuals(item, tier, 0);
            p.getInventory().addItem(item);
        }
        return true;
    }
}
