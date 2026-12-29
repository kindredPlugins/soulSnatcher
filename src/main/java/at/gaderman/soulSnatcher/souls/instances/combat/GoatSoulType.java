package at.gaderman.soulSnatcher.souls.instances.combat;

import at.gaderman.soulSnatcher.SoulSnatcher;
import at.gaderman.soulSnatcher.config.ConfigOption;
import at.gaderman.soulSnatcher.mobGoals.ability.GoatRamGoal;
import at.gaderman.soulSnatcher.souls.SoulInstance;
import at.gaderman.soulSnatcher.souls.SoulType;
import at.gaderman.soulSnatcher.souls.config.ConfigHoldingSoulType;
import at.gaderman.soulSnatcher.souls.instances.SoulCategory;
import at.gaderman.soulSnatcher.souls.triggers.damage.OnDamageDealtTrigger;
import at.gaderman.soulSnatcher.utils.ParticleUtils;
import com.google.auto.service.AutoService;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

@AutoService(SoulType.class)
public class GoatSoulType extends ConfigHoldingSoulType {

    @Override
    public @NotNull SoulInstance<GoatSoulType> create(LivingEntity carrier) {
        return new GoatSoulInstance(carrier, this);
    }

    @Override
    public @NotNull String id() {
        return "goat_soul";
    }

    @Override
    public @NotNull EntityType entityType() {
        return EntityType.GOAT;
    }

    @Override
    public @NotNull SoulCategory category() {
        return SoulCategory.COMBAT;
    }

    @Override
    protected @NotNull String skullTexture() {
        return "457a0d538fa08a7affe312903468861720f9fa34e86d44b89dcec5639265f03";
    }

    @Override
    public @NotNull Component defaultDisplayName() {
        return Component.text("Goat", TextColor.color(0x969696));
    }

    @Override
    public @NotNull List<Component> defaultDescription() {
        return List.of(
                Component.text("When ")
                        .append(Component.text("sprint attacking ", NamedTextColor.GOLD))
                        .append(Component.text("perform")),
                Component.text("a ram through the opponent"),
                Component.text("dealing large knockback and"),
                Component.text("increased damage.")
        );
    }

    //region Config Values

    private static final String RAM_COOLDOWN_CONFIG_ID = "ram_cooldown";
    private static final String RAM_STRENGTH_CONFIG_ID = "ram_strength";
    private static final String RAM_THROUGH_STRENGTH_CONFIG_ID = "ram_through_strength";
    private static final String RAM_DAMAGE_CONFIG_ID = "ram_damage";

    private final ConfigOption<Integer> ramCooldown = configOption(RAM_COOLDOWN_CONFIG_ID, 6000, FileConfiguration::getInt, value -> Math.max(value, 0), this::fromMillisToSeconds);
    private final ConfigOption<Double> ramStrength = configOption(RAM_STRENGTH_CONFIG_ID, 3.3, FileConfiguration::getDouble, value -> Math.max(value, 0));
    private final ConfigOption<Double> ramThroughStrength = configOption(RAM_THROUGH_STRENGTH_CONFIG_ID, 2.5, FileConfiguration::getDouble, value -> Math.max(value, 0));
    private final ConfigOption<Double> ramDamage = configOption(RAM_DAMAGE_CONFIG_ID, 1.3, FileConfiguration::getDouble, value -> Math.max(value, 0));

    @Override
    public Map<String, String> extraConfigPathCommentMap() {
        return Map.of(
                RAM_COOLDOWN_CONFIG_ID, "Cooldown between ram attacks in milliseconds (1000ms = 1s)",
                RAM_STRENGTH_CONFIG_ID, "Strength of the ram attack applied on the target as horizontal force",
                RAM_THROUGH_STRENGTH_CONFIG_ID, "Strength of the ram through boost applied on the attacker as horizontal force",
                RAM_DAMAGE_CONFIG_ID, "Damage multiplier of the ram attack"
        );
    }

    //endregion

    public static class GoatSoulInstance extends SoulInstance<GoatSoulType> implements OnDamageDealtTrigger {
        private long lastRamTime;
        private ScheduledTask notifyRamReadyTask;

        protected GoatSoulInstance(LivingEntity carrier, GoatSoulType soulType) {
            super(carrier, soulType);

            if (carrier instanceof Mob mob)
                Bukkit.getMobGoals().addGoal(mob, 0, new GoatRamGoal(mob, this));
            else {
                lastRamTime = System.currentTimeMillis();
                notifyRamReadyTask();
            }
        }

        @Override
        public void onDamageDealt(LivingEntity carrier, LivingEntity target, EntityDamageByEntityEvent event) {
            if (!(carrier instanceof Player player)) return;
            if (event.getDamageSource().isIndirect() || !carrier.isOnGround()) return;
            if (!player.isSprinting()) return;
            if (System.currentTimeMillis() - lastRamTime < soulType().ramCooldown.cached()) return;

            lastRamTime = System.currentTimeMillis();
            notifyRamReadyTask();

            event.setDamage(event.getDamage() * soulType().ramDamage.cached());

            carrier.getScheduler().runDelayed(SoulSnatcher.getPlugin(), _ -> performRam(carrier, target),
                    null, 1);
        }

        public void performRam(LivingEntity carrier, LivingEntity target) {
            double resFactor = 0;
            var kbRes = target.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
            if (kbRes != null) resFactor = Math.clamp(kbRes.getValue(), 0, 1);

            Vector direction = target.getLocation().subtract(carrier.getLocation()).toVector().normalize().multiply(1 - resFactor).setY(0);

            target.setVelocity(direction.clone().multiply(soulType().ramStrength.cached()).setY(0.6));

            carrier.setVelocity(carrier.getVelocity().add(direction.clone()
                    .multiply(soulType().ramThroughStrength.cached()).setY(0.2)));

            carrier.getWorld().playSound(carrier.getLocation(), Sound.ENTITY_GOAT_HORN_BREAK, 1f, 1f);
            carrier.getWorld().playSound(carrier.getLocation(), Sound.ENTITY_GOAT_RAM_IMPACT, 1f, 1f);

            Particle.EXPLOSION.builder().location(target.getEyeLocation())
                    .count(1)
                    .receivers(24)
                    .spawn();
        }

        private void notifyRamReadyTask() {
            if (notifyRamReadyTask != null) return;
            if (!(carrier() instanceof Player player)) return;

            notifyRamReadyTask = player.getScheduler().runDelayed(SoulSnatcher.getPlugin(), _ -> {
                player.playSound(player, Sound.ENTITY_GOAT_AMBIENT, 1f, 1.2f);

                ParticleUtils.withOldSpeed(Particle.ITEM.builder(), 0.1).location(player.getEyeLocation())
                        .count(30)
                        .offset(0.4, 0.2, 0.4)
                        .data(ItemStack.of(Material.GOAT_HORN))
                        .receivers(player)
                        .spawn();
                notifyRamReadyTask = null;
            }, null, (int) (soulType().ramCooldown.cached() / 1000.0 * 20));
        }

        @Override
        protected void cleanUp() {
            super.cleanUp();

            if (notifyRamReadyTask != null)
                notifyRamReadyTask.cancel();
        }
    }
}
