package net.mahoynoy.glizzies;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Monster;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Locale;

public final class GlizzyAbilityManager implements Listener {
    private static final String[] VARIANTS = {"classic", "spicy", "frost", "electric", "inferno", "cosmic", "shadow", "toxic", "holy", "ancient", "super_bratwurst"};
    private static final String[] NAMES = {"Second Wind", "Rage Mode", "Absolute Zero", "Chain Reaction", "Hellfire", "Gravity Collapse", "Umbral Drain", "Plague Bloom", "Sanctuary", "Chrono Break", "Grand Feast"};
    private static final String[] DESCRIPTIONS = {
            "Restore yourself and nearby allies, then gain a defensive surge.",
            "Enter a berserker state and empower your next moments of combat.",
            "Freeze nearby monsters and slow their advance.",
            "Unleash lightning that jumps between nearby monsters.",
            "Detonate a ring of hellfire around you.",
            "Drag nearby monsters inward, suspend them, and release a cosmic burst.",
            "Turn invisible, empower yourself, and drain nearby foes.",
            "Spread poison and weakness through nearby monsters.",
            "Restore yourself and allies with a protective blessing.",
            "Accelerate yourself while slowing and damaging nearby foes.",
            "Unleash every kitchen secret: heal, empower, and devastate nearby foes."
    };
    private static final int[] COOLDOWNS = {45, 60, 45, 35, 60, 90, 55, 50, 65, 75, 120};
    private static final int[] XP_THRESHOLDS = {0, 100, 250, 450, 700, 1000, 1350, 1750, 2200, 2700};

    private final JavaPlugin plugin;
    private final NamespacedKey variantKey;
    private final NamespacedKey kindKey;
    private final GlizzyRpgExpansion rpgExpansion;

    public GlizzyAbilityManager(JavaPlugin plugin, GlizzyRpgExpansion rpgExpansion) {
        this.plugin = plugin;
        this.rpgExpansion = rpgExpansion;
        this.variantKey = new NamespacedKey(plugin, "variant");
        this.kindKey = new NamespacedKey(plugin, "item_kind");
    }

    @EventHandler
    public void onGlizzyConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        var data = item.getItemMeta().getPersistentDataContainer();
        if (!"glizzy".equals(data.get(kindKey, PersistentDataType.STRING))) return;
        int rankIndex = indexOf(data.get(variantKey, PersistentDataType.STRING));
        if (rankIndex < 0) return;
        Player player = event.getPlayer();
        int rank = rankIndex + 1;
        double power = 0.50 + (rankIndex * 0.15);
        int duration = (int) (20 * (30 + rank * 8) * (1.0 + (levelForXp(plugin.getConfig().getInt(path(player, "mastery." + VARIANTS[rankIndex] + ".xp"), 0)) - 1) * 0.04));
        int amplifier = Math.min(4, (rank - 1) / 4);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setExhaustion(0f);
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 2.0 + 2.0 * power));
        switch (rankIndex) {
            case 0 -> player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, duration, 0, true, true, true));
            case 1 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, duration, 0, true, true, true)); }
            case 2 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, duration, 0, true, true, true)); }
            case 3 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, duration, amplifier, true, true, true)); }
            case 4 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, duration, 0, true, true, true)); }
            case 5 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, duration, 1, true, true, true)); }
            case 6 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, duration, 0, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration, amplifier, true, true, true)); }
            case 7 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, 0, true, true, true)); }
            case 8 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, amplifier, true, true, true)); }
            case 9 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, duration, amplifier, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, duration, 0, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, amplifier, true, true, true)); }
            case 10 -> { player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, duration, 2, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, 1, true, true, true)); player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, duration, 1, true, true, true)); }
        }
        if (rankIndex == 3) player.getWorld().strikeLightningEffect(player.getLocation());
        if (rankIndex == 4) player.getWorld().spawnParticle(Particle.FLAME, player.getLocation(), 45, 2, 1, 2, 0.08);
        if (rankIndex == 2) for (Entity entity : player.getNearbyEntities(4, 3, 4)) if (entity instanceof Monster monster) monster.setFreezeTicks(Math.max(monster.getFreezeTicks(), (int) (40 * power)));
        if (rankIndex == 5) player.setVelocity(player.getLocation().getDirection().multiply(0.6 + power * 0.4).setY(0.7 + power * 0.3));
        if (rankIndex == 10) {
            for (Entity entity : player.getNearbyEntities(6, 4, 6)) if (entity instanceof Monster monster) monster.damage(4 * power, player);
            player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation(), 70, 2.5, 1.5, 2.5, 0.15);
        }
        String name = displayName(VARIANTS[rankIndex]);
        player.sendTitle(ChatColor.GOLD + "GLIZZY FEAST", ChatColor.YELLOW + name + ChatColor.GRAY + " • Rank " + rank + "/11", 5, 35, 10);
        player.sendMessage(ChatColor.GOLD + "✦ GLIZZY FEAST " + ChatColor.DARK_GRAY + "» " + ChatColor.YELLOW + name + ChatColor.GRAY + " • Rank " + rank + "/11 • Power " + String.format(Locale.US, "%.2fx", power) + ".");
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_BURP, 0.8f, 0.8f + (float) (rank * 0.06));
    }

    @EventHandler
    public void onAbilityUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        if (!player.isSneaking()) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer()
                .get(kindKey, PersistentDataType.STRING);
        if (!"glizzy".equals(kind)) return;
        String variant = item.getItemMeta().getPersistentDataContainer()
                .get(variantKey, PersistentDataType.STRING);
        int index = indexOf(variant);
        if (index < 0) return;

        event.setCancelled(true);
        long now = System.currentTimeMillis();
        long readyAt = plugin.getConfig().getLong(path(player, "abilityCooldowns." + variant), 0L);
        if (readyAt > now) {
            long seconds = Math.max(1, (readyAt - now + 999) / 1000);
            player.sendActionBar(Component.text(ChatColor.RED + NAMES[index] + " ready in " + seconds + "s"));
            return;
        }

        int level = masteryLevel(player, variant);
        plugin.getConfig().set(path(player, "lastAbilityVariant"), variant);
        plugin.getConfig().set(path(player, "lastAbilityAt"), now);
        double rankPower = 0.50 + (index * 0.15); // Rank 1 = 0.50x; Rank 11 = 2.00x.
        double masteryPower = 1.0 + (level - 1) * 0.06;
        double totalPower = rankPower * masteryPower;
        int cooldown = Math.max(10, (int) Math.ceil(COOLDOWNS[index] * (1.0 - (level - 1) * 0.015)));
        plugin.getConfig().set(path(player, "abilityCooldowns." + variant), now + cooldown * 1000L);
        cast(player, index, level, totalPower);
        addMasteryXp(player, variant, 20, "used " + NAMES[index]);
        rpgExpansion.awardAbilityXp(player, 15);
        player.sendActionBar(Component.text(ChatColor.GOLD + "RANK " + (index + 1) + "/11 " + ChatColor.YELLOW + NAMES[index] + ChatColor.GRAY + " • " + cooldown + "s cooldown"));
        player.sendMessage(ChatColor.GOLD + "✦ GLIZZY ABILITY " + ChatColor.DARK_GRAY + "» " + ChatColor.YELLOW + NAMES[index] + ChatColor.GRAY + " • Rank " + (index + 1) + "/11 • Power " + String.format(Locale.US, "%.2fx", totalPower));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.65f, 1.35f);
        plugin.saveConfig();
    }

    private void cast(Player player, int index, int level, double power) {
        Location center = player.getLocation();
        switch (index) {
            case 0 -> {
                double heal = Math.min(player.getMaxHealth() - player.getHealth(), 4.0 + level * 0.5);
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + heal));
                player.setFoodLevel(Math.min(20, player.getFoodLevel() + 6));
                player.setSaturation(Math.min(20f, player.getSaturation() + 4f));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100 + level * 10, 1, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100 + level * 10, 0, true, true, true));
                for (Entity entity : player.getNearbyEntities(5, 3, 5)) {
                    if (entity instanceof Player ally && ally != player) {
                        ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + 4.0));
                        ally.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, true, true));
                    }
                }
                center.getWorld().spawnParticle(Particle.HEART, center.add(0, 1, 0), 18, 1.5, 1, 1.5, 0.05);
            }
            case 1 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 160 + level * 15, Math.min(4, 1 + level / 4), true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 160 + level * 15, 1, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 160 + level * 15, 0, true, true, true));
                damageMonsters(player, 4.5 * power, 4.5, Particle.FLAME, false);
                center.getWorld().spawnParticle(Particle.FLAME, center, 45, 1.4, 0.8, 1.4, 0.08);
            }
            case 2 -> {
                int frozen = 0;
                for (Entity entity : player.getNearbyEntities(7 + level * 0.2, 5, 7 + level * 0.2)) {
                    if (entity instanceof Monster monster) {
                        monster.setFreezeTicks(Math.max(monster.getFreezeTicks(), 100 + level * 15));
                        monster.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100 + level * 12, 2, true, true, true));
                        frozen++;
                    }
                }
                center.getWorld().spawnParticle(Particle.SNOWFLAKE, center, 65, 3.5, 1.5, 3.5, 0.04);
                player.sendMessage(ChatColor.AQUA + "Absolute Zero froze " + frozen + " nearby monsters.");
            }
            case 3 -> {
                int hits = damageMonsters(player, 5.0 * power, 8.0, Particle.ELECTRIC_SPARK, true);
                center.getWorld().strikeLightningEffect(center);
                player.sendMessage(ChatColor.YELLOW + "Chain Reaction struck " + hits + " nearby monsters.");
            }
            case 4 -> {
                int hits = damageMonsters(player, 7.0 * power, 6.0, Particle.FLAME, false);
                for (Entity entity : player.getNearbyEntities(6, 3, 6)) {
                    if (entity instanceof Monster monster) monster.setFireTicks(Math.max(monster.getFireTicks(), 80 + level * 10));
                }
                center.getWorld().spawnParticle(Particle.LAVA, center, 45, 3.5, 0.6, 3.5, 0.1);
                center.getWorld().createExplosion(center, 0.0f, false, false, player);
                player.sendMessage(ChatColor.RED + "Hellfire scorched " + hits + " nearby monsters.");
            }
            case 5 -> {
                int pulled = 0;
                for (Entity entity : player.getNearbyEntities(10, 7, 10)) {
                    if (!(entity instanceof Monster monster)) continue;
                    Vector toward = center.toVector().subtract(monster.getLocation().toVector());
                    if (toward.lengthSquared() > 0.01) {
                        toward.normalize().multiply(0.75 + level * 0.035).setY(0.45 + level * 0.015);
                        monster.setVelocity(toward);
                    }
                    monster.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 50, 0, true, false, true));
                    monster.damage(3.0 * power, player);
                    pulled++;
                }
                center.getWorld().spawnParticle(Particle.PORTAL, center, 100, 3.5, 2, 3.5, 0.8);
                center.getWorld().spawnParticle(Particle.REVERSE_PORTAL, center, 50, 2.5, 1.5, 2.5, 0.4);
                player.sendMessage(ChatColor.LIGHT_PURPLE + "Gravity Collapse pulled " + pulled + " monsters into the void.");
            }
            case 10 -> {
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + Math.min(player.getMaxHealth() - player.getHealth(), 6.0 * power)));
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200 + level * 20, 2, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 200 + level * 20, 1, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200 + level * 20, 1, true, true, true));
                int hits = damageMonsters(player, 10.0 * power, 12.0, Particle.TOTEM_OF_UNDYING, true);
                center.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, center, 100, 3, 2, 3, 0.2);
                center.getWorld().playSound(center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.7f);
                player.sendMessage(ChatColor.LIGHT_PURPLE + "Grand Feast restored you and struck " + hits + " nearby monsters.");
            }

            case 0 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 100 + level * 10, 0, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100 + level * 10, 1, true, true, true));
                for (Entity entity : player.getNearbyEntities(6, 4, 6)) if (entity instanceof Monster monster) monster.damage(5 * multiplier, player);
                center.getWorld().spawnParticle(Particle.SOUL, center, 65, 2.5, 1, 2.5, 0.05);
            }
            case 1 -> {
                int hit = 0;
                for (Entity entity : player.getNearbyEntities(7, 5, 7)) if (entity instanceof Monster monster) {
                    monster.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 140 + level * 10, 1, true, true, true));
                    monster.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 1, true, true, true));
                    hit++;
                }
                center.getWorld().spawnParticle(Particle.SPORE_BLOSSOM_AIR, center, 75, 3, 1, 3, 0.08);
                player.sendMessage(ChatColor.GREEN + "Plague Bloom infected " + hit + " monsters.");
            }
            case 2 -> {
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 8 + level * 0.5));
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200 + level * 15, 1, true, true, true));
                for (Entity entity : player.getNearbyEntities(8, 5, 8)) if (entity instanceof Player ally) {
                    ally.setHealth(Math.min(ally.getMaxHealth(), ally.getHealth() + 6));
                    ally.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 120, 1, true, true, true));
                }
                center.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, center.add(0, 1, 0), 45, 2, 1.5, 2, 0.1);
            }
            case 3 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100 + level * 10, 2, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 100 + level * 10, 2, true, true, true));
                for (Entity entity : player.getNearbyEntities(8, 5, 8)) if (entity instanceof Monster monster) {
                    monster.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100 + level * 10, 3, true, true, true));
                    monster.damage(4 * multiplier, player);
                }
                center.getWorld().spawnParticle(Particle.REVERSE_PORTAL, center, 85, 3, 1.5, 3, 0.2);
            }
            case 4 -> {
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + Math.min(player.getMaxHealth() - player.getHealth(), 6 * power)));
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200 + level * 20, 2, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 200 + level * 20, 1, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 200 + level * 20, 1, true, true, true));
                int hits = 0;
                for (Entity entity : player.getNearbyEntities(12, 8, 12)) if (entity instanceof Monster monster) {
                    monster.damage(10 * power, player);
                    monster.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100 + level * 10, 1, true, true, true));
                    hits++;
                }
                center.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, center, 100, 3, 2, 3, 0.2);
                center.getWorld().playSound(center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.7f);
                player.sendMessage(ChatColor.LIGHT_PURPLE + "Grand Feast restored you and struck " + hits + " monsters.");
            }

            default -> { }
        }
    }

    private int damageMonsters(Player player, double damage, double radius, Particle particle, boolean chain) {
        int hits = 0;
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            if (!(entity instanceof Monster monster)) continue;
            monster.damage(damage, player);
            monster.getWorld().spawnParticle(particle, monster.getLocation().add(0, 1, 0), 12, 0.35, 0.45, 0.35, 0.05);
            hits++;
            if (chain && hits >= 5) break;
        }
        return hits;
    }

    @EventHandler
    public void onAbilityMenuClick(InventoryClickEvent event) {
        if (event.getView().getTitle().equals(ChatColor.DARK_PURPLE + "Glizzy Abilities & Mastery")) {
            event.setCancelled(true);
            if (event.getRawSlot() == 49 && event.getWhoClicked() instanceof Player player
                    && plugin instanceof GlizziesPlugin glizzies) {
                glizzies.openMenu(player);
            }
        }
    }

    @EventHandler
    public void onMonsterKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null || !(event.getEntity() instanceof Monster)) return;
        String last = plugin.getConfig().getString(path(killer, "lastAbilityVariant"), "");
        long castAt = plugin.getConfig().getLong(path(killer, "lastAbilityAt"), 0L);
        if (indexOf(last) >= 0 && System.currentTimeMillis() - castAt <= 30_000L) {
            addMasteryXp(killer, last, 5, "defeated a monster after casting");
            plugin.saveConfig();
        }
    }

    private void addMasteryXp(Player player, String variant, int amount, String reason) {
        String xpPath = path(player, "mastery." + variant + ".xp");
        int oldXp = plugin.getConfig().getInt(xpPath, 0);
        int newXp = Math.min(2700, oldXp + amount);
        plugin.getConfig().set(xpPath, newXp);
        int oldLevel = levelForXp(oldXp);
        int newLevel = levelForXp(newXp);
        if (newLevel > oldLevel) {
            player.sendTitle(ChatColor.GOLD + "MASTERY LEVEL UP", ChatColor.YELLOW + displayName(variant) + " • Level " + newLevel, 5, 45, 10);
            player.sendMessage(ChatColor.GOLD + displayName(variant) + " mastery reached level " + newLevel + "!");
        }
    }

    private int masteryLevel(Player player, String variant) {
        return levelForXp(plugin.getConfig().getInt(path(player, "mastery." + variant + ".xp"), 0));
    }

    private int levelForXp(int xp) {
        int level = 1;
        for (int i = 0; i < XP_THRESHOLDS.length; i++) if (xp >= XP_THRESHOLDS[i]) level = i + 1;
        return level;
    }

    private int nextThreshold(int level) {
        return level >= 10 ? XP_THRESHOLDS[9] : XP_THRESHOLDS[level];
    }

    private String path(Player player, String key) {
        return "players." + player.getUniqueId() + "." + key;
    }

    private int indexOf(String variant) {
        if (variant == null) return -1;
        for (int i = 0; i < VARIANTS.length; i++) if (VARIANTS[i].equalsIgnoreCase(variant)) return i;
        return -1;
    }

    private String displayName(String variant) {
        int index = indexOf(variant);
        return index < 0 ? variant : VARIANTS[index].substring(0, 1).toUpperCase(Locale.ROOT) + VARIANTS[index].substring(1);
    }

    public void openMenu(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 54, Component.text(ChatColor.DARK_PURPLE + "Glizzy Abilities & Mastery"));
        ItemStack pane = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta paneMeta = pane.getItemMeta(); paneMeta.setDisplayName(" "); pane.setItemMeta(paneMeta);
        for (int slot = 0; slot < 54; slot++) inventory.setItem(slot, pane);
        int[] slots = {10, 11, 12, 13, 14, 15, 28, 29, 30, 31, 32};
        for (int i = 0; i < VARIANTS.length; i++) {
            String variant = VARIANTS[i];
            int xp = plugin.getConfig().getInt(path(player, "mastery." + variant + ".xp"), 0);
            int level = levelForXp(xp);
            ItemStack icon = new ItemStack(Material.COOKED_PORKCHOP);
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + displayName(variant) + " — " + NAMES[i]);
            int target = nextThreshold(level);
            meta.setLore(List.of(
                    ChatColor.GRAY + DESCRIPTIONS[i],
                    ChatColor.AQUA + "Mastery: " + level + "/10",
                    ChatColor.GRAY + "XP: " + xp + (level < 10 ? "/" + target : " • MAX"),
                    ChatColor.YELLOW + "Cooldown: " + COOLDOWNS[i] + "s base",
                    ChatColor.GREEN + "Sneak + Right-click to cast"
            ));
            icon.setItemMeta(meta);
            inventory.setItem(slots[i], icon);
        }
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta(); backMeta.setDisplayName(ChatColor.YELLOW + "Back to Glizzies 2.0"); back.setItemMeta(backMeta);
        inventory.setItem(49, back);
        player.openInventory(inventory);
    }

    public boolean handleCommand(Player player, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("abilities")) {
            openMenu(player);
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("mastery")) {
            if (args.length < 2 || indexOf(args[1]) < 0) {
                player.sendMessage(ChatColor.YELLOW + "Usage: /glizzy mastery <classic|spicy|frost|electric|inferno|cosmic|shadow|toxic|holy|ancient|super_bratwurst>");
                return true;
            }
            String variant = args[1].toLowerCase(Locale.ROOT);
            int xp = plugin.getConfig().getInt(path(player, "mastery." + variant + ".xp"), 0);
            int level = levelForXp(xp);
            player.sendMessage(ChatColor.GOLD + displayName(variant) + " mastery: " + level + "/10 (" + xp + " XP).");
            return true;
        }
        return false;
    }
}
