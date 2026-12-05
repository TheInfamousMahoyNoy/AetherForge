package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class GlizziesPlugin extends JavaPlugin {
    private NamespacedKey glizzyKey;
    private NamespacedKey recipeKey;

    @Override
    public void onEnable() {
        glizzyKey = new NamespacedKey(this, "glizzy");
        recipeKey = new NamespacedKey(this, "glizzy_recipe");
        registerRecipe();
        getLogger().info("Glizzies are on the menu!");
    }

    private ItemStack createGlizzy(int amount) {
        ItemStack item = new ItemStack(Material.COOKED_PORKCHOP, amount);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(ChatColor.GOLD.toString() + ChatColor.BOLD + "Glizzy");
        meta.setLore(List.of(
                ChatColor.GRAY + "A legendary grilled hotdog.",
                ChatColor.YELLOW + "The snack of champions."
        ));
        meta.getPersistentDataContainer().set(glizzyKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private void registerRecipe() {
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, createGlizzy(1));
        recipe.shape(" B ", " P ", " H ");
        recipe.setIngredient('B', Material.BREAD);
        recipe.setIngredient('P', Material.COOKED_PORKCHOP);
        recipe.setIngredient('H', Material.HONEY_BOTTLE);
        Bukkit.addRecipe(recipe);
    }

    private boolean isGlizzy(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        Byte marker = item.getItemMeta().getPersistentDataContainer()
                .get(glizzyKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("glizzy")) return false;

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Only players can use /glizzy.");
                return true;
            }
            if (!player.hasPermission("glizzies.get")) {
                player.sendMessage(ChatColor.RED + "You don't have permission.");
                return true;
            }
            giveItems(player, 1);
            return true;
        }

        if (args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("glizzies.give")) {
                sender.sendMessage(ChatColor.RED + "You don't have permission.");
                return true;
            }
            if (args.length < 2 || args.length > 3) {
                sender.sendMessage(ChatColor.RED + "Usage: /glizzy give <player> [amount]");
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }

            int amount = 1;
            if (args.length == 3) {
                try {
                    amount = Integer.parseInt(args[2]);
                } catch (NumberFormatException exception) {
                    sender.sendMessage(ChatColor.RED + "Amount must be a number.");
                    return true;
                }
            }
            if (amount < 1 || amount > 576) {
                sender.sendMessage(ChatColor.RED + "Amount must be between 1 and 576.");
                return true;
            }

            giveItems(target, amount);
            sender.sendMessage(ChatColor.GREEN + "Gave " + amount + " glizzy(s) to " + target.getName() + ".");
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "Usage: /glizzy [give <player> [amount]]");
        return true;
    }

    private void giveItems(Player player, int amount) {
        int remaining = amount;
        while (remaining > 0) {
            int stack = Math.min(remaining, 64);
            for (ItemStack leftover : player.getInventory().addItem(createGlizzy(stack)).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            remaining -= stack;
        }
        player.sendMessage(ChatColor.GOLD + "🌭 You got a Glizzy!");
    }
}
