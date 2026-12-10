package net.mahoynoy.glizzies;

import net.kyori.adventure.text.Component;
import io.papermc.paper.event.player.PlayerStopUsingItemEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.util.RayTraceResult;
import org.bukkit.FluidCollisionMode;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class GlizzyGunManager implements Listener {
    private static final Set<String> VARIANTS = Set.of(
            "classic", "spicy", "frost", "electric", "inferno", "cosmic",
            "shadow", "toxic", "holy", "ancient", "super_bratwurst"
    );
    private static final int MAX_CHARGE_TICKS = 60;
    private static final double MAX_POWER_MULTIPLIER = 2.5;
    private static final double PERFECT_CHARGE_THRESHOLD = 0.999;

    private final JavaPlugin plugin;
    private final NamespacedKey variantKey;
    private final NamespacedKey kindKey;
    private final NamespacedKey gunRecipeKey;
    private final NamespacedKey coatingKey;
    private final Map<UUID, ChargeState> charging = new HashMap<>();

    private static final class ChargeState {
        int ticks;
        int notRaisedTicks;
        BukkitRunnable task;
    }

    public GlizzyGunManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.variantKey = new NamespacedKey(plugin, "variant");
        this.kindKey = new NamespacedKey(plugin, "item_kind");
        this.gunRecipeKey = new NamespacedKey(plugin, "glizzy_gun");
        this.coatingKey = new NamespacedKey(plugin, "gun_coating");
        registerRecipe();
    }

    private ItemStack createGun() {
        ItemStack gun = new ItemStack(Material.SPYGLASS);
        ItemMeta meta = gun.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "GLIZZY GUN");
        meta.setLore(java.util.List.of(
                ChatColor.GRAY + "A culinary weapon of questionable science.",
                ChatColor.YELLOW + "Hold right-click to charge; release to fire.",
                ChatColor.AQUA + "Longer charge = greater range and power.",
                ChatColor.AQUA + "Up to 2.5x damage at full charge.",
                ChatColor.LIGHT_PURPLE + "Perfect charge unlocks GOLDEN TOAST.",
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
        if (item == null || item.getType() != Material.SPYGLASS || !item.hasItemMeta()) return false;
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
            if (item != null && item.getAmount() > 0 && item.hasItemMeta()
                    && "glizzy".equals(item.getItemMeta().getPersistentDataContainer()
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
        if (!isGun(event.getItem())) return;
        if (player.hasCooldown(Material.SPYGLASS)) {
            event.setCancelled(true);
            return;
        }

        if (charging.containsKey(player.getUniqueId())) return;
        if (findAmmo(player) == null) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "Your Glizzy Gun is out of ammunition!");
            player.playSound(player.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.7f, 0.8f);
            return;
        }
        beginCharge(player);
    }

private void beginCharge(Player player) {
        if (charging.containsKey(player.getUniqueId())) return;
        ChargeState state = new ChargeState();
        charging.put(player.getUniqueId(), state);
        player.sendMessage(ChatColor.GOLD + "Charging Glizzy Gun — release to fire!");
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.65f, 1.5f);

        state.task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!charging.containsKey(player.getUniqueId())) {
                    cancel();
                    return;
                }
                if (!player.isOnline() || !isGun(player.getInventory().getItemInMainHand())) {
                    cancelCharge(player, false);
                    return;
                }
                if (!player.isHandRaised()) {
                    // Give the server a few ticks to enter the bow draw state after right-click.
                    if (state.ticks > 0) {
                        fireChargedShot(player, state.ticks);
                    } else if (++state.notRaisedTicks > 3) {
                        cancelCharge(player, false);
                    }
                    return;
                }
                state.notRaisedTicks = 0;
                state.ticks = Math.min(MAX_CHARGE_TICKS, state.ticks + 1);
                double progress = state.ticks / (double) MAX_CHARGE_TICKS;
                if (state.ticks % 10 == 0) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME,
                            0.35f + (float) progress * 0.35f, 0.8f + (float) progress * 1.2f);
                }
                int bars = (int) Math.round(progress * 20);
                String bar = ChatColor.AQUA + "▰".repeat(bars) + ChatColor.DARK_GRAY + "▱".repeat(20 - bars);
                ItemStack loadedAmmo = findAmmo(player);
                String loadedVariant = getVariant(loadedAmmo);
                String loadedLabel = loadedVariant == null ? "NO AMMO" : loadedVariant.toUpperCase(Locale.ROOT);
                player.sendActionBar(Component.text(ChatColor.YELLOW + loadedLabel + ChatColor.DARK_GRAY + " | " +
                        ChatColor.GOLD + "CHARGE " + ChatColor.WHITE + bar +
                        ChatColor.YELLOW + " " + Math.round(progress * 100) + "%"));
                if (state.ticks >= MAX_CHARGE_TICKS) {
                    player.sendActionBar(Component.text(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "FULLY CHARGED! RELEASE TO FIRE"));
                }
            }
        };
        state.task.runTaskTimer(plugin, 0L, 1L);
    }

private void fireChargedShot(Player player, int heldTicks) {
        ChargeState state = charging.remove(player.getUniqueId());
        if (state == null) return;
        if (state.task != null) state.task.cancel();

        int ticks = Math.max(heldTicks, state.ticks);
        ItemStack ammo = findAmmo(player);
        if (ammo == null) {
            player.sendMessage(ChatColor.RED + "No Glizzies left to fire!");
            return;
        }

        double charge = Math.min(1.0, Math.max(0, ticks) / (double) MAX_CHARGE_TICKS);
        double power = 1.0 + (MAX_POWER_MULTIPLIER - 1.0) * charge;
        String variant = getVariant(ammo);
        String coating = ammo.getItemMeta().getPersistentDataContainer().get(coatingKey, PersistentDataType.STRING);
        ItemStack projectileItem = ammo.clone();
        projectileItem.setAmount(1);
        ammo.setAmount(ammo.getAmount() - 1);

        double speed = 2.2 + charge * 2.8;
        Vector velocity = player.getEyeLocation().getDirection().normalize().multiply(speed);
        Location spawn = player.getEyeLocation().add(velocity.clone().normalize().multiply(0.9));
        ItemDisplay projectile = player.getWorld().spawn(spawn, ItemDisplay.class, display -> {
            display.setItemStack(projectileItem);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            display.setBillboard(Display.Billboard.FIXED);
            display.setGravity(false);
            display.setInvulnerable(true);
            display.setPersistent(false);
            display.setShadowRadius(0.0f);
            display.setViewRange(1.5f);
            display.setRotation(player.getLocation().getYaw(), player.getLocation().getPitch());
        });
        startGlizzyFlight(projectile, player, velocity, variant, charge, coating);
        player.setCooldown(Material.SPYGLASS, 8);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH,
                0.9f + (float) charge * 0.5f, 1.6f - (float) charge * 0.5f);
        player.sendMessage(ChatColor.GOLD + "FIRED " + ChatColor.YELLOW + variant.toUpperCase(Locale.ROOT)
                + ChatColor.GOLD + " GLIZZY — " + ChatColor.LIGHT_PURPLE
                + Math.round(power * 100) + "% POWER, " + Math.round(speed * 10) / 10.0 + " SPEED!");
    }

    @EventHandler
    public void onStopUsing(PlayerStopUsingItemEvent event) {
        Player player = event.getPlayer();
        if (!isGun(event.getItem())) return;
        ChargeState state = charging.get(player.getUniqueId());
        int ticks = state != null ? Math.max(event.getTicksHeldFor(), state.ticks) : event.getTicksHeldFor();
        fireChargedShot(player, ticks);
    }


    private void startGlizzyFlight(ItemDisplay display, Player shooter, Vector initialVelocity,
                                   String variant, double charge, String coating) {
        new BukkitRunnable() {
            private int age;
            private Location current = display.getLocation();

            @Override
            public void run() {
                if (!display.isValid() || !shooter.isOnline() || age++ >= 100) {
                    display.remove();
                    cancel();
                    return;
                }

                Vector step = initialVelocity.clone();
                double distance = step.length();
                Vector direction = step.clone().normalize();

                RayTraceResult entityHit = display.getWorld().rayTraceEntities(
                        current, direction, distance, 0.35,
                        entity -> entity instanceof LivingEntity && entity != shooter && entity != display);
                RayTraceResult blockHit = display.getWorld().rayTraceBlocks(
                        current, direction, distance, FluidCollisionMode.NEVER, true);

                boolean hitEntity = entityHit != null && entityHit.getHitEntity() instanceof LivingEntity;
                boolean hitBlock = blockHit != null && blockHit.getHitBlock() != null;
                double entityDistance = hitEntity && entityHit.getHitPosition() != null
                        ? current.toVector().distanceSquared(entityHit.getHitPosition()) : Double.MAX_VALUE;
                double blockDistance = hitBlock && blockHit.getHitPosition() != null
                        ? current.toVector().distanceSquared(blockHit.getHitPosition()) : Double.MAX_VALUE;

                if (hitEntity && entityDistance <= blockDistance) {
                    Location impact = entityHit.getHitPosition().toLocation(display.getWorld());
                    handleGlizzyImpact(variant, shooter, (LivingEntity) entityHit.getHitEntity(), impact, charge, coating);
                    display.remove();
                    cancel();
                    return;
                }
                if (hitBlock) {
                    Location impact = blockHit.getHitPosition().toLocation(display.getWorld());
                    applyImpactEffect(variant, shooter, impact, 1.0 + (MAX_POWER_MULTIPLIER - 1.0) * charge);
                    applyCoatingVisual(coating, impact);
                    if (charge >= PERFECT_CHARGE_THRESHOLD) applyGoldenToast(impact, shooter, null);
                    display.remove();
                    cancel();
                    return;
                }

                current.add(step);
                display.teleport(current);
                display.setRotation(direction.getX() == 0 && direction.getZ() == 0
                        ? display.getLocation().getYaw()
                        : (float) Math.toDegrees(Math.atan2(-direction.getX(), direction.getZ())),
                        (float) -Math.toDegrees(Math.asin(direction.getY())));
                Particle trail = switch (variant) {
                    case "spicy", "inferno" -> Particle.FLAME;
                    case "frost" -> Particle.SNOWFLAKE;
                    case "electric" -> Particle.ELECTRIC_SPARK;
                    case "cosmic" -> Particle.PORTAL;
                    case "shadow" -> Particle.SOUL;
                    case "toxic" -> Particle.SPORE_BLOSSOM_AIR;
                    case "holy" -> Particle.END_ROD;
                    case "ancient" -> Particle.ENCHANT;
                    case "super_bratwurst" -> Particle.TOTEM_OF_UNDYING;
                    default -> Particle.CRIT;
                };
                if (coating != null) trail = switch (coating) {
                    case "ketchup" -> Particle.DUST;
                    case "mustard" -> Particle.WAX_ON;
                    case "relish" -> Particle.SPORE_BLOSSOM_AIR;
                    case "hot_sauce" -> Particle.FLAME;
                    default -> trail;
                };
                display.getWorld().spawnParticle(trail, current, 2 + (int) (charge * 7),
                        0.08, 0.08, 0.08, 0.015 + charge * 0.04);
                if (charge >= PERFECT_CHARGE_THRESHOLD) {
                    display.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, current, 2, 0.1, 0.1, 0.1, 0.02);
                    display.getWorld().spawnParticle(Particle.END_ROD, current, 2, 0.08, 0.08, 0.08, 0.01);
                }
                if (charge >= 0.75) {
                    display.getWorld().spawnParticle(Particle.END_ROD, current, 1, 0.04, 0.04, 0.04, 0.01);
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void handleGlizzyImpact(String variant, Player shooter, LivingEntity target,
                                    Location impact, double charge, String coating) {
        double power = 1.0 + (MAX_POWER_MULTIPLIER - 1.0) * charge;
        if (target != shooter) {
            applyVariantEffect(variant, shooter, target, impact, power);
            applyCoatingEffect(coating, shooter, target, impact, power);
            if (charge >= PERFECT_CHARGE_THRESHOLD) applyGoldenToast(impact, shooter, target);
            if (charge >= 0.75) {
                impact.getWorld().spawnParticle(Particle.EXPLOSION, impact, 1, 0.2, 0.2, 0.2, 0);
                impact.getWorld().playSound(impact, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.25f);
                for (Entity nearby : target.getNearbyEntities(3.0, 2.0, 3.0)) {
                    if (nearby instanceof LivingEntity living && living != shooter && living != target) {
                        living.damage(2.0 + charge * 4.0, shooter);
                        Vector push = living.getLocation().toVector().subtract(impact.toVector()).normalize()
                                .multiply(0.55 + charge * 0.5);
                        push.setY(0.3 + charge * 0.3);
                        living.setVelocity(living.getVelocity().add(push));
                    }
                }
            }
        }
    }

    private void applyCoatingEffect(String coating, Player shooter, LivingEntity target, Location impact, double power) {
        if (coating == null) return;
        switch (coating) {
            case "ketchup" -> {
                target.setFireTicks(Math.max(target.getFireTicks(), (int) (60 * power)));
                target.damage(1.5 * power, shooter);
            }
            case "mustard" -> {
                target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, (int) (80 * power), 0, true, true, true));
                Vector push = target.getLocation().toVector().subtract(shooter.getLocation().toVector()).normalize().multiply(0.8 * power);
                push.setY(0.25 * power);
                target.setVelocity(target.getVelocity().add(push));
            }
            case "relish" -> target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, (int) (100 * power), 0, true, true, true));
            case "hot_sauce" -> {
                target.setFireTicks(Math.max(target.getFireTicks(), (int) (120 * power)));
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, (int) (50 * power), 0, true, true, true));
                target.damage(2.5 * power, shooter);
            }
        }
        applyCoatingVisual(coating, impact);
        impact.getWorld().playSound(impact, Sound.BLOCK_BREWING_STAND_BREW, 0.7f, 1.0f + (float) power * 0.2f);
    }

    private void applyCoatingVisual(String coating, Location impact) {
        if (coating == null) return;
        switch (coating) {
            case "ketchup" -> impact.getWorld().spawnParticle(Particle.DUST, impact, 18, 0.25, 0.25, 0.25, 0.0);
            case "mustard" -> impact.getWorld().spawnParticle(Particle.WAX_ON, impact, 18, 0.25, 0.25, 0.25, 0.02);
            case "relish" -> impact.getWorld().spawnParticle(Particle.SPORE_BLOSSOM_AIR, impact, 22, 0.3, 0.3, 0.3, 0.03);
            case "hot_sauce" -> impact.getWorld().spawnParticle(Particle.FLAME, impact, 28, 0.3, 0.3, 0.3, 0.05);
        }
    }

    /** 2.0 surprise: a perfect charge triggers Golden Toast, a radiant, block-safe splash burst. */
    private void applyGoldenToast(Location impact, Player shooter, LivingEntity directTarget) {
        impact.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, impact, 48, 0.8, 0.65, 0.8, 0.12);
        impact.getWorld().spawnParticle(Particle.END_ROD, impact, 36, 0.9, 0.75, 0.9, 0.08);
        impact.getWorld().spawnParticle(Particle.WAX_ON, impact, 18, 0.7, 0.6, 0.7, 0.04);
        impact.getWorld().playSound(impact, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.35f);
        for (Entity nearby : impact.getWorld().getNearbyEntities(impact, 4.0, 3.0, 4.0)) {
            if (!(nearby instanceof LivingEntity living) || living == shooter) continue;
            double bonusDamage = living == directTarget ? 6.0 : 4.0;
            living.damage(bonusDamage, shooter);
            living.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0, true, true, true));
            if (living != directTarget) {
                Vector knockback = living.getLocation().toVector().subtract(impact.toVector()).normalize().multiply(0.7);
                knockback.setY(0.35);
                living.setVelocity(living.getVelocity().add(knockback));
            }
        }
        shooter.sendMessage(ChatColor.GOLD + "✦ GOLDEN TOAST! " + ChatColor.YELLOW + "Perfect charge detonated a radiant Glizzy burst!");
    }

    private void stopCharge(Player player) {
        ChargeState state = charging.remove(player.getUniqueId());
        if (state != null && state.task != null) state.task.cancel();
    }

    private void cancelCharge(Player player, boolean message) {
        boolean wasCharging = charging.containsKey(player.getUniqueId());
        stopCharge(player);
        if (message && wasCharging) player.sendMessage(ChatColor.RED + "Glizzy Gun charge cancelled.");
    }

    @EventHandler
    public void onSwitchSlot(PlayerItemHeldEvent event) {
        cancelCharge(event.getPlayer(), true);
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        cancelCharge(event.getPlayer(), true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancelCharge(event.getPlayer(), false);
    }

    private void applyVariantEffect(String variant, Player shooter, LivingEntity target,
                                    Location location, double power) {
        switch (variant) {
            case "classic" -> {
                target.damage(5.0 * power, shooter);
                target.setVelocity(target.getVelocity().add(new Vector(0, 0.65 * power, 0)).add(
                        location.toVector().subtract(shooter.getLocation().toVector()).normalize().multiply(0.8 * power)));
                location.getWorld().spawnParticle(Particle.CRIT, location, 18, 0.3, 0.3, 0.3, 0.15);
            }
            case "spicy" -> {
                target.damage(4.0 * power, shooter);
                target.setFireTicks(Math.max(target.getFireTicks(), (int) (100 * power)));
                location.getWorld().spawnParticle(Particle.FLAME, location, 24, 0.35, 0.35, 0.35, 0.04);
            }
            case "frost" -> {
                target.damage(2.0 * power, shooter);
                target.setFreezeTicks(Math.max(target.getFreezeTicks(), (int) (160 * power)));
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESSNESS, (int) (100 * power), 3, true, true, true));
                location.getWorld().spawnParticle(Particle.SNOWFLAKE, location, 30, 0.4, 0.4, 0.4, 0.03);
            }
            case "electric" -> {
                target.damage(6.0 * power, shooter);
                location.getWorld().strikeLightningEffect(location);
                for (var nearby : target.getNearbyEntities(3 + power, 3 + power, 3 + power)) {
                    if (nearby instanceof LivingEntity living && living != shooter && living != target) {
                        living.damage(3.0 * power, shooter);
                    }
                }
            }
            case "inferno" -> {
                target.damage(5.0 * power, shooter);
                target.setFireTicks(Math.max(target.getFireTicks(), (int) (160 * power)));
                location.getWorld().createExplosion(location, (float) (1.6 * power), true, false, shooter);
                location.getWorld().spawnParticle(Particle.LAVA, location, 18, 0.4, 0.4, 0.4, 0.02);
            }
            case "cosmic" -> {
                target.damage(7.0 * power, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, (int) (50 * power), 2, true, true, true));
                target.setVelocity(target.getVelocity().setY(0.8 * power));
                location.getWorld().spawnParticle(Particle.PORTAL, location, 35, 0.5, 0.5, 0.5, 0.5);
            }
            case "shadow" -> {
                target.damage(4.0 * power, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, (int) (100 * power), 0, true, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, (int) (80 * power), 1, true, true, true));
                location.getWorld().spawnParticle(Particle.SMOKE, location, 28, 0.4, 0.4, 0.4, 0.05);
            }
            case "toxic" -> {
                target.damage(2.0 * power, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, (int) (160 * power), 2, true, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, (int) (100 * power), 0, true, true, true));
                location.getWorld().spawnParticle(Particle.SPORE_BLOSSOM_AIR, location, 24, 0.4, 0.4, 0.4, 0.03);
            }
            case "holy" -> {
                target.damage(target instanceof Monster ? 12.0 * power : 3.0 * power, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, (int) (120 * power), 0, true, true, true));
                shooter.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, (int) (100 * power), 1, true, true, true));
                location.getWorld().spawnParticle(Particle.END_ROD, location, 24, 0.35, 0.35, 0.35, 0.04);
            }
            case "ancient" -> {
                target.damage(4.0 * power, shooter);
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESSNESS, (int) (100 * power), 4, true, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, (int) (100 * power), 1, true, true, true));
                location.getWorld().spawnParticle(Particle.ENCHANT, location, 30, 0.4, 0.4, 0.4, 0.5);
            }
            case "super_bratwurst" -> {
                target.damage(14.0 * power, shooter);
                target.setFireTicks(Math.max(target.getFireTicks(), (int) (100 * power)));
                target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, (int) (100 * power), 1, true, true, true));
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESSNESS, (int) (60 * power), 2, true, true, true));
                location.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, location, 36, 0.5, 0.5, 0.5, 0.08);
                location.getWorld().spawnParticle(Particle.FLAME, location, 30, 0.4, 0.4, 0.4, 0.05);
                if (power >= 2.0) {
                    location.getWorld().createExplosion(location, 2.0f, false, false, shooter);
                }
            }
            default -> { return; }
        }
        location.getWorld().playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 0.45f, 1.7f);
    }

    private void applyImpactEffect(String variant, Player shooter, Location location, double power) {
        switch (variant) {
            case "inferno" -> location.getWorld().createExplosion(location, (float) (1.4 * power), true, false, shooter);
            case "electric" -> location.getWorld().strikeLightningEffect(location);
            case "frost" -> location.getWorld().spawnParticle(Particle.SNOWFLAKE, location, 20, 0.3, 0.3, 0.3, 0.02);
            case "toxic" -> location.getWorld().spawnParticle(Particle.SPORE_BLOSSOM_AIR, location, 20, 0.3, 0.3, 0.3, 0.03);
            case "shadow" -> location.getWorld().spawnParticle(Particle.SMOKE, location, 20, 0.3, 0.3, 0.3, 0.03);
            case "holy" -> shooter.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, (int) (100 * power), 1));
            case "cosmic" -> location.getWorld().spawnParticle(Particle.PORTAL, location, 30, 0.3, 0.3, 0.3, 0.3);
            case "spicy" -> location.getWorld().spawnParticle(Particle.FLAME, location, 20, 0.3, 0.3, 0.3, 0.03);
            case "ancient" -> location.getWorld().spawnParticle(Particle.ENCHANT, location, 20, 0.3, 0.3, 0.3, 0.3);
            default -> location.getWorld().spawnParticle(Particle.CRIT, location, 16, 0.3, 0.3, 0.3, 0.1);
        }
        if (power >= 2.0) {
            location.getWorld().spawnParticle(Particle.EXPLOSION, location, 1);
            location.getWorld().playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 0.7f, 1.2f);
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
