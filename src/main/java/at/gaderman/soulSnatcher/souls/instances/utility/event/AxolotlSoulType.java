package at.gaderman.soulSnatcher.souls.instances.utility.event;

import at.gaderman.soulSnatcher.SoulSnatcher;
import at.gaderman.soulSnatcher.config.ConfigOption;
import at.gaderman.soulSnatcher.souls.SoulInstance;
import at.gaderman.soulSnatcher.souls.SoulType;
import at.gaderman.soulSnatcher.souls.config.ConfigHoldingSoulType;
import at.gaderman.soulSnatcher.souls.instances.SoulCategory;
import at.gaderman.soulSnatcher.souls.triggers.damage.OnDamageReceivedTrigger;
import com.google.auto.service.AutoService;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.EntityEffect;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

@AutoService(SoulType.class)
public class AxolotlSoulType extends ConfigHoldingSoulType {

    @Override
    public @NotNull SoulInstance<AxolotlSoulType> create(LivingEntity carrier) {
        return new AxolotlSoulInstance(carrier, this);
    }

    @Override
    public @NotNull String id() {
        return "axolotl_soul";
    }

    @Override
    public @NotNull EntityType entityType() {
        return EntityType.AXOLOTL;
    }

    @Override
    public @NotNull SoulCategory category() {
        return SoulCategory.UTILITY;
    }

    @Override
    protected @NotNull String skullTexture() {
        return "debf2b113f4a81370a1cf9d2504e8756b66deef79e9433187da774b96c9f35ba";
    }

    @Override
    public @NotNull Component defaultDisplayName() {
        return Component.text("Axolotl", TextColor.color(0xf8b7dc));
    }

    @Override
    public @NotNull List<Component> defaultDescription() {
        return List.of(
                Component.text("When your health is reduced"),
                Component.text("below ")
                        .append(Component.text("50% ", NamedTextColor.RED))
                        .append(Component.text("gain a surge", NamedTextColor.WHITE)),
                Component.text("of ")
                        .append(Component.text("regeneration", NamedTextColor.LIGHT_PURPLE))
                        .append(Component.text("."))
        );
    }

    //region Config Values

    private static final String REGEN_COOLDOWN_CONFIG_ID = "regen_cooldown";
    private static final String REGEN_DURATION_CONFIG_ID = "regen_duration";

    private final ConfigOption<Integer> regenCooldown = configOption(REGEN_COOLDOWN_CONFIG_ID, 30000, FileConfiguration::getInt, value -> Math.max(value, 0), this::fromMillisToSeconds);
    private final ConfigOption<Integer> regenDuration = configOption(REGEN_DURATION_CONFIG_ID, 200, FileConfiguration::getInt, value -> Math.max(value, 0), this::fromTicksToSeconds);

    @Override
    public Map<String, String> extraConfigPathCommentMap() {
        return Map.of(
                REGEN_COOLDOWN_CONFIG_ID, "Cooldown between regen applied, starts at application, in milliseconds (1000ms = 1s)",
                REGEN_DURATION_CONFIG_ID, "How long regeneration I is applied in ticks (20 ticks = 1s)"
        );
    }

    //endregion

    public static class AxolotlSoulInstance extends SoulInstance<AxolotlSoulType> implements OnDamageReceivedTrigger {

        private long lastRegen;
        private ScheduledTask cooldownNoticeTask;

        protected AxolotlSoulInstance(LivingEntity carrier, AxolotlSoulType soulType) {
            super(carrier, soulType);

            if (carrier instanceof Player) {
                this.lastRegen = System.currentTimeMillis();
                runNoticeTask();
            }
        }

        @Override
        public void onDamageReceived(LivingEntity carrier, EntityDamageEvent event) {
            if (System.currentTimeMillis() - lastRegen < soulType().regenCooldown.cached()) return;

            double maxHealth = carrier.getAttribute(Attribute.MAX_HEALTH).getValue();

            if (carrier.getHealth() - event.getFinalDamage() > maxHealth / 2) return;

            lastRegen = System.currentTimeMillis();

            boolean hasAI = carrier.hasAI();
            carrier.playEffect(EntityEffect.ENTITY_DEATH);
            carrier.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, soulType().regenDuration.cached(), 0, false));

            if (carrier instanceof Player player) {
                carrier.getWorld().playSound(carrier, Sound.ENTITY_AXOLOTL_HURT, 1f, 0.5f);
                Particle.DUST.builder().location(player.getLocation().add(0, 1, 0))
                        .color(Color.fromRGB(0xffc8eb), 2)
                        .count(50)
                        .offset(0.8, 0.5, 0.8)
                        .receivers(24)
                        .spawn();

                runNoticeTask();
                return;
            }

            carrier.getScheduler().runDelayed(SoulSnatcher.getPlugin(), _ -> {
                if (carrier instanceof Creeper creeper) {
                    creeper.setIgnited(false);
                    creeper.setFuseTicks(0);
                }

                carrier.setAI(false);
            }, null, 20);

            carrier.getScheduler().runDelayed(SoulSnatcher.getPlugin(), _ -> {
                carrier.getTrackedBy().forEach(player -> {
                    player.hideEntity(SoulSnatcher.getPlugin(), carrier);
                    player.showEntity(SoulSnatcher.getPlugin(), carrier);

                    carrier.setAI(hasAI);
                });
            }, null, 40);
        }

        @Override
        public void onDamageReceivedByEntity(LivingEntity carrier, LivingEntity damager, EntityDamageByEntityEvent event) {

        }

        @Override
        protected void cleanUp() {
            super.cleanUp();

            if (cooldownNoticeTask != null)
                cooldownNoticeTask.cancel();
        }

        private void runNoticeTask() {
            if (!(carrier() instanceof Player player)) return;

            cooldownNoticeTask = player.getScheduler().runDelayed(SoulSnatcher.getPlugin(), _ -> {
                player.playSound(player, Sound.ENTITY_AXOLOTL_ATTACK, 2f, 0.5f);
                Particle.HAPPY_VILLAGER.builder().location(player.getEyeLocation())
                        .count(15)
                        .offset(0.4, 0.2, 0.4)
                        .receivers(8)
                        .spawn();
            }, () -> cooldownNoticeTask = null, (int) (soulType().regenCooldown.cached() / 1000.0 * 20));
        }
    }
}
