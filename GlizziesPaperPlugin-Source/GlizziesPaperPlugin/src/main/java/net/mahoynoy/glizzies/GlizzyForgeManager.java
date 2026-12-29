package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class GlizzyForgeManager implements Listener {
    private static final String TITLE = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "The Grillmaster's Forge";
    private final GlizziesPlugin plugin;
    private final GlizzyRpgExpansion rpg;
    private final NamespacedKey variantKey;

    public GlizzyForgeManager(GlizziesPlugin plugin, GlizzyRpgExpansion rpg) {
        this.plugin = plugin;
        this.rpg = rpg;
        this.variantKey = new NamespacedKey(plugin, "variant");
    }

    @EventHandler
    public void onForgeUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        if (event.getClickedBlock().getType() != Material.SMITHING_TABLE) return;
        event.setCancelled(true);
        open(event.getPlayer());
    }

    private void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        ItemStack filler = named(Material.PURPLE_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 27; i++) inv.setItem(i, filler);
        inv.setItem(13, named(Material.NETHER_STAR, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Forge the SUPER BRATWURST",
                List.of(ChatColor.GRAY + "Consumes one each of:", ChatColor.DARK_PURPLE + "Shadow Glizzy",
                        ChatColor.GREEN + "Toxic Glizzy", ChatColor.GOLD + "Holy Glizzy",
                        ChatColor.DARK_AQUA + "Ancient Glizzy", ChatColor.WHITE + "1 Nether Star",
                        ChatColor.YELLOW + "Click to forge the Rank 10 Glizzy.",
                        ChatColor.DARK_GRAY + "Its armor counterparts are crafted with four Super Bratwursts each.")));
        inv.setItem(22, named(Material.BOOK, ChatColor.GOLD + "How ranks work",
                List.of(ChatColor.GRAY + "Higher ranks mean stronger effects and armor.",
                        ChatColor.GRAY + "The hardest recipes and boss hunts lead to the highest ranks.",
                        ChatColor.YELLOW + "This forge is where the four boss relics become one.")));
        player.openInventory(inv);
    }

    private ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onForgeClick(InventoryClickEvent event) {
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || event.getRawSlot() != 13) return;
        String[] required = {"shadow", "toxic", "holy", "ancient"};
        for (String variant : required) {
            if (countVariant(player, variant) < 1) {
                player.sendMessage(ChatColor.RED + "The forge is missing a " + variant.toUpperCase() + " Glizzy.");
                return;
            }
        }
        if (!player.getInventory().containsAtLeast(new ItemStack(Material.NETHER_STAR), 1)) {
            player.sendMessage(ChatColor.RED + "The forge needs one Nether Star.");
            return;
        }
        for (String variant : required) removeVariant(player, variant);
        player.getInventory().removeItem(new ItemStack(Material.NETHER_STAR, 1));
        ItemStack result = rpg.createGlizzy("super_bratwurst", 1);
        if (player.getInventory().addItem(result).isEmpty()) {
            player.sendTitle(ChatColor.LIGHT_PURPLE + "RANK 10 FORGED!", ChatColor.YELLOW + "SUPER BRATWURST GLIZZY", 10, 70, 20);
            player.sendMessage(ChatColor.GOLD + "The four relics have become one. Please do not eat the receipt.");
        } else {
            player.getWorld().dropItemNaturally(player.getLocation(), result);
            player.sendMessage(ChatColor.LIGHT_PURPLE + "Your inventory was full. The Super Bratwurst was dropped at your feet.");
        }
        player.closeInventory();
    }

    private int countVariant(Player player, String variant) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String found = item.getItemMeta().getPersistentDataContainer().get(variantKey, PersistentDataType.STRING);
            String kind = item.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "item_kind"), PersistentDataType.STRING);
            if (variant.equals(found) && "glizzy".equals(kind)) count += item.getAmount();
        }
        return count;
    }

    private void removeVariant(Player player, String variant) {
        int remaining = 1;
        for (int slot = 0; slot < player.getInventory().getSize() && remaining > 0; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item == null || !item.hasItemMeta()) continue;
            String found = item.getItemMeta().getPersistentDataContainer().get(variantKey, PersistentDataType.STRING);
            String kind = item.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "item_kind"), PersistentDataType.STRING);
            if (!variant.equals(found) || !"glizzy".equals(kind)) continue;
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
            if (item.getAmount() <= 0) player.getInventory().setItem(slot, null);
        }
    }
}
