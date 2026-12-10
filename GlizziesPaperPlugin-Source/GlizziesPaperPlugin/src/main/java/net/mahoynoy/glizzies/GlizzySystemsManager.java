package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class GlizzySystemsManager implements Listener {
    private static final String STASH_TITLE = ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Glizzy Vault";
    private final GlizziesPlugin plugin;
    private final NamespacedKey kindKey;
    private final NamespacedKey variantKey;
    private final NamespacedKey coatingKey;
    private final Map<UUID, String> openStashes = new HashMap<>();
    private final BukkitTask partyTask;

    private record Contract(String id, String title, String description, int target, int reward) {}
    private static final Contract[] CONTRACTS = {
        new Contract("hunter", "Monster Hunter", "Defeat 15 hostile mobs.", 15, 150),
        new Contract("chef", "Master Chef", "Craft 5 Glizzies.", 5, 175),
        new Contract("ability", "Power Practice", "Cast 3 Glizzy abilities.", 3, 200)
    };

    public GlizzySystemsManager(GlizziesPlugin plugin) {
        this.plugin = plugin;
        kindKey = new NamespacedKey(plugin, "item_kind");
        variantKey = new NamespacedKey(plugin, "variant");
        coatingKey = new NamespacedKey(plugin, "gun_coating");
        plugin.saveResource("messages.yml", false);
        partyTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickPartySynergy, 40L, 40L);
    }

    public void shutdown() { partyTask.cancel(); }
    private String base(Player p) { return "systems.players." + p.getUniqueId(); }
    private String today() { return LocalDate.now(ZoneOffset.UTC).toString(); }

    private Contract contract(Player p) {
        String root = base(p) + ".contract";
        if (!today().equals(plugin.getConfig().getString(root + ".date"))) {
            int index = Math.floorMod((int) LocalDate.now(ZoneOffset.UTC).toEpochDay(), CONTRACTS.length);
            plugin.getConfig().set(root + ".date", today());
            plugin.getConfig().set(root + ".id", CONTRACTS[index].id());
            plugin.getConfig().set(root + ".progress", 0);
            plugin.getConfig().set(root + ".claimed", false);
            plugin.saveConfig();
        }
        String id = plugin.getConfig().getString(root + ".id", "hunter");
        for (Contract c : CONTRACTS) if (c.id().equals(id)) return c;
        return CONTRACTS[0];
    }

    private int progress(Player p) { contract(p); return plugin.getConfig().getInt(base(p) + ".contract.progress", 0); }

    private void advance(Player p, String type) {
        Contract c = contract(p);
        String root = base(p) + ".contract";
        if (!c.id().equals(type) || plugin.getConfig().getBoolean(root + ".claimed", false)) return;
        int value = Math.min(c.target(), plugin.getConfig().getInt(root + ".progress", 0) + 1);
        plugin.getConfig().set(root + ".progress", value);
        plugin.saveConfig();
        if (value >= c.target()) {
            p.sendTitle(ChatColor.GOLD + "CONTRACT COMPLETE", ChatColor.YELLOW + c.title(), 5, 45, 10);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
        } else if (value == 1 || value % 5 == 0) {
            p.sendMessage(ChatColor.YELLOW + "Contract progress: " + value + "/" + c.target() + " — " + c.title());
        }
    }

    @EventHandler public void onMonsterKill(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer != null && e.getEntity() instanceof Monster) advance(killer, "hunter");
    }

    @EventHandler public void onCraft(CraftItemEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        ItemStack result = e.getRecipe().getResult();
        if (isGlizzy(result)) advance(p, "chef");
    }

    @EventHandler public void onAbility(PlayerInteractEvent e) {
        if (e.getHand() == null || e.getHand().name().equals("OFF_HAND")) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        if (p.isSneaking() && isGlizzy(e.getItem())) advance(p, "ability");
    }

    private boolean isGlizzy(ItemStack item) {
        return item != null && item.hasItemMeta()
            && "glizzy".equals(item.getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING));
    }

    private void showContract(Player p) {
        Contract c = contract(p);
        int value = progress(p);
        boolean claimed = plugin.getConfig().getBoolean(base(p) + ".contract.claimed", false);
        p.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "DAILY GLIZZY CONTRACT");
        p.sendMessage(ChatColor.YELLOW + c.title() + ChatColor.GRAY + " — " + c.description());
        p.sendMessage(ChatColor.AQUA + "Progress: " + value + "/" + c.target());
        p.sendMessage(claimed ? ChatColor.GREEN + "Reward already claimed."
            : value >= c.target() ? ChatColor.GREEN + "Use /glizzy quest claim to collect " + c.reward() + " RPG XP and a Forge Token."
            : ChatColor.GRAY + "Come back when the objective is complete.");
    }

    private void claimContract(Player p) {
        Contract c = contract(p);
        String root = base(p) + ".contract";
        if (plugin.getConfig().getBoolean(root + ".claimed", false)) {
            p.sendMessage(ChatColor.RED + "Today's contract reward has already been claimed."); return;
        }
        if (progress(p) < c.target()) {
            p.sendMessage(ChatColor.RED + "Contract incomplete: " + progress(p) + "/" + c.target() + "."); return;
        }
        plugin.getConfig().set(root + ".claimed", true);
        String xpPath = "players." + p.getUniqueId() + ".rpg.xp";
        plugin.getConfig().set(xpPath, plugin.getConfig().getInt(xpPath, 0) + c.reward());
        ItemStack token = new ItemStack(Material.NETHERITE_SCRAP);
        ItemMeta meta = token.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Glizzy Forge Token");
        meta.setLore(List.of(ChatColor.GRAY + "A contract reward accepted by the Grillmaster's Forge."));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "forge_token"), PersistentDataType.BYTE, (byte) 1);
        token.setItemMeta(meta);
        if (!p.getInventory().addItem(token).isEmpty()) p.getWorld().dropItemNaturally(p.getLocation(), token);
        plugin.saveConfig();
        p.sendMessage(ChatColor.GREEN + "Contract claimed! +" + c.reward() + " RPG XP and a Forge Token.");
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
    }

    private void openStash(Player p) {
        Inventory inv = Bukkit.createInventory(p, 54, STASH_TITLE);
        String path = base(p) + ".stash";
        List<?> stored = plugin.getConfig().getList(path);
        if (stored != null) for (int i = 0; i < Math.min(54, stored.size()); i++)
            if (stored.get(i) instanceof ItemStack item) inv.setItem(i, item);
        openStashes.put(p.getUniqueId(), path);
        p.openInventory(inv);
    }

    @EventHandler public void onStashClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p) || !STASH_TITLE.equals(e.getView().getTitle())) return;
        String path = openStashes.remove(p.getUniqueId());
        if (path == null) return;
        plugin.getConfig().set(path, e.getInventory().getContents());
        plugin.saveConfig();
    }

    private void saveLoadout(Player p, String name) {
        plugin.getConfig().set(base(p) + ".loadouts." + name.toLowerCase(Locale.ROOT), p.getInventory().getContents());
        plugin.saveConfig();
        p.sendMessage(ChatColor.GREEN + "Saved loadout '" + name + "'.");
    }

    private void loadLoadout(Player p, String name) {
        List<?> saved = plugin.getConfig().getList(base(p) + ".loadouts." + name.toLowerCase(Locale.ROOT));
        if (saved == null) { p.sendMessage(ChatColor.RED + "No saved loadout named '" + name + "'."); return; }
        ItemStack[] contents = new ItemStack[p.getInventory().getSize()];
        for (int i = 0; i < Math.min(contents.length, saved.size()); i++)
            if (saved.get(i) instanceof ItemStack item) contents[i] = item;
        p.getInventory().setContents(contents);
        p.sendMessage(ChatColor.GREEN + "Loaded loadout '" + name + "'.");
    }

    private void coatAmmo(Player p, String coating) {
        Material[] mats = {Material.RED_DYE, Material.YELLOW_DYE, Material.SLIME_BALL, Material.BLAZE_POWDER};
        String[] ids = {"ketchup", "mustard", "relish", "hot_sauce"};
        int index = -1;
        for (int i = 0; i < ids.length; i++) if (ids[i].equals(coating)) index = i;
        if (index < 0) { p.sendMessage(ChatColor.YELLOW + "Coatings: ketchup, mustard, relish, hot_sauce"); return; }
        if (!p.getInventory().containsAtLeast(new ItemStack(mats[index]), 1)) {
            p.sendMessage(ChatColor.RED + "Missing ingredient: " + mats[index] + "."); return;
        }
        ItemStack ammo = null;
        for (ItemStack item : p.getInventory().getStorageContents()) if (isGlizzy(item)) { ammo = item; break; }
        if (ammo == null) { p.sendMessage(ChatColor.RED + "You need a Glizzy in your inventory to coat."); return; }
        ItemMeta meta = ammo.getItemMeta();
        meta.getPersistentDataContainer().set(coatingKey, PersistentDataType.STRING, coating);
        ammo.setItemMeta(meta);
        p.getInventory().removeItem(new ItemStack(mats[index], 1));
        p.sendMessage(ChatColor.GREEN + "Applied " + coating.toUpperCase(Locale.ROOT) + " coating to your next Glizzy Gun round.");
        p.playSound(p.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, 0.7f, 1.3f);
    }

    private void tickPartySynergy() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            String own = heldVariant(p);
            if (own == null) continue;
            boolean partner = false;
            for (Entity entity : p.getNearbyEntities(10, 6, 10)) {
                if (entity instanceof Player other && !other.equals(p)) {
                    String theirs = heldVariant(other);
                    if (theirs != null && !theirs.equals(own)) { partner = true; break; }
                }
            }
            if (partner) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 0, true, false, true));
                p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 0, true, false, true));
                p.sendActionBar(net.kyori.adventure.text.Component.text(ChatColor.LIGHT_PURPLE + "✦ PARTY SYNERGY — Complementary Glizzies"));
            }
        }
    }

    private String heldVariant(Player p) {
        ItemStack item = p.getInventory().getItemInMainHand();
        if (!isGlizzy(item)) return null;
        return item.getItemMeta().getPersistentDataContainer().get(variantKey, PersistentDataType.STRING);
    }

    public boolean handleCommand(Player p, String[] args) {
        if (args.length == 0) return false;
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "quest", "contract" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("claim")) claimContract(p);
                else showContract(p);
                return true;
            }
            case "stash", "vault" -> { openStash(p); return true; }
            case "coat" -> {
                if (args.length < 2) p.sendMessage(ChatColor.YELLOW + "Usage: /glizzy coat <ketchup|mustard|relish|hot_sauce>");
                else coatAmmo(p, args[1].toLowerCase(Locale.ROOT));
                return true;
            }
            case "loadout" -> {
                if (args.length < 3) { p.sendMessage(ChatColor.YELLOW + "Usage: /glizzy loadout <save|load> <name>"); return true; }
                if (args[1].equalsIgnoreCase("save")) saveLoadout(p, args[2]);
                else if (args[1].equalsIgnoreCase("load")) loadLoadout(p, args[2]);
                else p.sendMessage(ChatColor.YELLOW + "Usage: /glizzy loadout <save|load> <name>");
                return true;
            }
            case "systems" -> {
                p.sendMessage(ChatColor.GOLD + "Glizzies 2.1.0 systems:");
                p.sendMessage(ChatColor.YELLOW + "/glizzy quest [claim]  /glizzy coat <type>");
                p.sendMessage(ChatColor.YELLOW + "/glizzy loadout <save|load> <name>  /glizzy stash");
                return true;
            }
        }
        return false;
    }
}
