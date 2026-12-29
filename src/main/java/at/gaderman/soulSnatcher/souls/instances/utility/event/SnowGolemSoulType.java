package at.gaderman.soulSnatcher.souls.instances.utility.event;

import at.gaderman.soulSnatcher.SoulSnatcher;
import at.gaderman.soulSnatcher.config.ConfigOption;
import at.gaderman.soulSnatcher.mobGoals.ability.SnowballThrowGoal;
import at.gaderman.soulSnatcher.souls.SoulInstance;
import at.gaderman.soulSnatcher.souls.SoulType;
import at.gaderman.soulSnatcher.souls.config.ConfigHoldingSoulType;
import at.gaderman.soulSnatcher.souls.instances.SoulCategory;
import at.gaderman.soulSnatcher.souls.triggers.projectiles.OnEntityLaunchProjectileTrigger;
import com.google.auto.service.AutoService;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

@AutoService(SoulType.class)
public class SnowGolemSoulType extends ConfigHoldingSoulType {

    @Override
    public @NotNull SoulInstance<SnowGolemSoulType> create(LivingEntity carrier) {
        return new SnowGolemSoulInstance(carrier, this);
    }

    @Override
    public @NotNull String id() {
        return "snow_golem_soul";
    }

    @Override
    public @NotNull EntityType entityType() {
        return EntityType.SNOW_GOLEM;
    }

    @Override
    public @NotNull SoulCategory category() {
        return SoulCategory.UTILITY;
    }

    @Override
    protected @NotNull String skullTexture() {
        return "e6f20aec528c3968dd8164f9d9336b081b3a2c7ecf189cf73df6f925e5a4ed14";
    }

    @Override
    public @NotNull Component defaultDisplayName() {
        return Component.text("Snow Golem", TextColor.color(0xeeffff));
    }

    @Override
    public @NotNull List<Component> defaultDescription() {
        return List.of(
                Component.text("Shoot ")
                        .append(Component.text("infinite snowballs ", NamedTextColor.AQUA))
                        .append(Component.text("on a")),
                Component.text(wrapPlaceholder(SNOWBALL_COOLDOWN_CONFIG_ID) + "s ", NamedTextColor.GOLD)
                        .append(Component.text("cooldown.", NamedTextColor.WHITE))
        );
    }

    //region Config Values

    private static final String SNOWBALL_COOLDOWN_CONFIG_ID = "snowball_cooldown";

    private final ConfigOption<Integer> snowBallCooldown = configOption(SNOWBALL_COOLDOWN_CONFIG_ID, 10, FileConfiguration::getInt, value -> Math.max(value, 0), this::fromTicksToSeconds);

    @Override
    public Map<String, String> extraConfigPathCommentMap() {
        return Map.of(SNOWBALL_COOLDOWN_CONFIG_ID, "Cooldown applied to snowballs (20 ticks = 1 second)");
    }

    //endregion

    public static class SnowGolemSoulInstance extends SoulInstance<SnowGolemSoulType> implements OnEntityLaunchProjectileTrigger {

        private boolean launchesCustom;

        protected SnowGolemSoulInstance(LivingEntity carrier, SnowGolemSoulType soulType) {
            super(carrier, soulType);

            if(carrier instanceof Mob mob)
                Bukkit.getMobGoals().addGoal(mob, 0, new SnowballThrowGoal(mob));
        }

        @Override
        public void onEntityLaunchProjectile(LivingEntity carrier, Projectile projectile, ProjectileLaunchEvent event) {
            if(launchesCustom) return;

            if(!(projectile instanceof Snowball)) return;
            if(!(carrier instanceof Player player)) return;

            event.setCancelled(true);
            launchesCustom = true;
            player.launchProjectile(Snowball.class);
            player.getWorld().playSound(player.getEyeLocation(), Sound.ENTITY_SNOWBALL_THROW, 1f, 0.5f);
            player.setCooldown(Material.SNOWBALL, soulType().snowBallCooldown.cached());
            launchesCustom = false;
        }
    }
}
