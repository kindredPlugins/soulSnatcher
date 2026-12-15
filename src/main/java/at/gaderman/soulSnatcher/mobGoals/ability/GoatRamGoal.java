package at.gaderman.soulSnatcher.mobGoals.ability;

import at.gaderman.soulSnatcher.SoulSnatcher;
import at.gaderman.soulSnatcher.souls.instances.combat.GoatSoulType;
import com.destroystokyo.paper.entity.ai.GoalKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

public class GoatRamGoal extends SoulAbilityGoal {

    private static final int RAM_TIMEOUT = 10;

    private final GoatSoulType.GoatSoulInstance goatSoul;
    private boolean hit;
    private int ticksSinceStart;

    public GoatRamGoal(Mob mob, GoatSoulType.GoatSoulInstance goatSoul) {
        super(mob);
        this.goatSoul = goatSoul;
    }

    public static final GoalKey<@NotNull Mob> GOAL_KEY = GoalKey.of(Mob.class, new NamespacedKey(SoulSnatcher.getPlugin(),
            "infused_goal_ram"));

    @Override
    public @NotNull GoalKey<@NotNull Mob> getKey() {
        return GOAL_KEY;
    }

    @Override
    public boolean shouldActivate() {
        return super.shouldActivate() && mob.isOnGround() && mob.getTarget().getLocation().distanceSquared(mob.getLocation()) < 100;
    }

    @Override
    public boolean shouldStayActive() {
        return !hit;
    }

    @Override
    protected int activationCooldown() {
        return 7000;
    }

    @Override
    public void start() {
        super.start();

        mob.getWorld().playSound(mob.getLocation(), Sound.ENTITY_GOAT_PREPARE_RAM, 1f, 1.3f);

        LivingEntity target = mob.getTarget();
        assert target != null;
        Vector direction = target.getLocation().subtract(mob.getLocation()).toVector().setY(0).normalize();
        mob.setVelocity(direction.multiply(2.5));
    }

    @Override
    public void tick() {
        super.tick();

        if (hit || ticksSinceStart > RAM_TIMEOUT) {
            stop();
            return;
        }

        mob.getNearbyEntities(0.5, 0.5, 0.5).stream()
                .filter(entity -> entity instanceof LivingEntity)
                .findFirst()
                .ifPresent(entity -> collide((LivingEntity) entity));

        ticksSinceStart++;
    }

    @Override
    public void stop() {
        super.stop();

        hit = false;
        ticksSinceStart = 0;
    }

    private void collide(LivingEntity target) {
        hit = true;
        goatSoul.performRam(mob, target);
    }
}
