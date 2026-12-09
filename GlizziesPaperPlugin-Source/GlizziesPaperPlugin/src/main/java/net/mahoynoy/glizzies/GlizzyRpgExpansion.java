package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.util.Vector;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import net.kyori.adventure.key.Key;
import org.bukkit.inventory.EquipmentSlot;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class GlizzyRpgExpansion implements Listener {
    private static final String[] NEW_VARIANTS = {"shadow", "toxic", "holy", "ancient", "super_bratwurst"};
    private static final String[] NEW_NAMES = {"Shadow Glizzy", "Toxic Glizzy", "Holy Glizzy", "Ancient Glizzy", "SUPER BRATWURST GLIZZY"};
    private static final String[] BOSS_IDS = {"grillmaster", "frost_king", "infernal_chef", "void_devourer"};
    private static final String[] BOSS_NAMES = {"The Lost Grillmaster", "The Frost King", "The Infernal Chef", "The Void Devourer"};
    private static final EntityType[] BOSS_TYPES = {EntityType.WITHER_SKELETON, EntityType.STRAY, EntityType.PIGLIN_BRUTE, EntityType.ENDERMAN};
    private static final double[] BOSS_HEALTH = {500, 420, 480, 600};
    private static final String[] BOSS_DROPS = {"ancient", "holy", "toxic", "shadow"};
    private final JavaPlugin plugin;
    private final NamespacedKey variantKey;
    private final NamespacedKey kindKey;
    private final NamespacedKey bossKey;
    private final NamespacedKey bossSigilKey;

    public GlizzyRpgExpansion(JavaPlugin plugin) {
        this.plugin = plugin;
        variantKey = new NamespacedKey(plugin, "variant");
        kindKey = new NamespacedKey(plugin, "item_kind");
        bossKey = new NamespacedKey(plugin, "glizzy_boss");
        bossSigilKey = new NamespacedKey(plugin, "boss_sigil");
        registerNewRecipes();
    }

    private void registerNewRecipes() {
        Material[] toppings = {Material.INK_SAC, Material.SPIDER_EYE, Material.GOLDEN_APPLE, Material.ECHO_SHARD, Material.NETHER_STAR};
        for (int i = 0; i < NEW_VARIANTS.length; i++) {
            String variant = NEW_VARIANTS[i];
            NamespacedKey recipeKey = new NamespacedKey(plugin, "recipe_" + variant);
            Bukkit.removeRecipe(recipeKey);
            if (!variant.equals("super_bratwurst")) {
                ShapedRecipe recipe = new ShapedRecipe(recipeKey, createGlizzy(variant, 1));
                recipe.shape(" B ", " P ", " I ");
                recipe.setIngredient('B', Material.BREAD);
                recipe.setIngredient('P', Material.COOKED_PORKCHOP);
                recipe.setIngredient('I', toppings[i]);
                Bukkit.addRecipe(recipe);
            }
            RecipeChoice.ExactChoice glizzy = new RecipeChoice.ExactChoice(createGlizzy(variant, 1));
            registerArmorRecipe(variant, "helmet", new String[]{"GGG", "G G"}, glizzy);
            registerArmorRecipe(variant, "chestplate", new String[]{"G G", "GGG", "GGG"}, glizzy);
            registerArmorRecipe(variant, "leggings", new String[]{"GGG", "G G", "G G"}, glizzy);
            registerArmorRecipe(variant, "boots", new String[]{"G G", "G G"}, glizzy);
        }
        NamespacedKey bratwurstKey = new NamespacedKey(plugin, "recipe_super_bratwurst");
        Bukkit.removeRecipe(bratwurstKey);
        ShapedRecipe bratwurst = new ShapedRecipe(bratwurstKey, createGlizzy("super_bratwurst", 1));
        bratwurst.shape("STH", " N ", " A ");
        bratwurst.setIngredient('S', new RecipeChoice.ExactChoice(createGlizzy("shadow", 1)));
        bratwurst.setIngredient('T', new RecipeChoice.ExactChoice(createGlizzy("toxic", 1)));
        bratwurst.setIngredient('H', new RecipeChoice.ExactChoice(createGlizzy("holy", 1)));
        bratwurst.setIngredient('N', Material.NETHER_STAR);
        bratwurst.setIngredient('A', new RecipeChoice.ExactChoice(createGlizzy("ancient", 1)));
        Bukkit.addRecipe(bratwurst);
    }

    private void registerArmorRecipe(String variant, String piece, String[] shape, RecipeChoice.ExactChoice choice) {
        NamespacedKey key = new NamespacedKey(plugin, "armor_" + variant + "_" + piece);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, createArmor(variant, piece));
        recipe.shape(shape);
        recipe.setIngredient('G', choice);
        Bukkit.addRecipe(recipe);
    }

    private ItemStack createArmor(String variant, String piece) {
        Material material = switch (piece) {
            case "helmet" -> Material.NETHERITE_HELMET;
            case "chestplate" -> Material.NETHERITE_CHESTPLATE;
            case "leggings" -> Material.NETHERITE_LEGGINGS;
            default -> Material.NETHERITE_BOOTS;
        };
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        int index = indexOf(variant);
        ChatColor[] colors = {ChatColor.DARK_PURPLE, ChatColor.GREEN, ChatColor.GOLD, ChatColor.DARK_AQUA, ChatColor.LIGHT_PURPLE};
        int protection = 4 + index;
        meta.setDisplayName(colors[index] + "" + ChatColor.BOLD + NEW_NAMES[index] + " " + piece);
        meta.setLore(List.of(ChatColor.GRAY + "Forged from " + NEW_NAMES[index] + ".",
                ChatColor.GOLD + "Grillmaster's armor",
                ChatColor.YELLOW + "Variant: " + NEW_NAMES[index],
                ChatColor.GRAY + "Rank " + (index + 7) + " • Protection " + protection + " • Unbreaking V • Mending"));
        meta.setItemModel(new NamespacedKey("glizzies", variant + "_" + piece));
        meta.getPersistentDataContainer().set(variantKey, PersistentDataType.STRING, variant);
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "armor");
        meta.addEnchant(Enchantment.PROTECTION, protection, true);
        meta.addEnchant(Enchantment.UNBREAKING, 5, true);
        meta.addEnchant(Enchantment.MENDING, 1, true);
        EquipmentSlot armorSlot = switch (piece) {
            case "helmet" -> EquipmentSlot.HEAD;
            case "chestplate" -> EquipmentSlot.CHEST;
            case "leggings" -> EquipmentSlot.LEGS;
            default -> EquipmentSlot.FEET;
        };
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.EQUIPPABLE,
                Equippable.equippable(armorSlot).assetId(Key.key("glizzies", variant)).build());
        return item;
    }

    public ItemStack createGlizzy(String variant, int amount) {
        int index = indexOf(variant);
        if (index < 0) return new ItemStack(Material.AIR);
        ChatColor[] colors = {ChatColor.DARK_PURPLE, ChatColor.GREEN, ChatColor.GOLD, ChatColor.DARK_AQUA, ChatColor.LIGHT_PURPLE};
        Material[] toppings = {Material.INK_SAC, Material.SPIDER_EYE, Material.GOLDEN_APPLE, Material.ECHO_SHARD, Material.NETHER_STAR};
        String[] descriptions = {
                "A bite from the dark between stars.",
                "A dangerously unstable recipe.",
                "A blessed meal that mends the soul.",
                "An ancient flavor that bends time.",
                "The final boss of the butcher counter. It has its own gravitational field."
        };
        ItemStack item = new ItemStack(Material.COOKED_PORKCHOP, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(colors[index] + "" + ChatColor.BOLD + NEW_NAMES[index]);
        meta.setLore(List.of(ChatColor.GRAY + descriptions[index],
                ChatColor.GOLD + "POWER RANK " + (index + 7) + " / 11",
                ChatColor.YELLOW + "RPG Variant • " + variant.toUpperCase(Locale.ROOT),
                ChatColor.GREEN + "Sneak + Right-click: " + abilityName(index + 6),
                ChatColor.GRAY + "Eat normally for its food power."));
        meta.setItemModel(new NamespacedKey("glizzies", variant));
        meta.getPersistentDataContainer().set(variantKey, PersistentDataType.STRING, variant);
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "glizzy");
        item.setItemMeta(meta);
        return item;
    }

    private String abilityName(int index) {
        return switch (index) {
            case 6 -> "Umbral Drain";
            case 7 -> "Plague Bloom";
            case 8 -> "Sanctuary";
            case 9 -> "Chrono Break";
            case 10 -> "Grand Feast";
            default -> "Unknown";
        };
    }

    private int indexOf(String variant) {
        if (variant == null) return -1;
        for (int i = 0; i < NEW_VARIANTS.length; i++) if (NEW_VARIANTS[i].equalsIgnoreCase(variant)) return i;
        return -1;
    }

    public boolean handleCommand(Player player, String[] args) {
        if (args.length == 0) return false;
        if (args[0].equalsIgnoreCase("bosses")) {
            player.sendMessage(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "THE GRILLMASTER'S BOUNTY");
            player.sendMessage(ChatColor.GRAY + "Find rare sigils from themed mobs, then use one on a solid block in its hunt location.");
            player.sendMessage(ChatColor.LIGHT_PURPLE + "Lost Grillmaster: " + ChatColor.GRAY + "rare Wither Skeleton drop in the Nether.");
            player.sendMessage(ChatColor.AQUA + "Frost King: " + ChatColor.GRAY + "rare Stray drop in snowy/icy Overworld biomes.");
            player.sendMessage(ChatColor.RED + "Infernal Chef: " + ChatColor.GRAY + "rare Blaze or Piglin Brute drop in the Nether.");
            player.sendMessage(ChatColor.DARK_PURPLE + "Void Devourer: " + ChatColor.GRAY + "rare Enderman drop in the End.");
            if (player.hasPermission("glizzies.admin")) player.sendMessage(ChatColor.YELLOW + "Admin: /glizzy boss summon <grillmaster|frost_king|infernal_chef|void_devourer>");
            return true;
        }
        if (args[0].equalsIgnoreCase("boss") && args.length >= 3 && args[1].equalsIgnoreCase("summon")) {
            if (!player.hasPermission("glizzies.admin")) {
                player.sendMessage(ChatColor.RED + "You need glizzies.admin to summon bosses.");
                return true;
            }
            if (!summonBoss(player, args[2])) player.sendMessage(ChatColor.RED + "Unknown boss. Use /glizzy bosses.");
            return true;
        }
        if (args[0].equalsIgnoreCase("give") && args.length >= 2 && indexOf(args[1]) >= 0) {
            if (!player.hasPermission("glizzies.admin")) {
                player.sendMessage(ChatColor.RED + "You need glizzies.admin to grant new variants.");
                return true;
            }
            int index = indexOf(args[1]);
            if (index < 0) {
                player.sendMessage(ChatColor.YELLOW + "Glizzies: classic, spicy, frost, electric, inferno, cosmic, shadow, toxic, holy, ancient");
                return true;
            }
            int amount = 1;
            if (args.length >= 3) {
                try { amount = Math.max(1, Math.min(64, Integer.parseInt(args[2]))); }
                catch (NumberFormatException ex) { player.sendMessage(ChatColor.RED + "Invalid amount."); return true; }
            }
            player.getInventory().addItem(createGlizzy(NEW_VARIANTS[index], amount));
            player.sendMessage(ChatColor.GREEN + "Granted " + NEW_NAMES[index] + ".");
            return true;
        }
        if (args[0].equalsIgnoreCase("forge")) {
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "THE GRILLMASTER'S FORGE");
            player.sendMessage(ChatColor.GRAY + "The Forge is the upgrade bench for Glizzy gear.");
            player.sendMessage(ChatColor.YELLOW + "Use a Smithing Table with a Glizzy in your inventory to open its upgrade path.");
            player.sendMessage(ChatColor.LIGHT_PURPLE + "SUPER BRATWURST: combine Shadow, Toxic, Holy, Ancient, and a Nether Star at the final forge.");
            return true;
        }
        if (args[0].equalsIgnoreCase("rpg")) {
            int level = playerLevel(player);
            int xp = plugin.getConfig().getInt(path(player, "rpg.xp"), 0);
            int next = xpForLevel(Math.min(50, level + 1));
            player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "GLIZZY ADVENTURER");
            player.sendMessage(ChatColor.YELLOW + "Level " + level + "/50  " + ChatColor.GRAY + "XP: " + xp + (level < 50 ? "/" + next : " • MAX LEVEL"));
            player.sendMessage(ChatColor.GRAY + "Health bonus: +" + String.format(Locale.US, "%.1f", (level - 1) * 0.2) + " hearts");
            player.sendMessage(ChatColor.AQUA + "Earn XP: monsters +15, bosses +250, abilities +XP. Every level grants health; every 5 levels grants damage.");
            player.sendMessage(ChatColor.YELLOW + "Next: hunt boss sigils, defeat the four bosses, collect their relic Glizzies, then craft the SUPER BRATWURST.");
            return true;
        }
        return false;
    }

    private boolean summonBoss(Player summoner, String id) {
        int index = -1;
        for (int i = 0; i < BOSS_IDS.length; i++) if (BOSS_IDS[i].equalsIgnoreCase(id)) index = i;
        if (index < 0) return false;
        Location spawn = summoner.getLocation().add(summoner.getLocation().getDirection().normalize().multiply(3));
        return spawnBoss(summoner, index, spawn);
    }

    private boolean spawnBoss(Player summoner, int index, Location spawn) {
        if (spawn.getWorld() == null) return false;
        LivingEntity boss = (LivingEntity) spawn.getWorld().spawnEntity(spawn, BOSS_TYPES[index]);
        boss.setCustomName(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + BOSS_NAMES[index] + ChatColor.RED + " [BOSS]");
        boss.setCustomNameVisible(true);
        boss.getPersistentDataContainer().set(bossKey, PersistentDataType.STRING, BOSS_IDS[index]);
        if (boss instanceof org.bukkit.entity.Mob mob) mob.setRemoveWhenFarAway(false);
        if (boss.getAttribute(Attribute.MAX_HEALTH) != null) boss.getAttribute(Attribute.MAX_HEALTH).setBaseValue(BOSS_HEALTH[index]);
        boss.setHealth(BOSS_HEALTH[index]);
        if (boss.getAttribute(Attribute.ATTACK_DAMAGE) != null) boss.getAttribute(Attribute.ATTACK_DAMAGE).setBaseValue(14 + index * 2);
        boss.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 1, true, false, true));
        boss.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0, true, false, true));
        boss.setGlowing(true);
        summoner.sendMessage(ChatColor.LIGHT_PURPLE + "The ground trembles... " + BOSS_NAMES[index] + " has arrived!");
        summoner.playSound(summoner.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.8f, 0.8f);
        startBossPulse(boss, index);
        return true;
    }

    private ItemStack createBossSigil(int index) {
        Material[] materials = {Material.WITHER_SKELETON_SKULL, Material.PACKED_ICE, Material.BLAZE_POWDER, Material.ENDER_EYE};
        ChatColor[] colors = {ChatColor.DARK_PURPLE, ChatColor.AQUA, ChatColor.RED, ChatColor.LIGHT_PURPLE};
        String[] names = {"Lost Grillmaster Sigil", "Frost King's Sigil", "Infernal Chef's Sigil", "Void Devourer's Sigil"};
        ItemStack item = new ItemStack(materials[index]);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(colors[index] + "" + ChatColor.BOLD + names[index]);
        meta.setLore(List.of(ChatColor.GRAY + "A relic that calls forth " + BOSS_NAMES[index] + ".",
                ChatColor.YELLOW + "Use on the matching altar block in the required hunt location.",
                ChatColor.DARK_GRAY + "Glizzies 2.0 Boss Hunt"));
        meta.getPersistentDataContainer().set(bossSigilKey, PersistentDataType.STRING, BOSS_IDS[index]);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isHuntLocation(int index, Location location) {
        World world = location.getWorld();
        if (world == null) return false;
        if (index == 0 || index == 2) return world.getEnvironment() == World.Environment.NETHER;
        if (index == 3) return world.getEnvironment() == World.Environment.THE_END;
        String biome = location.getBlock().getBiome().name();
        return world.getEnvironment() == World.Environment.NORMAL
                && (biome.contains("SNOW") || biome.contains("ICE") || biome.contains("FROZEN")
                || biome.contains("GROVE") || biome.contains("PEAKS"));
    }

    @EventHandler
    public void onBossSigilUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String id = item.getItemMeta().getPersistentDataContainer().get(bossSigilKey, PersistentDataType.STRING);
        if (id == null) return;
        event.setCancelled(true);
        int index = -1;
        for (int i = 0; i < BOSS_IDS.length; i++) if (BOSS_IDS[i].equals(id)) index = i;
        if (index < 0) return;
        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        if (clicked == null) return;
        Location anchor = clicked.getLocation();
        if (!isHuntLocation(index, anchor)) {
            player.sendMessage(ChatColor.RED + "This sigil can only be activated in its boss's hunt location. Use /glizzy bosses for clues.");
            return;
        }
        Material[] altars = {Material.OBSIDIAN, Material.BLUE_ICE, Material.MAGMA_BLOCK, Material.END_STONE};
        if (clicked.getType() != altars[index]) {
            player.sendMessage(ChatColor.RED + "This sigil requires an altar made from " + altars[index].name().replace('_', ' ').toLowerCase(Locale.ROOT) + ".");
            return;
        }
        Block spawnBlock = clicked.getRelative(BlockFace.UP);
        if (!spawnBlock.isPassable() || !spawnBlock.getRelative(BlockFace.UP).isPassable()) {
            player.sendMessage(ChatColor.RED + "The altar needs two clear blocks of space above it.");
            return;
        }
        Location spawn = spawnBlock.getLocation().add(0.5, 0, 0.5);
        if (spawnBoss(player, index, spawn)) {
            if (player.getGameMode() != GameMode.CREATIVE) item.setAmount(item.getAmount() - 1);
            player.sendMessage(ChatColor.GREEN + "The sigil is consumed. Defeat the boss for its guaranteed Glizzy relic!");
        }
    }

    private void startBossPulse(LivingEntity boss, int bossIndex) {
        new BukkitRunnable() {
            int pulse = 0;
            @Override public void run() {
                if (!boss.isValid() || boss.isDead()) { cancel(); return; }
                pulse++;
                Player target = null;
                double closest = 18 * 18;
                for (Entity entity : boss.getNearbyEntities(18, 12, 18)) {
                    if (entity instanceof Player player) {
                        double distance = player.getLocation().distanceSquared(boss.getLocation());
                        if (distance < closest) { closest = distance; target = player; }
                    }
                }
                if (target == null) return;
                Location at = boss.getLocation();
                if (bossIndex == 0) {
                    at.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, at, 35, 2, 1, 2, 0.04);
                    target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 0, true, true, true));
                    target.damage(4.0, boss);
                } else if (bossIndex == 1) {
                    at.getWorld().spawnParticle(Particle.SNOWFLAKE, at, 55, 3, 1, 3, 0.04);
                    target.setFreezeTicks(Math.max(target.getFreezeTicks(), 100));
                    target.damage(5.0, boss);
                } else if (bossIndex == 2) {
                    at.getWorld().spawnParticle(Particle.FLAME, at, 45, 2.5, 1, 2.5, 0.08);
                    target.setFireTicks(Math.max(target.getFireTicks(), 100));
                    target.damage(5.0, boss);
                } else {
                    at.getWorld().spawnParticle(Particle.PORTAL, at, 70, 3, 2, 3, 0.7);
                    Vector pull = at.toVector().subtract(target.getLocation().toVector()).normalize().multiply(0.65).setY(0.35);
                    target.setVelocity(pull);
                    target.damage(6.0, boss);
                }
                boss.getWorld().playSound(boss.getLocation(), Sound.ENTITY_EVOKER_PREPARE_ATTACK, 0.8f, 0.7f + bossIndex * 0.15f);
            }
        }.runTaskTimer(plugin, 80L, 100L);
    }

    @EventHandler
    public void onRpgJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        applyLevelStats(player, playerLevel(player));

        // Make all RPG Glizzy and matching armor recipes visible in the recipe book.
        for (String variant : NEW_VARIANTS) {
            player.discoverRecipe(new NamespacedKey(plugin, "recipe_" + variant));
            for (String piece : List.of("helmet", "chestplate", "leggings", "boots")) {
                player.discoverRecipe(new NamespacedKey(plugin, "armor_" + variant + "_" + piece));
            }
        }
    }

    private void awardBossSigil(Player killer, LivingEntity defeated) {
        int index = -1;
        double chance = 0.0;
        World world = defeated.getWorld();
        if (defeated.getType() == EntityType.WITHER_SKELETON && world.getEnvironment() == World.Environment.NETHER) {
            index = 0; chance = 0.06;
        } else if (defeated.getType() == EntityType.STRAY && isHuntLocation(1, defeated.getLocation())) {
            index = 1; chance = 0.08;
        } else if ((defeated.getType() == EntityType.BLAZE || defeated.getType() == EntityType.PIGLIN_BRUTE)
                && world.getEnvironment() == World.Environment.NETHER) {
            index = 2; chance = 0.07;
        } else if (defeated.getType() == EntityType.ENDERMAN && world.getEnvironment() == World.Environment.THE_END) {
            index = 3; chance = 0.05;
        }
        if (index < 0 || ThreadLocalRandom.current().nextDouble() >= chance) return;
        ItemStack sigil = createBossSigil(index);
        defeated.getWorld().dropItemNaturally(defeated.getLocation(), sigil);
        killer.sendMessage(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "BOSS SIGIL FOUND! "
                + ChatColor.YELLOW + "You found " + sigil.getItemMeta().getDisplayName()
                + ChatColor.GRAY + ". Use it on the matching altar block in the correct location.");
        killer.playSound(killer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        String bossId = event.getEntity().getPersistentDataContainer().get(bossKey, PersistentDataType.STRING);
        if (bossId == null) {
            Player killer = event.getEntity().getKiller();
            if (killer != null && event.getEntity() instanceof Monster) {
                awardXp(killer, 15, "monster defeat");
                awardBossSigil(killer, event.getEntity());
            }
            return;
        }
        int index = 0;
        for (int i = 0; i < BOSS_IDS.length; i++) if (BOSS_IDS[i].equals(bossId)) index = i;
        event.getDrops().clear();
        event.getDrops().add(createGlizzy(BOSS_DROPS[index], 1));

        event.setDroppedExp(0);
        Location location = event.getEntity().getLocation();
        for (Entity entity : location.getWorld().getNearbyEntities(location, 32, 20, 32)) {
            if (entity instanceof Player player) {
                awardXp(player, 250, "boss defeat");
                player.sendTitle(ChatColor.GOLD + "BOSS DEFEATED", ChatColor.YELLOW + BOSS_NAMES[index], 5, 55, 15);
                player.sendMessage(ChatColor.LIGHT_PURPLE + "Guaranteed boss reward: " + NEW_NAMES[indexOf(BOSS_DROPS[index])] + "!");
            }
        }
    }

    @EventHandler
    public void onNewVariantEat(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (!item.hasItemMeta()) return;
        String kind = item.getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING);
        String variant = item.getItemMeta().getPersistentDataContainer().get(variantKey, PersistentDataType.STRING);
        int index = indexOf(variant);
        if (!"glizzy".equals(kind) || index < 0) return;
        Player player = event.getPlayer();
        double rankPower = 0.50 + ((index + 6) * 0.15); // RPG variants occupy ranks 7-11.
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 4.0 * rankPower));
        player.setFoodLevel(20);
        player.setSaturation(20f);
        switch (index) {
            case 0 -> player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, (int) (20 * 30 * rankPower), 0, true, true, true));
            case 1 -> player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, (int) (20 * 30 * rankPower), 1, true, true, true));
            case 2 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, (int) (20 * 30 * rankPower), 1, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, (int) (20 * 30 * rankPower), 0, true, true, true));
            }
            case 3 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 20 * 60, 2, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 20 * 60, 0, true, true, true));
            }
            case 4 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, (int) (20 * 30 * rankPower), Math.min(2, (int) rankPower), true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, (int) (20 * 30 * rankPower), Math.min(1, (int) rankPower), true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, (int) (20 * 30 * rankPower), Math.min(1, (int) rankPower), true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 60 * 3, 1, true, true, true));
            }
            case 5 -> {
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 20 * 60, 2, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 60, 1, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 60, 1, true, true, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 60, 1, true, true, true));
            }
        }\n        int rank = index + 7;\n        player.sendTitle(ChatColor.GOLD + "GLIZZY FEAST", ChatColor.LIGHT_PURPLE + NEW_NAMES[index] + ChatColor.GRAY + " • Rank " + rank + "/11", 5, 35, 10);\n        player.sendMessage(ChatColor.GOLD + "✦ GLIZZY FEAST " + ChatColor.DARK_GRAY + "» " + ChatColor.LIGHT_PURPLE + NEW_NAMES[index] + ChatColor.GRAY + " • Rank " + rank + "/11 • Power " + String.format(Locale.US, "%.2fx", rankPower) + ".");\n    }\n\n    public void castNewAbility(Player player, String variant, int level, double power) {
        int index = indexOf(variant);
        if (index < 0) return;
        Location center = player.getLocation();
        double multiplier = power;
        switch (index) {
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
        }
    }

    public void awardAbilityXp(Player player, int amount) {
        awardXp(player, amount, "Glizzy ability use");
    }

    private void awardXp(Player player, int amount, String reason) {
        String xpPath = path(player, "rpg.xp");
        int oldXp = plugin.getConfig().getInt(xpPath, 0);
        int newXp = Math.min(xpForLevel(51), oldXp + amount);
        plugin.getConfig().set(xpPath, newXp);
        int oldLevel = levelFromXp(oldXp);
        int newLevel = levelFromXp(newXp);
        if (newLevel > oldLevel) {
            applyLevelStats(player, newLevel);
            if (newLevel % 5 == 0) player.sendMessage(ChatColor.LIGHT_PURPLE + "Milestone reached! Your monster damage bonus is now " + Math.min(10, newLevel / 5) + "%.");
            player.sendTitle(ChatColor.GOLD + "LEVEL UP!", ChatColor.YELLOW + "Adventurer Level " + newLevel, 5, 50, 15);
            player.sendMessage(ChatColor.GREEN + "+" + amount + " RPG XP (" + reason + ").");
        }
    }

    private int playerLevel(Player player) {
        return levelFromXp(plugin.getConfig().getInt(path(player, "rpg.xp"), 0));
    }

    private int levelFromXp(int xp) {
        int level = 1;
        while (level < 50 && xp >= xpForLevel(level + 1)) level++;
        return level;
    }

    private int xpForLevel(int level) {
        if (level <= 1) return 0;
        return 50 * (level - 1) * level / 2;
    }

    @EventHandler
    public void onRpgDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player) || event.getEntity() instanceof Player) return;
        int level = playerLevel(player);
        double bonus = Math.min(0.10, (level / 5) * 0.01);
        if (bonus > 0) event.setDamage(event.getDamage() * (1.0 + bonus));
    }

    private void applyLevelStats(Player player, int level) {
        if (player.getAttribute(Attribute.MAX_HEALTH) != null) {
            double max = 20.0 + Math.min(20.0, (level - 1) * 0.4);
            player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(max);
            if (player.getHealth() > max) player.setHealth(max);
        }
    }

    private String path(Player player, String key) {
        return "players." + player.getUniqueId() + "." + key;
    }
}
