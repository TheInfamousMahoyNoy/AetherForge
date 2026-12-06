package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Locale;

public final class GlizziesPlugin extends JavaPlugin implements Listener {
    private NamespacedKey variantKey;

    private enum Variant {
        CLASSIC("classic", "Classic Glizzy", ChatColor.GOLD, Material.HONEY_BOTTLE,
                "The original. The absolute unit.",
                new PotionEffectType[]{PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE,
                        PotionEffectType.REGENERATION, PotionEffectType.SPEED, PotionEffectType.HASTE},
                new int[]{4, 3, 4, 2, 2}),
        SPICY("spicy", "Spicy Glizzy", ChatColor.RED, Material.BLAZE_POWDER,
                "Hotter than the Nether. Literally.",
                new PotionEffectType[]{PotionEffectType.STRENGTH, PotionEffectType.FIRE_RESISTANCE,
                        PotionEffectType.SPEED, PotionEffectType.REGENERATION, PotionEffectType.INSTANT_HEALTH},
                new int[]{5, 0, 3, 3, 1}),
        FROST("frost", "Frostbite Glizzy", ChatColor.AQUA, Material.PACKED_ICE,
                "Chilled to perfection. You are the glacier now.",
                new PotionEffectType[]{PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION,
                        PotionEffectType.SLOW_FALLING, PotionEffectType.WATER_BREATHING,
                        PotionEffectType.DOLPHINS_GRACE},
                new int[]{4, 4, 0, 0, 2}),
        ELECTRIC("electric", "Electric Glizzy", ChatColor.YELLOW, Material.REDSTONE_BLOCK,
                "One bite. Unlimited voltage.",
                new PotionEffectType[]{PotionEffectType.SPEED, PotionEffectType.HASTE,
                        PotionEffectType.JUMP_BOOST, PotionEffectType.STRENGTH,
                        PotionEffectType.DOLPHINS_GRACE},
                new int[]{5, 4, 3, 3, 2}),
        INFERNO("inferno", "Inferno Glizzy", ChatColor.DARK_RED, Material.MAGMA_CREAM,
                "Forged in fire. Served in a bun.",
                new PotionEffectType[]{PotionEffectType.FIRE_RESISTANCE, PotionEffectType.STRENGTH,
                        PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION,
                        PotionEffectType.HASTE},
                new int[]{0, 6, 4, 4, 3}),
        COSMIC("cosmic", "Cosmic Glizzy", ChatColor.LIGHT_PURPLE, Material.AMETHYST_SHARD,
                "A snack from beyond the known universe.",
                new PotionEffectType[]{PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE,
                        PotionEffectType.REGENERATION, PotionEffectType.SPEED,
                        PotionEffectType.NIGHT_VISION, PotionEffectType.WATER_BREATHING,
                        PotionEffectType.SLOW_FALLING, PotionEffectType.LUCK,
                        PotionEffectType.CONDUIT_POWER},
                new int[]{5, 4, 5, 3, 0, 0, 0, 4, 0});

        private final String key;
        private final String displayName;
        private final ChatColor color;
        private final Material ingredient;
        private final String lore;
        private final PotionEffectType[] effects;
        private final int[] amplifiers;

        Variant(String key, String displayName, ChatColor color, Material ingredient, String lore,
                PotionEffectType[] effects, int[] amplifiers) {
            this.key = key;
            this.displayName = displayName;
            this.color = color;
            this.ingredient = ingredient;
            this.lore = lore;
            this.effects = effects;
            this.amplifiers = amplifiers;
        }

        private static Variant fromKey(String key) {
            for (Variant variant : values()) {
                if (variant.key.equalsIgnoreCase(key)) return variant;
            }
            return null;
        }

        private static String choices() {
            return "classic, spicy, frost, electric, inferno, cosmic";
        }
    }

    @Override
    public void onEnable() {
        variantKey = new NamespacedKey(this, "glizzy_variant");
        Bukkit.getPluginManager().registerEvents(this, this);
        registerRecipes();
        getLogger().info("Six dangerously powerful glizzies are on the menu!");
    }

    private ItemStack createGlizzy(Variant variant, int amount) {
        ItemStack item = new ItemStack(Material.COOKED_PORKCHOP, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(variant.color + "§l" + variant.displayName);
        meta.setLore(List.of(
                ChatColor.GRAY + variant.lore,
                ChatColor.DARK_GRAY + "A ridiculously overpowered hot dog.",
                ChatColor.YELLOW + "Eat it. Become a legend."
        ));
        meta.setItemModel(new NamespacedKey("glizzies", variant.key));
        meta.getPersistentDataContainer().set(variantKey, PersistentDataType.STRING, variant.key);
        item.setItemMeta(meta);
        return item;
    }

    private void registerRecipes() {
        for (Variant variant : Variant.values()) {
            NamespacedKey key = new NamespacedKey(this, "recipe_" + variant.key);
            ShapedRecipe recipe = new ShapedRecipe(key, createGlizzy(variant, 1));
            recipe.shape(" B ", " P ", " T ");
            recipe.setIngredient('B', Material.BREAD);
            recipe.setIngredient('P', Material.COOKED_PORKCHOP);
            recipe.setIngredient('T', variant.ingredient);
            Bukkit.addRecipe(recipe);
        }
    }

    @EventHandler
    public void onGlizzyEat(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String key = item.getItemMeta().getPersistentDataContainer()
                .get(variantKey, PersistentDataType.STRING);
        if (key == null) return;
        Variant variant = Variant.fromKey(key);
        if (variant == null) return;

        Player player = event.getPlayer();
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        player.setExhaustion(0.0f);
        player.setHealth(player.getMaxHealth());
        player.setAbsorptionAmount(40.0);
        player.setFireTicks(0);
        player.setFreezeTicks(0);
        player.setRemainingAir(player.getMaximumAir());
        player.clearActivePotionEffects();

        int duration = 20 * 60 * 10;
        for (int i = 0; i < variant.effects.length; i++) {
            PotionEffectType type = variant.effects[i];
            int amplifier = variant.amplifiers[i];
            if (type == PotionEffectType.INSTANT_HEALTH) {
                player.addPotionEffect(new PotionEffect(type, 1, amplifier, true, true, true));
            } else {
                player.addPotionEffect(new PotionEffect(type, duration, amplifier, true, true, true));
            }
        }
        player.sendMessage(variant.color + "§lGLIZZY POWER! " + ChatColor.GOLD
                + "You have been powered up for 10 minutes.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("glizzy")) return false;

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Use /glizzy give <player> <variant> [amount] from console.");
                return true;
            }
            if (!player.hasPermission("glizzies.get")) {
                player.sendMessage(ChatColor.RED + "You don't have permission.");
                return true;
            }
            giveItems(player, Variant.CLASSIC, 1);
            return true;
        }

        if (args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("glizzies.give")) {
                sender.sendMessage(ChatColor.RED + "You don't have permission.");
                return true;
            }
            if (args.length < 3 || args.length > 4) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /glizzy give <player> <variant> [amount]");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "That player is not online.");
                return true;
            }
            Variant variant = Variant.fromKey(args[2].toLowerCase(Locale.ROOT));
            if (variant == null) {
                sender.sendMessage(ChatColor.RED + "Unknown variant. Choose: " + Variant.choices());
                return true;
            }
            int amount = parseAmount(sender, args, 3);
            if (amount < 1) return true;
            giveItems(target, variant, amount);
            sender.sendMessage(ChatColor.GREEN + "Gave " + amount + " " + variant.displayName + " to " + target.getName() + ".");
            return true;
        }

        if (sender instanceof Player player && player.hasPermission("glizzies.get")) {
            Variant variant = Variant.fromKey(args[0].toLowerCase(Locale.ROOT));
            if (variant == null) {
                sender.sendMessage(ChatColor.YELLOW + "Variants: " + Variant.choices());
                sender.sendMessage(ChatColor.GRAY + "Usage: /glizzy <variant> [amount]");
                return true;
            }
            int amount = parseAmount(sender, args, 1);
            if (amount < 1) return true;
            giveItems(player, variant, amount);
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "Usage: /glizzy [variant] [amount] or /glizzy give <player> <variant> [amount]");
        return true;
    }

    private int parseAmount(CommandSender sender, String[] args, int index) {
        if (args.length <= index) return 1;
        try {
            int amount = Integer.parseInt(args[index]);
            if (amount < 1 || amount > 576) throw new NumberFormatException();
            return amount;
        } catch (NumberFormatException exception) {
            sender.sendMessage(ChatColor.RED + "Amount must be between 1 and 576.");
            return -1;
        }
    }

    private void giveItems(Player player, Variant variant, int amount) {
        int remaining = amount;
        while (remaining > 0) {
            int stack = Math.min(remaining, 64);
            for (ItemStack leftover : player.getInventory().addItem(createGlizzy(variant, stack)).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            remaining -= stack;
        }
        player.sendMessage(variant.color + "§l🌭 " + variant.displayName + " acquired!");
    }
}