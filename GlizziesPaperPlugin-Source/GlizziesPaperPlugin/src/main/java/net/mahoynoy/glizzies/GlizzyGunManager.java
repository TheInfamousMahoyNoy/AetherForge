package net.mahoynoy.glizzies;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Locale;
import java.util.Set;

public final class GlizzyGunManager implements Listener {
    private static final Set<String> VARIANTS = Set.of(
            "classic", "spicy", "frost", "electric", "inferno", "cosmic",
            "shadow", "toxic", "holy", "ancient"
    );

    private final JavaPlugin plugin;
    private final NamespacedKey variantKey;
    private final NamespacedKey kindKey;
    private final NamespacedKey projectileVariantKey;
    private final NamespacedKey gunRecipeKey;

    public GlizzyGunManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.variantKey = new NamespacedKey(plugin, "variant");
        this.kindKey = new NamespacedKey(plugin, "item_kind");
        this.projectileVariantKey = new NamespacedKey(plugin, "glizzy_projectile_variant");
        this.gunRecipeKey = new NamespacedKey(plugin, "glizzy_gun");
        registerRecipe();
    }

    private ItemStack createGun() {
        ItemStack gun = new ItemStack(Material.CROSSBOW);
        ItemMeta meta = gun.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "GLIZZY GUN");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "A culinary weapon of questionable science.",
                ChatColor.YELLOW + "Right-click to fire a Glizzy from your inventory.",
                ChatColor.AQUA + "The ammunition determines the projectile's power.",
                ChatColor.DARK_GRAY + "Consumes one Glizzy per shot."
        ));
        meta.setItemModel(new NamespacedKey("glizzies", "glizzy_gun"));
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "glizzy_gun");
        gun.setItemMeta(meta);
        return gun;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipe(gunRecipeKey);
    }

    private void registerRecipe() {
        Bukkit.removeRecipe(gunRecipeKey);
        ShapedRecipe recipe = new ShapedRecipe(gunRecipeKey, createGun());
        recipe.shape("IRI", "NCN", " P ");
        recipe.setIngredient('I', Material.IRON_INGOT);
        recipe.setIngredient('R', Material.REDSTONE);
        recipe.setIngredient('N', Material.IRON_NUGGET);
        recipe.setIngredient('C', Material.CROSSBOW);
        recipe.setIngredient('P', Material.COOKED_PORKCHOP);
        Bukkit.addRecipe(recipe);
    }

    private boolean isGun(ItemStack item) {
        if (item == null || item.getType() != Material.CROSSBOW || !item.hasItemMeta()) return false;
        return "glizzy_gun".equals(item.getItemMeta().getPersistentDataContainer()
                .get(kindKey, PersistentDataType.STRING));
    }

    private String getVariant(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String variant = item.getItemMeta().getPersistentDataContainer()
                .get(variantKey, PersistentDataType.STRING);
        return variant != null && VARIANTS.contains(variant.toLowerCase(Locale.ROOT))
                ? variant.toLowerCase(Locale.ROOT) : null;
    }

    private ItemStack findAmmo(Player player) {
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item != null && item.getAmount() > 0 && "glizzy".equals(
                    item.getItemMeta() == null ? null : item.getItemMeta().getPersistentDataContainer()
                            .get(kindKey, PersistentDataType.STRING)) && getVariant(item) != null) {
                return item;
            }
        }
        return null;
    }

    @EventHandler
    public void onGunUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack held = event.getItem();
        if (!isGun(held)) return;
        event.setCancelled(true);

        if (player.hasCooldown(Material.CROSSBOW)) return;
        ItemStack ammo = findAmmo(player);
        if (ammo == null) {
            player.sendMessage(ChatColor.RED + "Your Glizzy Gun is out of ammunition!");
            player.playSound(player.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.7f, 0.8f);
            return;
        }

        String variant = getVariant(ammo);
        ItemStack projectileItem = ammo.clone();
        projectileItem.setAmount(1);
        ammo.setAmount(ammo.getAmount() - 1);

        Snowball projectile = player.launchProjectile(Snowball.class);
        projectile.setItem(projectileItem);
        projectile.setVelocity(player.getLocation().getDirection().normalize().multiply(2.0));
        projectile.getPersistentDataContainer().set(projectileVariantKey, PersistentDataType.STRING, variant);

        player.setCooldown(Material.CROSSBOW, 6);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.8f, 1.5f);
        player.sendMessage(ChatColor.GRAY + "Fired " + ChatColor.GOLD + variant.toUpperCase(Locale.ROOT) + " GLIZZY!");
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Snowball projectile)) return;
        String variant = projectile.getPersistentDataContainer()
                .get(projectileVariantKey, PersistentDataType.STRING);
        if (variant == null || !(projectile.getShooter() instanceof Player shooter)) return;

        if (event.getHitEntity() instanceof LivingEntity target && target != shooter) {
            applyVariantEffect(variant, shooter, target, target.getLocation());
        } else if (event.getHitBlock() != null) {
            applyImpactEffect(variant, shooter, projectile.getLocation());
        }
    }

    private void applyVariantEffect(String variant, Player shooter, LivingEntity target,
                                    org.bukkit.Location location) {
        switch (variant) {
            case "classic" -> {
                target.damage(5.0, shooter);
                target.setVelocity(target.getVelocity().add(new Vector(0, 0.65, 0)).add(
                        location.toVector().subtract(shooter.getLocation().toVector()).normalize().multiply(0.8)));
                location.getWorld().spawnParticle(Particle.CRIT, location, 18, 0.3, 0.3, 0.3, 0.15);
            }
            case "spicy" -> {
                target.damage(4.0, shooter);
                target.setFireTicks(Math.max(target.getFireTicks(), 100));
                location.getWorld().spawnParticle(Particle.FLAME, location, 24, 0.35, 0.35, 0.35, 0.04);
            }
            case "frost" -> {
                target.damage(2.0, shooter);
                target.setFreezeTicks(Math.max(target.getFreezeTicks(), 160));
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3, true, true, true));
                location.getWorld().spawnParticle(Particle.SNOWFLAKE, location, 30, 0.4, 0.4, 0.4, 0.03);
            }
            case "electric" -> {
                target.damage(6.0, shooter);
                location.getWorld().strikeLightningEffect(location);
                for (var nearby : target.getNearbyEntities(3, 3, 3)) {
                    if (nearby instanceof LivingEntity living && living != shooter && living != target) {
                        living.damage(3.0, shooter);
                    }
                }
            }
            case "inferno" -> {
                target.damage(5.0, shooter);
                target.setFireTicks(Math.max(target.getFireTicks(), 160));
                location.getWorld().createExplosion(location, 1.6f, true, false, shooter);
                location.getWorld().spawnParticle(Particle.LAVA, location, 18, 0.4, 0.4, 0.4, 0.02);
            }
            case "cosmic" -> {
                target.damage(7.0, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 50, 2, true, true, true));
                target.setVelocity(target.getVelocity().setY(0.8));
                location.getWorld().spawnParticle(Particle.PORTAL, location, 35, 0.5, 0.5, 0.5, 0.5);
            }
            case "shadow" -> {
                target.damage(4.0, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0, true, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 1, true, true, true));
                location.getWorld().spawnParticle(Particle.SMOKE, location, 28, 0.4, 0.4, 0.4, 0.05);
            }
            case "toxic" -> {
                target.damage(2.0, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 160, 2, true, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 100, 0, true, true, true));
                location.getWorld().spawnParticle(Particle.SPORE_BLOSSOM_AIR, location, 24, 0.4, 0.4, 0.4, 0.03);
            }
            case "holy" -> {
                target.damage(target instanceof org.bukkit.entity.Monster ? 12.0 : 3.0, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 120, 0, true, true, true));
                shooter.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1, true, true, true));
                location.getWorld().spawnParticle(Particle.END_ROD, location, 24, 0.35, 0.35, 0.35, 0.04);
            }
            case "ancient" -> {
                target.damage(4.0, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 4, true, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 1, true, true, true));
                location.getWorld().spawnParticle(Particle.ENCHANT, location, 30, 0.4, 0.4, 0.4, 0.5);
            }
            default -> { return; }
        }
        location.getWorld().playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 0.45f, 1.7f);
    }

    private void applyImpactEffect(String variant, Player shooter, org.bukkit.Location location) {
        switch (variant) {
            case "inferno" -> location.getWorld().createExplosion(location, 1.4f, true, false, shooter);
            case "electric" -> location.getWorld().strikeLightningEffect(location);
            case "frost" -> location.getWorld().spawnParticle(Particle.SNOWFLAKE, location, 20, 0.3, 0.3, 0.3, 0.02);
            case "toxic" -> location.getWorld().spawnParticle(Particle.SPORE_BLOSSOM_AIR, location, 20, 0.3, 0.3, 0.3, 0.03);
            case "shadow" -> location.getWorld().spawnParticle(Particle.SMOKE, location, 20, 0.3, 0.3, 0.3, 0.03);
            case "holy" -> shooter.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
            case "cosmic" -> location.getWorld().spawnParticle(Particle.PORTAL, location, 30, 0.3, 0.3, 0.3, 0.3);
            case "spicy" -> location.getWorld().spawnParticle(Particle.FLAME, location, 20, 0.3, 0.3, 0.3, 0.03);
            case "ancient" -> location.getWorld().spawnParticle(Particle.ENCHANT, location, 20, 0.3, 0.3, 0.3, 0.3);
            default -> location.getWorld().spawnParticle(Particle.CRIT, location, 16, 0.3, 0.3, 0.3, 0.1);
        }
    }

    public boolean handleCommand(Player player, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("gun")) {
            if (!player.hasPermission("glizzies.admin")) {
                player.sendMessage(ChatColor.RED + "You need glizzies.admin to get a Glizzy Gun.");
                return true;
            }
            player.getInventory().addItem(createGun());
            player.sendMessage(ChatColor.GREEN + "Glizzy Gun granted. Craft more with its recipe!");
            return true;
        }
        return false;
    }
}
