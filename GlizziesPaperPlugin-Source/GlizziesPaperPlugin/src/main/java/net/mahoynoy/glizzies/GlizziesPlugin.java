package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.weather.LightningStrikeEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import net.kyori.adventure.key.Key;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;

public final class GlizziesPlugin extends JavaPlugin implements Listener {
    private NamespacedKey variantKey;
    private NamespacedKey kindKey;
    private NamespacedKey armorPieceKey;
    private GlizzyAbilityManager abilityManager;
    private GlizzyRpgExpansion rpgExpansion;
    private GlizzyGunManager gunManager;
    private GlizzyForgeManager forgeManager;
    private GlizzySystemsManager systemsManager;
    private Economy shopEconomy;
    private final Map<UUID, Long> shopInteractionTimestamps = new HashMap<>();
    private static final String MENU_TITLE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Glizzies 2.0";
    private static final String COLLECTION_TITLE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Glizzy Compendium";
    private static final String RPG_TITLE = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Grillmaster's Path";
    private static final String BOSSES_TITLE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "The Grillmaster's Bounty";
    private static final String ABILITIES_TITLE = ChatColor.GOLD + "" + ChatColor.BOLD + "Glizzy Powers";

    private enum Variant {
        CLASSIC("classic", "Classic Glizzy", ChatColor.GOLD, Material.HONEY_BOTTLE,
                "The Original", "The first recipe. Simple, humble, legendary.",
                new PotionEffectType[]{PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION, PotionEffectType.SPEED},
                new int[]{2, 1, 1, 1}, "Always available"),
        SPICY("spicy", "Spicy Glizzy", ChatColor.RED, Material.BLAZE_POWDER,
                "The Infernal Bite", "A bite hot enough to make the Nether sweat.",
                new PotionEffectType[]{PotionEffectType.STRENGTH, PotionEffectType.FIRE_RESISTANCE, PotionEffectType.SPEED, PotionEffectType.REGENERATION},
                new int[]{4, 0, 2, 2}, "Slay 5 Blazes"),
        FROST("frost", "Frostbite Glizzy", ChatColor.AQUA, Material.PACKED_ICE,
                "The Frozen Frank", "A forgotten delicacy from the frozen kitchens.",
                new PotionEffectType[]{PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION, PotionEffectType.WATER_BREATHING, PotionEffectType.SLOW_FALLING},
                new int[]{3, 2, 0, 0}, "Discover a snowy biome"),
        ELECTRIC("electric", "Electric Glizzy", ChatColor.YELLOW, Material.REDSTONE_BLOCK,
                "The Thunder Dog", "One bite. Unlimited voltage.",
                new PotionEffectType[]{PotionEffectType.SPEED, PotionEffectType.HASTE, PotionEffectType.JUMP_BOOST, PotionEffectType.STRENGTH},
                new int[]{4, 3, 3, 2}, "Be near a lightning strike"),
        INFERNO("inferno", "Inferno Glizzy", ChatColor.DARK_RED, Material.MAGMA_CREAM,
                "The Magma Master", "Forged in fire. Served in a bun.",
                new PotionEffectType[]{PotionEffectType.FIRE_RESISTANCE, PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION},
                new int[]{0, 5, 3, 3}, "Slay 10 Magma Cubes"),
        COSMIC("cosmic", "Cosmic Glizzy", ChatColor.LIGHT_PURPLE, Material.AMETHYST_SHARD,
                "The Cosmic Frank", "A taste of the universe. The final forbidden recipe.",
                new PotionEffectType[]{PotionEffectType.STRENGTH, PotionEffectType.RESISTANCE, PotionEffectType.REGENERATION, PotionEffectType.SPEED, PotionEffectType.NIGHT_VISION, PotionEffectType.SLOW_FALLING},
                new int[]{4, 4, 4, 2, 0, 0}, "Defeat the Ender Dragon and craft the other five");

        final String key, name, title, description, objective;
        final ChatColor color;
        final Material ingredient;
        final PotionEffectType[] effects;
        final int[] levels;
        Variant(String key, String name, ChatColor color, Material ingredient, String title, String description,
                PotionEffectType[] effects, int[] levels, String objective) {
            this.key=key; this.name=name; this.color=color; this.ingredient=ingredient;
            this.title=title; this.description=description; this.effects=effects; this.levels=levels; this.objective=objective;
        }
        static Variant byKey(String key) {
            for (Variant v : values()) if (v.key.equalsIgnoreCase(key)) return v;
            return null;
        }
    }

    @Override public void onEnable() {
        variantKey = new NamespacedKey(this, "variant");
        kindKey = new NamespacedKey(this, "item_kind");
        armorPieceKey = new NamespacedKey(this, "armor_piece");
        saveDefaultConfig();
        var economyRegistration = Bukkit.getServicesManager().getRegistration(Economy.class);
        shopEconomy = economyRegistration == null ? null : economyRegistration.getProvider();
        if (shopEconomy == null) getLogger().warning("Vault economy not found. Glizzies shop purchases will be disabled until Vault and PhysicalCurrency are available.");
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::pollGlizzyShopInteractions, 1L, 1L);
        rpgExpansion = new GlizzyRpgExpansion(this);
        Bukkit.getPluginManager().registerEvents(rpgExpansion, this);
        abilityManager = new GlizzyAbilityManager(this, rpgExpansion);
        Bukkit.getPluginManager().registerEvents(abilityManager, this);
        gunManager = new GlizzyGunManager(this);
        Bukkit.getPluginManager().registerEvents(gunManager, this);
        forgeManager = new GlizzyForgeManager(this, rpgExpansion);
        Bukkit.getPluginManager().registerEvents(forgeManager, this);
        systemsManager = new GlizzySystemsManager(this);
        Bukkit.getPluginManager().registerEvents(systemsManager, this);
        registerRecipes();
        registerAdvancements();
        getLogger().info("The Lost Grillmaster's recipes are ready.");
    }


    /**
     * Handles the six Glizzies shop hitboxes. Each hitbox has a unique tag:
     * glizzy_click_<variant> (legacy/current datapack) or glizzy_shop_<variant>.
     * Purchases are charged through Vault so PhysicalCurrency remains the economy provider.
     */
    private void pollGlizzyShopInteractions() {
        // Vault providers can register after this plugin enables; retry until one is available.
        if (shopEconomy == null) {
            var registration = Bukkit.getServicesManager().getRegistration(Economy.class);
            if (registration != null) shopEconomy = registration.getProvider();
        }

        long now = System.currentTimeMillis();
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (!(entity instanceof Interaction interaction)) continue;

                String variantKeyName = null;
                for (String tag : interaction.getScoreboardTags()) {
                    if (tag.startsWith("glizzy_click_")) {
                        variantKeyName = tag.substring("glizzy_click_".length());
                        break;
                    }
                    if (tag.startsWith("glizzy_shop_")) {
                        variantKeyName = tag.substring("glizzy_shop_".length());
                        break;
                    }
                }
                if (variantKeyName == null) continue;

                Variant variant = Variant.byKey(variantKeyName);
                if (variant == null) continue;

                Interaction.PreviousInteraction attack = interaction.getLastAttack();
                Interaction.PreviousInteraction use = interaction.getLastInteraction();
                Interaction.PreviousInteraction latest = attack;
                if (use != null && (latest == null || use.getTimestamp() >= latest.getTimestamp())) {
                    latest = use;
                }
                if (latest == null || latest.getPlayer() == null) continue;

                long timestamp = latest.getTimestamp();
                Long previous = shopInteractionTimestamps.get(interaction.getUniqueId());
                if (previous != null && timestamp <= previous) continue;
                shopInteractionTimestamps.put(interaction.getUniqueId(), timestamp);

                long timestampMillis = timestamp < 1_000_000_000_000L
                        ? timestamp * 1000L : timestamp;
                // Ignore interactions that were already present before this poller observed them.
                if (now - timestampMillis > 2500L || timestampMillis - now > 2500L) continue;

                Player buyer = Bukkit.getPlayer(latest.getPlayer().getUniqueId());
                if (buyer == null || !buyer.isOnline()) continue;

                if (shopEconomy == null) {
                    buyer.sendMessage(ChatColor.RED + "The Glizzies shop is temporarily unavailable. Please contact staff.");
                    continue;
                }

                // Require a balance strictly greater than 100 before charging.
                // The withdrawal response is still checked in case the balance changes
                // between the check and the transaction.
                if (shopEconomy.getBalance(buyer) <= 100.0) {
                    buyer.sendMessage(ChatColor.RED + "Insufficient funds! You need more than 100 to purchase a Glizzy.");
                    continue;
                }

                EconomyResponse payment = shopEconomy.withdrawPlayer(buyer, 100.0);
                if (!payment.transactionSuccess()) {
                    buyer.sendMessage(ChatColor.RED + "Insufficient funds! The 100 payment could not be completed.");
                    continue;
                }

                ItemStack purchase = createGlizzy(variant, 1);
                Map<Integer, ItemStack> leftovers = buyer.getInventory().addItem(purchase);
                leftovers.values().forEach(item ->
                        buyer.getWorld().dropItemNaturally(buyer.getLocation(), item));
                buyer.sendMessage(ChatColor.GREEN + "Purchased " + variant.name
                        + ChatColor.GREEN + " for 1 Gold Coin!");
            }
        }

        // Prevent the interaction timestamp cache from growing forever when shop entities are replaced.
        if (shopInteractionTimestamps.size() > 256) {
            shopInteractionTimestamps.keySet().removeIf(id -> Bukkit.getEntity(id) == null);
        }
    }

    @Override public void onDisable() { if (systemsManager != null) systemsManager.shutdown(); saveConfig(); }

    private String path(Player p, String key) { return "players." + p.getUniqueId() + "." + key; }
    private boolean unlocked(Player p, Variant v) { return v == Variant.CLASSIC || getConfig().getBoolean(path(p, "unlocked." + v.key), false); }
    private void unlock(Player p, Variant v) {
        if (unlocked(p, v)) return;
        getConfig().set(path(p, "unlocked." + v.key), true);
        saveConfig();
        p.sendTitle(v.color + "RECIPE DISCOVERED", ChatColor.YELLOW + v.name, 10, 60, 15);
        p.sendMessage(ChatColor.GOLD + "The Grillmaster's journal reveals a new recipe: " + v.color + v.name);
        discoverRecipes(p, v);
        awardAdvancement(p, "recipes/" + v.key);
    }
    private int count(Player p, String key) { return getConfig().getInt(path(p, "progress." + key), 0); }
    private void increment(Player p, String key, int amount) { getConfig().set(path(p, "progress." + key), count(p,key)+amount); saveConfig(); }

    private ItemStack createGlizzy(Variant v, int amount) {
        ItemStack item = new ItemStack(Material.COOKED_PORKCHOP, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(v.color + "" + ChatColor.BOLD + v.name);
        meta.setLore(List.of(ChatColor.GRAY + v.title, ChatColor.DARK_GRAY + v.description,
                ChatColor.GOLD + "POWER RANK " + (v.ordinal() + 1) + " / 11",
                ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "A legendary meal",
                ChatColor.GRAY + "Eat to unleash its power."));
        meta.setItemModel(new NamespacedKey("glizzies", v.key));
        meta.getPersistentDataContainer().set(variantKey, PersistentDataType.STRING, v.key);
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "glizzy");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createArmor(Variant v, String piece, int amount) {
        Material material = switch (piece) {
            case "helmet" -> Material.NETHERITE_HELMET;
            case "chestplate" -> Material.NETHERITE_CHESTPLATE;
            case "leggings" -> Material.NETHERITE_LEGGINGS;
            default -> Material.NETHERITE_BOOTS;
        };
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(v.color + "" + ChatColor.BOLD + v.name + " " + piece);
        int protection = 2 + v.ordinal();
        meta.setLore(List.of(ChatColor.GRAY + "Armor forged from a legendary " + v.name + ".",
                ChatColor.GOLD + "POWER RANK " + (v.ordinal() + 1) + " / 11",
                ChatColor.GOLD + "Grillmaster's armor", ChatColor.YELLOW + "Variant: " + v.name,
                ChatColor.GRAY + "Protection " + protection + " • Unbreaking V • Mending"));
        meta.setItemModel(new NamespacedKey("glizzies", v.key + "_" + piece));
        EquipmentSlot armorSlot = switch (piece) {
            case "helmet" -> EquipmentSlot.HEAD;
            case "chestplate" -> EquipmentSlot.CHEST;
            case "leggings" -> EquipmentSlot.LEGS;
            default -> EquipmentSlot.FEET;
        };
        meta.getPersistentDataContainer().set(variantKey, PersistentDataType.STRING, v.key);
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "armor");
        meta.getPersistentDataContainer().set(armorPieceKey, PersistentDataType.STRING, piece);
        meta.addEnchant(Enchantment.PROTECTION, protection, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        item.setItemMeta(meta);

        // Set the actual minecraft:equippable component explicitly.
        // This is the same asset_id used by the working /give test:
        // minecraft:equippable={slot:"head",asset_id:"glizzies:classic"}
        item.setData(DataComponentTypes.EQUIPPABLE,
                Equippable.equippable(armorSlot)
                        .assetId(Key.key("glizzies", v.key))
                        .build());
        return item;
    }

    private NamespacedKey foodRecipeKey(Variant v) { return new NamespacedKey(this, "recipe_" + v.key); }
    private NamespacedKey armorRecipeKey(Variant v, String piece) { return new NamespacedKey(this, "armor_" + v.key + "_" + piece); }

    private void registerRecipes() {
        for (Variant v : Variant.values()) {
            ShapedRecipe food = new ShapedRecipe(foodRecipeKey(v), createGlizzy(v, 1));
            food.shape(" B ", " P ", " I ");
            food.setIngredient('B', Material.BREAD);
            food.setIngredient('P', Material.COOKED_PORKCHOP);
            food.setIngredient('I', v.ingredient);
            Bukkit.addRecipe(food);
            RecipeChoice.ExactChoice choice = new RecipeChoice.ExactChoice(createGlizzy(v, 1));
            registerArmorRecipe(v, "helmet", new String[]{"GGG", "G G"}, choice);
            registerArmorRecipe(v, "chestplate", new String[]{"G G", "GGG", "GGG"}, choice);
            registerArmorRecipe(v, "leggings", new String[]{"GGG", "G G", "G G"}, choice);
            registerArmorRecipe(v, "boots", new String[]{"G G", "G G"}, choice);
        }
    }

    private void registerArmorRecipe(Variant v, String piece, String[] shape, RecipeChoice.ExactChoice choice) {
        ShapedRecipe recipe = new ShapedRecipe(armorRecipeKey(v, piece), createArmor(v, piece, 1));
        recipe.shape(shape);
        recipe.setIngredient('G', choice);
        Bukkit.addRecipe(recipe);
    }

    private void discoverRecipes(Player p, Variant v) {
        p.discoverRecipe(foodRecipeKey(v));
        for (String piece : List.of("helmet", "chestplate", "leggings", "boots")) p.discoverRecipe(armorRecipeKey(v, piece));
    }

    private void registerAdvancements() {
        loadAdvancement(new NamespacedKey(this, "grillmaster"), "The Lost Grillmaster", "Begin the hunt for legendary Glizzies.", "minecraft:knowledge_book");
        for (Variant v : Variant.values()) loadAdvancement(new NamespacedKey(this, "recipes/" + v.key),
                "Recipe Recovered: " + v.name, "Unlock the " + v.name + " recipe.", "minecraft:cooked_porkchop");
        loadAdvancement(new NamespacedKey(this, "grand_grillmaster"), "Grand Grillmaster", "Unlock all six Glizzy recipes.", "minecraft:nether_star");
    }

    private void loadAdvancement(NamespacedKey key, String title, String description, String icon) {
        String json = "{\"display\":{\"icon\":{\"id\":\"" + icon + "\"},\"title\":{\"text\":\"" + title + "\"},\"description\":{\"text\":\"" + description + "\"},\"frame\":\"task\",\"show_toast\":true,\"announce_to_chat\":false},\"criteria\":{\"unlocked\":{\"trigger\":\"minecraft:impossible\"}}}";
        try { Bukkit.getUnsafe().loadAdvancement(key, json); }
        catch (IllegalArgumentException ex) { getLogger().warning("Could not load advancement " + key + ": " + ex.getMessage()); }
    }

    private void awardAdvancement(Player p, String key) {
        Advancement advancement = Bukkit.getAdvancement(new NamespacedKey(this, key));
        if (advancement == null) return;
        AdvancementProgress progress = p.getAdvancementProgress(advancement);
        for (String criterion : progress.getRemainingCriteria()) progress.awardCriteria(criterion);
    }

    private Variant variantFromResult(ItemStack result) {
        if (result == null || !result.hasItemMeta()) return null;
        String key = result.getItemMeta().getPersistentDataContainer().get(variantKey, PersistentDataType.STRING);
        return key == null ? null : Variant.byKey(key);
    }

    @EventHandler public void onPrepareCraft(PrepareItemCraftEvent e) {
        if (!(e.getView().getPlayer() instanceof Player p)) return;
        Variant v = variantFromResult(e.getInventory().getResult());
        if (v != null && !unlocked(p, v)) e.getInventory().setResult(null);
    }

    @EventHandler public void onCraft(CraftItemEvent e) {
        Variant v = variantFromResult(e.getRecipe().getResult());
        if (v == null) return;
        if (!(e.getWhoClicked() instanceof Player p) || !unlocked(p, v)) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player p) p.sendMessage(ChatColor.RED + "That recipe is still locked. Check /glizzy journal.");
            return;
        }
        String kind = e.getRecipe().getResult().getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING);
        if ("glizzy".equals(kind)) {
            increment(p, "crafted." + v.key, 1);
            awardAdvancement(p, "recipes/" + v.key);
            checkCosmic(p);
        }
    }


@EventHandler
public void onJoin(PlayerJoinEvent e) {
    Player p = e.getPlayer();

    for (Variant v : Variant.values()) {
        if (unlocked(p, v)) {
            discoverRecipes(p, v);
        }
    }

    // Check whether the player already defeated the Ender Dragon
    Advancement dragonAdvancement = Bukkit.getAdvancement(
            NamespacedKey.minecraft("end/kill_dragon"));

    if (dragonAdvancement != null) {
        AdvancementProgress progress =
                p.getAdvancementProgress(dragonAdvancement);

        if (progress.isDone()) {
            grantCosmicDragonReward(p);
        }
    }

    awardAdvancement(p, "grillmaster");

    // Recheck Cosmic requirements
    checkCosmic(p);

    if (unlocked(p, Variant.COSMIC)) {
        awardAdvancement(p, "grand_grillmaster");
    }
}


        @EventHandler public void onMobKill(EntityDeathEvent e) {
        Player p=e.getEntity().getKiller(); if (p==null) return;
        if (e.getEntityType()==EntityType.BLAZE && !unlocked(p,Variant.SPICY)) {
            int n=count(p,"blazes")+1; getConfig().set(path(p,"progress.blazes"),n);
            if (n>=5) unlock(p,Variant.SPICY); else p.sendMessage(ChatColor.RED+"Blazes defeated: "+n+"/5");
        }
        if (e.getEntityType()==EntityType.MAGMA_CUBE && !unlocked(p,Variant.INFERNO)) {
            int n=count(p,"magma")+1; getConfig().set(path(p,"progress.magma"),n);
            if (n>=10) unlock(p,Variant.INFERNO); else if (n%2==0) p.sendMessage(ChatColor.DARK_RED+"Magma Cubes defeated: "+n+"/10");
        }
        saveConfig();
        checkCosmic(p);
    }

    @EventHandler public void onMove(PlayerMoveEvent e) {
        if (e.getTo()==null || e.getFrom().getBlockX()==e.getTo().getBlockX() && e.getFrom().getBlockZ()==e.getTo().getBlockZ()) return;
        Player p=e.getPlayer();
        String biome=e.getTo().getBlock().getBiome().name();
        if (!unlocked(p,Variant.FROST) && (biome.contains("SNOW") || biome.contains("ICE") || biome.contains("FROZEN") || biome.contains("GROVE"))) unlock(p,Variant.FROST);
    }

    @EventHandler public void onLightning(LightningStrikeEvent e) {
        for (Entity entity : e.getLightning().getNearbyEntities(8,8,8)) {
            if (entity instanceof Player p && !unlocked(p,Variant.ELECTRIC)) unlock(p,Variant.ELECTRIC);
        }
    }


@EventHandler
public void onAdvancement(PlayerAdvancementDoneEvent e) {
    if (e.getAdvancement().getKey().equals(
            NamespacedKey.minecraft("end/kill_dragon"))) {

        Player p = e.getPlayer();

        grantCosmicDragonReward(p);
    }
}


    private void grantCosmicDragonReward(Player p) {
        getConfig().set(path(p, "dragon"), true);
        if (!getConfig().getBoolean(path(p, "cosmic.dragon_rewarded"), false)) {
            unlock(p, Variant.COSMIC);
            ItemStack reward = createGlizzy(Variant.COSMIC, 1);
            if (p.getInventory().addItem(reward).isEmpty()) {
                p.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD
                        + "DRAGON'S LEGACY! " + ChatColor.YELLOW
                        + "The Ender Dragon has yielded a Cosmic Glizzy.");
            } else {
                p.getWorld().dropItemNaturally(p.getLocation(), reward);
                p.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD
                        + "DRAGON'S LEGACY! " + ChatColor.YELLOW
                        + "Your inventory was full, so the Cosmic Glizzy was dropped at your feet.");
            }
            getConfig().set(path(p, "cosmic.dragon_rewarded"), true);
            saveConfig();
        } else {
            saveConfig();
            checkCosmic(p);
        }
    }

    private void checkCosmic(Player p) {
        if (getConfig().getBoolean(path(p,"dragon"),false)
                && unlocked(p,Variant.SPICY) && unlocked(p,Variant.FROST)
                && unlocked(p,Variant.ELECTRIC) && unlocked(p,Variant.INFERNO)
                && count(p,"crafted.classic")>0 && count(p,"crafted.spicy")>0
                && count(p,"crafted.frost")>0 && count(p,"crafted.electric")>0
                && count(p,"crafted.inferno")>0) {
            unlock(p, Variant.COSMIC);
            if (unlocked(p, Variant.COSMIC)) awardAdvancement(p, "grand_grillmaster");
        }
    }

    private ItemStack menuItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    void openMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, MENU_TITLE);
        ItemStack pane = menuItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);
        inv.setItem(4, menuItem(Material.COOKED_PORKCHOP, ChatColor.GOLD + "" + ChatColor.BOLD + "WELCOME, GRILLMASTER",
                List.of(ChatColor.GRAY + "Ten legendary Glizzies. Four bosses. One legacy.",
                        ChatColor.YELLOW + "Choose a page to continue your adventure.")));
        inv.setItem(20, menuItem(Material.CHEST, ChatColor.GOLD + "" + ChatColor.BOLD + "Glizzy Compendium",
                List.of(ChatColor.GRAY + "Browse all ten variants and their discoveries.",
                        ChatColor.YELLOW + "Click to view collection")));
        inv.setItem(22, menuItem(Material.EXPERIENCE_BOTTLE, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Grillmaster's Path",
                List.of(ChatColor.GRAY + "Your RPG level, XP, and progression.",
                        ChatColor.YELLOW + "Click to view your progress")));
        inv.setItem(24, menuItem(Material.NETHER_STAR, ChatColor.RED + "" + ChatColor.BOLD + "Boss Bounty",
                List.of(ChatColor.GRAY + "Four bosses. Four guaranteed rare Glizzies.",
                        ChatColor.YELLOW + "Click to view the hunt")));
        inv.setItem(30, menuItem(Material.ENCHANTED_BOOK, ChatColor.AQUA + "" + ChatColor.BOLD + "Glizzy Powers",
                List.of(ChatColor.GRAY + "Ability controls and mastery commands.",
                        ChatColor.YELLOW + "Click to see ability help")));
        inv.setItem(32, menuItem(Material.WRITTEN_BOOK, ChatColor.GREEN + "" + ChatColor.BOLD + "Quest Journal",
                List.of(ChatColor.GRAY + "Review recipe unlock objectives.",
                        ChatColor.YELLOW + "Click to view your journal")));
        p.openInventory(inv);
    }

    private void openCollection(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, COLLECTION_TITLE);
        ItemStack pane = menuItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);
        inv.setItem(4, menuItem(Material.BOOK, ChatColor.GOLD + "" + ChatColor.BOLD + "THE GLIZZY COMPENDIUM",
                List.of(ChatColor.GRAY + "The six classic recipes and four RPG relics.",
                        ChatColor.YELLOW + "Classic recipes unlock through exploration and quests.",
                        ChatColor.YELLOW + "RPG relics are earned from the boss hunt.")));
        Variant[] variants = Variant.values();
        int[] slots = {10, 11, 12, 14, 15, 16};
        for (int i = 0; i < variants.length; i++) {
            Variant v = variants[i];
            boolean found = unlocked(p, v);
            ItemStack icon = found ? createGlizzy(v, 1) : new ItemStack(Material.GRAY_DYE);
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(found ? v.color + "" + ChatColor.BOLD + v.name : ChatColor.RED + "Undiscovered Recipe");
            meta.setLore(found
                    ? List.of(ChatColor.GREEN + "DISCOVERED", ChatColor.GRAY + v.description,
                            ChatColor.YELLOW + "Recipe ingredient: " + v.ingredient,
                            ChatColor.GREEN + "Armor: Helmet, Chestplate, Leggings, Boots",
                            ChatColor.GRAY + "Craft each piece using this exact Glizzy.")
                    : List.of(ChatColor.RED + "NOT YET DISCOVERED", ChatColor.GRAY + v.description,
                            ChatColor.YELLOW + "Objective: " + v.objective));
            icon.setItemMeta(meta);
            inv.setItem(slots[i], icon);
        }
        inv.setItem(22, menuItem(Material.ANVIL, ChatColor.GOLD + "" + ChatColor.BOLD + "TEN VARIANTS • TEN ARMOR SETS",
                List.of(ChatColor.GRAY + "Every Glizzy can forge its own four-piece netherite set.",
                        ChatColor.YELLOW + "Use the matching Glizzy in the armor crafting pattern.",
                        ChatColor.GREEN + "All ten sets use Protection VI, Unbreaking V, and Mending.")));
        String[] extra = {"shadow", "toxic", "holy", "ancient"};
        String[] extraLore = {"Umbral Drain", "Plague Bloom", "Sanctuary", "Chrono Break"};
        String[] bossRewards = {"The Void Devourer", "The Infernal Chef", "The Frost King", "The Lost Grillmaster"};
        for (int i = 0; i < extra.length; i++) {
            ItemStack icon = rpgExpansion.createGlizzy(extra[i], 1);
            ItemMeta meta = icon.getItemMeta();
            meta.setLore(List.of(ChatColor.LIGHT_PURPLE + "RPG BOSS RELIC",
                    ChatColor.GRAY + "Ability: " + extraLore[i],
                    ChatColor.YELLOW + "Guaranteed reward: " + bossRewards[i],
                    ChatColor.GREEN + "Armor: Helmet, Chestplate, Leggings, Boots",
                    ChatColor.GRAY + "Craft each piece using this exact Glizzy.",
                    ChatColor.DARK_GRAY + "Recipe keys: glizzies:armor_" + extra[i] + "_*"));
            icon.setItemMeta(meta);
            inv.setItem(28 + i, icon);
        }
        addNavigation(inv);
        p.openInventory(inv);
    }

    private void openRpgMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, RPG_TITLE);
        fillMenu(inv);
        int xp = getConfig().getInt(path(p, "rpg.xp"), 0);
        int level = 1;
        while (level < 50 && xp >= 100 * level * (level + 1) / 2) level++;
        int next = level >= 50 ? xp : 100 * level * (level + 1) / 2;
        inv.setItem(11, menuItem(Material.EXPERIENCE_BOTTLE, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Adventurer Level " + level + "/50",
                List.of(ChatColor.GRAY + "Total RPG XP: " + xp,
                        ChatColor.YELLOW + (level >= 50 ? "MAXIMUM LEVEL REACHED" : "Next level at " + next + " XP"),
                        ChatColor.GREEN + "Earn XP from monsters, bosses, and abilities.")));
        inv.setItem(13, menuItem(Material.GOLDEN_CHESTPLATE, ChatColor.GOLD + "" + ChatColor.BOLD + "Grillmaster's Training",
                List.of(ChatColor.GRAY + "Levels increase your maximum health.",
                        ChatColor.GRAY + "Every five levels improve your damage.",
                        ChatColor.YELLOW + "Use Glizzy abilities to gain bonus XP.")));
        inv.setItem(15, menuItem(Material.NETHER_STAR, ChatColor.RED + "" + ChatColor.BOLD + "Boss Hunt",
                List.of(ChatColor.GRAY + "Defeat bosses to earn 250 RPG XP.",
                        ChatColor.YELLOW + "Open the Boss Bounty page for details.")));
        addNavigation(inv);
        p.openInventory(inv);
    }

    private void openBossMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, BOSSES_TITLE);
        fillMenu(inv);
        String[] names = {"The Lost Grillmaster", "The Frost King", "The Infernal Chef", "The Void Devourer"};
        String[] rewards = {"Ancient Glizzy", "Holy Glizzy", "Toxic Glizzy", "Shadow Glizzy"};
        String[] hunts = {
                "Hunt Wither Skeletons in the Nether for a rare sigil.",
                "Hunt Strays in snowy or icy Overworld biomes for a rare sigil.",
                "Hunt Blazes or Piglin Brutes in the Nether for a rare sigil.",
                "Hunt Endermen in the End for a rare sigil."
        };
        String[] activate = {
                "Activate it on an obsidian altar in the Nether.",
                "Activate it on a blue-ice altar in a snowy biome.",
                "Activate it on a magma-block altar in the Nether.",
                "Activate it on an end-stone altar in the End."
        };
        Material[] icons = {Material.WITHER_SKELETON_SKULL, Material.ICE, Material.BLAZE_POWDER, Material.ENDER_EYE};
        for (int i = 0; i < names.length; i++) {
            List<String> lore = new ArrayList<>(List.of(
                    ChatColor.GRAY + "Guaranteed reward: " + rewards[i],
                    ChatColor.YELLOW + hunts[i],
                    ChatColor.AQUA + activate[i]));
            if (p.hasPermission("glizzies.admin")) lore.add(ChatColor.DARK_GRAY + "Admin: /glizzy boss summon " +
                    new String[]{"grillmaster", "frost_king", "infernal_chef", "void_devourer"}[i]);
            inv.setItem(10 + i * 2, menuItem(icons[i], ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + names[i], lore));
        }
        addNavigation(inv);
        p.openInventory(inv);
    }

    private void openAbilitiesMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, ABILITIES_TITLE);
        fillMenu(inv);
        inv.setItem(10, menuItem(Material.BLAZE_POWDER, ChatColor.RED + "Classic Ability Set",
                List.of(ChatColor.GRAY + "Sneak + right-click with a Glizzy to cast.",
                        ChatColor.YELLOW + "Mastery: /glizzy mastery <variant>")));
        inv.setItem(13, menuItem(Material.AMETHYST_SHARD, ChatColor.LIGHT_PURPLE + "RPG Ability Set",
                List.of(ChatColor.GRAY + "Shadow, Toxic, Holy, and Ancient powers.",
                        ChatColor.YELLOW + "Sneak + right-click with the matching Glizzy.")));
        inv.setItem(16, menuItem(Material.EXPERIENCE_BOTTLE, ChatColor.GREEN + "Ability Progression",
                List.of(ChatColor.GRAY + "Ability casts award RPG XP.",
                        ChatColor.YELLOW + "View your RPG stats from the main menu.")));
        addNavigation(inv);
        p.openInventory(inv);
    }



    private void openJournalMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "Grillmaster Quest Journal");
        ItemStack pane = menuItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);
        inv.setItem(4, menuItem(Material.WRITTEN_BOOK, ChatColor.GREEN + "" + ChatColor.BOLD + "RECIPE DISCOVERY",
                List.of(ChatColor.GRAY + "Track the challenges that reveal the six classic recipes.")));
        int[] slots = {20, 22, 24, 29, 31, 33};
        for (int i = 0; i < Variant.values().length; i++) {
            Variant v = Variant.values()[i];
            boolean found = unlocked(p, v);
            inv.setItem(slots[i], menuItem(found ? Material.KNOWLEDGE_BOOK : Material.PAPER,
                    (found ? ChatColor.GREEN + "✓ " : ChatColor.RED + "✗ ") + v.name,
                    List.of(ChatColor.GRAY + (found ? "Recipe discovered" : v.objective))));
        }
        inv.setItem(40, menuItem(Material.BLAZE_POWDER, ChatColor.RED + "Blaze Hunt: " + count(p, "blazes") + "/5", List.of(ChatColor.GRAY + "Defeat Blazes to reveal Spicy.")));
        inv.setItem(42, menuItem(Material.MAGMA_CREAM, ChatColor.DARK_RED + "Magma Hunt: " + count(p, "magma") + "/10", List.of(ChatColor.GRAY + "Defeat Magma Cubes to reveal Inferno.")));
        addNavigation(inv);
        p.openInventory(inv);
    }

    private void fillMenu(Inventory inv) {
        ItemStack pane = menuItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int slot = 0; slot < inv.getSize(); slot++) inv.setItem(slot, pane);
    }

    private void addNavigation(Inventory inv) {
        ItemStack pane = menuItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int slot = 45; slot < 54; slot++) inv.setItem(slot, pane);
        inv.setItem(45, menuItem(Material.CHEST, ChatColor.GOLD + "Compendium", List.of(ChatColor.GRAY + "Browse Glizzy discoveries")));
        inv.setItem(47, menuItem(Material.EXPERIENCE_BOTTLE, ChatColor.LIGHT_PURPLE + "Progress", List.of(ChatColor.GRAY + "Your Grillmaster level")));
        inv.setItem(49, menuItem(Material.BARRIER, ChatColor.YELLOW + "Main Menu", List.of(ChatColor.GRAY + "Return to the hub")));
        inv.setItem(51, menuItem(Material.NETHER_STAR, ChatColor.RED + "Boss Bounty", List.of(ChatColor.GRAY + "The four legendary hunts")));
        inv.setItem(53, menuItem(Material.ENCHANTED_BOOK, ChatColor.AQUA + "Powers", List.of(ChatColor.GRAY + "Abilities and mastery")));
    }

    @EventHandler public void onMenuClick(InventoryClickEvent e) {
        String title = e.getView().getTitle();
        if (!List.of(MENU_TITLE, COLLECTION_TITLE, RPG_TITLE, BOSSES_TITLE, ABILITIES_TITLE, ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "Grillmaster Quest Journal").contains(title)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getRawSlot() < 0 || e.getRawSlot() >= e.getView().getTopInventory().getSize()) return;
        int slot = e.getRawSlot();
        if (slot == 45) openCollection(p);
        else if (slot == 47) openRpgMenu(p);
        else if (slot == 49) openMenu(p);
        else if (slot == 51) openBossMenu(p);
        else if (slot == 53) openAbilitiesMenu(p);
        else if (title.equals(MENU_TITLE)) {
            if (slot == 20) openCollection(p);
            else if (slot == 22) openRpgMenu(p);
            else if (slot == 24) openBossMenu(p);
            else if (slot == 30) openAbilitiesMenu(p);
            else if (slot == 32) openJournalMenu(p);
        } else if (title.equals(ABILITIES_TITLE) && slot == 13) abilityManager.openMenu(p);
        else if (title.equals(RPG_TITLE) && slot == 15) openBossMenu(p);
    }

    @Override public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
        // Admin grants accept a player name or any Bukkit entity selector (@s, @a, @p, @r, @e).
        // Only Player matches receive items; non-player entities are ignored.
        if (args.length > 0 && args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("glizzies.admin")) {
                sender.sendMessage(ChatColor.RED + "You need glizzies.admin.");
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(ChatColor.YELLOW + "Usage: /glizzy give <target> <variant> [amount]");
                return true;
            }
            Variant variant = Variant.byKey(args[2]);
            if (variant == null) {
                sender.sendMessage(ChatColor.RED + "Unknown variant: " + args[2]);
                return true;
            }
            int amount = 1;
            if (args.length > 3) {
                try {
                    amount = Integer.parseInt(args[3]);
                    if (amount < 1 || amount > 64) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    sender.sendMessage(ChatColor.RED + "Amount must be between 1 and 64.");
                    return true;
                }
            }

            List<Player> targets = new ArrayList<>();
            String targetArg = args[1];
            if (targetArg.startsWith("@")) {
                try {
                    for (Entity selected : Bukkit.selectEntities(sender, targetArg)) {
                        if (selected instanceof Player target && !targets.contains(target)) targets.add(target);
                    }
                } catch (IllegalArgumentException ex) {
                    sender.sendMessage(ChatColor.RED + "Invalid selector: " + targetArg);
                    return true;
                }
            } else {
                Player target = Bukkit.getPlayerExact(targetArg);
                if (target != null) targets.add(target);
            }

            if (targets.isEmpty()) {
                sender.sendMessage(ChatColor.RED + "No online players matched " + targetArg + ".");
                return true;
            }
            for (Player target : targets) {
                Map<Integer, ItemStack> leftovers = target.getInventory().addItem(createGlizzy(variant, amount));
                leftovers.values().forEach(item -> target.getWorld().dropItemNaturally(target.getLocation(), item));
                target.sendMessage(ChatColor.GREEN + "You received " + amount + " " + variant.name + ".");
            }
            sender.sendMessage(ChatColor.GREEN + "Gave " + amount + " " + variant.name + " to " + targets.size() + " player(s).");
            return true;
        }

        if (!(sender instanceof Player p)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }
        if (systemsManager.handleCommand(p, args)) return true;
        if (gunManager.handleCommand(p, args)) return true;
        if (rpgExpansion.handleCommand(p, args)) return true;
        if (abilityManager.handleCommand(p, args)) return true;
        if (args.length==0 || args[0].equalsIgnoreCase("menu")) { openMenu(p); return true; }
        if (args[0].equalsIgnoreCase("journal")) {
            p.sendMessage(ChatColor.GOLD+""+ChatColor.BOLD+"THE LOST GRILLMASTER");
            for(Variant v:Variant.values()) p.sendMessage((unlocked(p,v)?ChatColor.GREEN+"✓ ":ChatColor.RED+"✗ ")+v.name+ChatColor.GRAY+" — "+(unlocked(p,v)?"Recipe discovered":v.objective));
            p.sendMessage(ChatColor.YELLOW+"Blazes: "+count(p,"blazes")+"/5 | Magma Cubes: "+count(p,"magma")+"/10");
            return true;
        }
        p.sendMessage(ChatColor.YELLOW+"Usage: /glizzy [menu|journal|abilities|mastery <variant>|give <target> <variant> [amount]]");
        return true;
    }
}
