package at.gaderman.soulSnatcher.mobGoals.ability;

import at.gaderman.soulSnatcher.SoulSnatcher;
import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Snowball;
import org.jetbrains.annotations.NotNull;

public class SnowballThrowGoal extends SoulAbilityGoal {
    public SnowballThrowGoal(Mob mob) {
        super(mob);
    }

    public static final GoalKey<@NotNull Mob> GOAL_KEY = GoalKey.of(Mob.class, new NamespacedKey(SoulSnatcher.getPlugin(),
            "infused_snow_golem_throw"));

    @Override
    public @NotNull GoalKey<@NotNull Mob> getKey() {
        return GOAL_KEY;
    }

    @Override
    protected int activationCooldown() {
        return 1000;
    }

    @Override
    public void start() {
        super.start();
        mob.launchProjectile(Snowball.class);
        mob.getWorld().playSound(mob.getEyeLocation(), Sound.ENTITY_SNOWBALL_THROW, 1f, 0.5f);
    }
}
