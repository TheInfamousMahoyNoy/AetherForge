package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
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
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class GlizziesPlugin extends JavaPlugin implements Listener {
    private NamespacedKey variantKey;
    private static final String MENU_TITLE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "The Glizzy Collection";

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
        saveDefaultConfig();
        Bukkit.getPluginManager().registerEvents(this, this);
        registerRecipes();
        getLogger().info("The Lost Grillmaster's recipes are ready.");
    }

    @Override public void onDisable() { saveConfig(); }

    private String path(Player p, String key) { return "players." + p.getUniqueId() + "." + key; }
    private boolean unlocked(Player p, Variant v) { return v == Variant.CLASSIC || getConfig().getBoolean(path(p, "unlocked." + v.key), false); }
    private void unlock(Player p, Variant v) {
        if (unlocked(p, v)) return;
        getConfig().set(path(p, "unlocked." + v.key), true);
        saveConfig();
        p.sendTitle(v.color + "RECIPE DISCOVERED", ChatColor.YELLOW + v.name, 10, 60, 15);
        p.sendMessage(ChatColor.GOLD + "The Grillmaster's journal reveals a new recipe: " + v.color + v.name);
    }
    private int count(Player p, String key) { return getConfig().getInt(path(p, "progress." + key), 0); }
    private void increment(Player p, String key, int amount) { getConfig().set(path(p, "progress." + key), count(p,key)+amount); saveConfig(); }

    private ItemStack createGlizzy(Variant v, int amount) {
        ItemStack item = new ItemStack(Material.COOKED_PORKCHOP, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(v.color + "" + ChatColor.BOLD + v.name);
        meta.setLore(List.of(ChatColor.GRAY + v.title, ChatColor.DARK_GRAY + v.description,
                ChatColor.GOLD + "✦ " + ChatColor.YELLOW + "A legendary meal",
                ChatColor.GRAY + "Eat to unleash its power."));
        meta.setItemModel(new NamespacedKey("glizzies", v.key));
        meta.getPersistentDataContainer().set(variantKey, PersistentDataType.STRING, v.key);
        item.setItemMeta(meta);
        return item;
    }

    private void registerRecipes() {
        for (Variant v : Variant.values()) {
            ShapedRecipe r = new ShapedRecipe(new NamespacedKey(this, "recipe_" + v.key), createGlizzy(v, 1));
            r.shape(" B ", " P ", " I ");
            r.setIngredient('B', Material.BREAD);
            r.setIngredient('P', Material.COOKED_PORKCHOP);
            r.setIngredient('I', v.ingredient);
            Bukkit.addRecipe(r);
        }
    }

    @EventHandler public void onCraft(CraftItemEvent e) {
        ItemStack result = e.getRecipe().getResult();
        if (!result.hasItemMeta()) return;
        String key = result.getItemMeta().getPersistentDataContainer().get(variantKey, PersistentDataType.STRING);
        Variant v = key == null ? null : Variant.byKey(key);
        if (v == null) return;
        if (!(e.getWhoClicked() instanceof Player p) || !unlocked(p, v)) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player p) p.sendMessage(ChatColor.RED + "That recipe is still locked. Check /glizzy journal.");
            return;
        }
        increment((Player)e.getWhoClicked(), "crafted." + v.key, 1);
        checkCosmic((Player)e.getWhoClicked());
    }

    @EventHandler public void onEat(org.bukkit.event.player.PlayerItemConsumeEvent e) {
        ItemStack item=e.getItem();
        if (!item.hasItemMeta()) return;
        String key=item.getItemMeta().getPersistentDataContainer().get(variantKey, PersistentDataType.STRING);
        Variant v=key==null?null:Variant.byKey(key);
        if (v==null) return;
        Player p=e.getPlayer();
        p.setFoodLevel(20); p.setSaturation(20f); p.setExhaustion(0f);
        p.setHealth(p.getMaxHealth()); p.setAbsorptionAmount(20);
        p.setFireTicks(0); p.setFreezeTicks(0); p.setRemainingAir(p.getMaximumAir());
        for (int i=0;i<v.effects.length;i++) {
            PotionEffectType type=v.effects[i];
            p.addPotionEffect(new PotionEffect(type, 20*60*5, v.levels[i], true, true, true));
        }
        if (v==Variant.ELECTRIC) p.getWorld().strikeLightningEffect(p.getLocation());
        if (v==Variant.INFERNO) p.getWorld().createExplosion(p.getLocation(), 2.0f, false, false, p);
        if (v==Variant.FROST) {
            for (Entity entity : p.getNearbyEntities(5,5,5)) if (entity instanceof org.bukkit.entity.Monster) entity.setFreezeTicks(20*8);
        }
        if (v==Variant.COSMIC) p.setVelocity(p.getLocation().getDirection().multiply(1.2).setY(1.4));
        p.sendMessage(v.color + "" + ChatColor.BOLD + "GLIZZY POWER! " + ChatColor.YELLOW + "Five minutes of legendary flavor.");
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

    @EventHandler public void onAdvancement(PlayerAdvancementDoneEvent e) {
        if (e.getAdvancement().getKey().getKey().equals("end/ender_dragon")) {
            Player p=e.getPlayer(); getConfig().set(path(p,"dragon"),true); saveConfig(); checkCosmic(p);
        }
    }

    private void checkCosmic(Player p) {
        if (getConfig().getBoolean(path(p,"dragon"),false)
                && unlocked(p,Variant.SPICY) && unlocked(p,Variant.FROST)
                && unlocked(p,Variant.ELECTRIC) && unlocked(p,Variant.INFERNO)
                && count(p,"crafted.classic")>0 && count(p,"crafted.spicy")>0
                && count(p,"crafted.frost")>0 && count(p,"crafted.electric")>0
                && count(p,"crafted.inferno")>0) unlock(p,Variant.COSMIC);
    }

    private void openMenu(Player p) {
        Inventory inv=Bukkit.createInventory(null,27,MENU_TITLE);
        Variant[] variants=Variant.values();
        int[] slots={10,11,12,14,15,16};
        for(int i=0;i<variants.length;i++) {
            Variant v=variants[i];
            ItemStack icon=unlocked(p,v)?createGlizzy(v,1):new ItemStack(Material.GRAY_DYE);
            ItemMeta m=icon.getItemMeta();
            if(!unlocked(p,v)) { m.setDisplayName(ChatColor.RED+"??? "+v.name); m.setLore(List.of(ChatColor.GRAY+"Locked recipe",ChatColor.YELLOW+"Objective: "+v.objective)); }
            else m.setLore(List.of(ChatColor.GREEN+"UNLOCKED",ChatColor.GRAY+v.description,ChatColor.YELLOW+"Crafting ingredient: "+v.ingredient));
            icon.setItemMeta(m); inv.setItem(slots[i],icon);
        }
        ItemStack book=new ItemStack(Material.WRITTEN_BOOK); ItemMeta bm=book.getItemMeta();
        bm.setDisplayName(ChatColor.GOLD+"The First Grillmaster's Journal");
        bm.setLore(List.of(ChatColor.GRAY+"Long ago, the First Grillmaster",ChatColor.GRAY+"created six recipes from Glizzy Essence.",ChatColor.GRAY+"Their secrets were scattered.",ChatColor.YELLOW+"Find every recipe. Become the legend."));
        book.setItemMeta(bm); inv.setItem(4,book);
        p.openInventory(inv);
    }

    @EventHandler public void onMenuClick(InventoryClickEvent e) {
        if (!MENU_TITLE.equals(e.getView().getTitle())) return;
        e.setCancelled(true);
    }

    @Override public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("This command is for players."); return true; }
        if (args.length==0 || args[0].equalsIgnoreCase("menu")) { openMenu(p); return true; }
        if (args[0].equalsIgnoreCase("journal")) {
            p.sendMessage(ChatColor.GOLD+""+ChatColor.BOLD+"THE LOST GRILLMASTER");
            for(Variant v:Variant.values()) p.sendMessage((unlocked(p,v)?ChatColor.GREEN+"✓ ":ChatColor.RED+"✗ ")+v.name+ChatColor.GRAY+" — "+(unlocked(p,v)?"Recipe discovered":v.objective));
            p.sendMessage(ChatColor.YELLOW+"Blazes: "+count(p,"blazes")+"/5 | Magma Cubes: "+count(p,"magma")+"/10");
            return true;
        }
        if (args[0].equalsIgnoreCase("give")) {
            if (!p.hasPermission("glizzies.admin")) { p.sendMessage(ChatColor.RED+"You need glizzies.admin."); return true; }
            if(args.length<2) { p.sendMessage(ChatColor.YELLOW+"Usage: /glizzy give <variant> [amount]"); return true; }
            Variant v=Variant.byKey(args[1]); if(v==null) { p.sendMessage(ChatColor.RED+"Unknown variant."); return true; }
            int amount=1; if(args.length>2) try { amount=Math.max(1,Math.min(64,Integer.parseInt(args[2]))); } catch(NumberFormatException ex) { p.sendMessage(ChatColor.RED+"Invalid amount."); return true; }
            p.getInventory().addItem(createGlizzy(v,amount)); return true;
        }
        p.sendMessage(ChatColor.YELLOW+"Usage: /glizzy [menu|journal|give <variant> [amount]]"); return true;
    }
}
