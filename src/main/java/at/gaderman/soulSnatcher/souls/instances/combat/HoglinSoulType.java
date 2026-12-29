package at.gaderman.soulSnatcher.souls.instances.combat;

import at.gaderman.soulSnatcher.SoulSnatcher;
import at.gaderman.soulSnatcher.config.ConfigOption;
import at.gaderman.soulSnatcher.souls.SoulInstance;
import at.gaderman.soulSnatcher.souls.SoulType;
import at.gaderman.soulSnatcher.souls.config.ConfigHoldingSoulType;
import at.gaderman.soulSnatcher.souls.instances.SoulCategory;
import at.gaderman.soulSnatcher.souls.triggers.action.OnItemDamageTrigger;
import at.gaderman.soulSnatcher.souls.triggers.damage.OnDamageReceivedTrigger;
import com.google.auto.service.AutoService;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.jetbrains.annotations.NotNull;

import java.util.*;

@AutoService(SoulType.class)
public class HoglinSoulType extends ConfigHoldingSoulType {

    @Override
    public @NotNull SoulInstance<HoglinSoulType> create(LivingEntity carrier) {
        return new HoglinSoulInstance(carrier, this);
    }

    @Override
    public @NotNull String id() {
        return "hoglin_soul";
    }

    @Override
    public @NotNull EntityType entityType() {
        return EntityType.HOGLIN;
    }

    @Override
    public @NotNull SoulCategory category() {
        return SoulCategory.COMBAT;
    }

    @Override
    protected @NotNull String skullTexture() {
        return "7ad7b5aeb220c079e319cd70ac8800e80774a9313c22f38e77afb89999e6ec87";
    }

    @Override
    public @NotNull Component defaultDisplayName() {
        return Component.text("Hoglin", TextColor.color(0xe8a074));
    }

    @Override
    public @NotNull List<Component> defaultDescription() {
        return List.of(
                Component.text(wrapPlaceholder(DAMAGE_PRESERVE_CONFIG_ID) + "% ", NamedTextColor.RED)
                        .append(Component.text("of damage taken from", NamedTextColor.WHITE)),
                Component.text("players/mobs is split into ", NamedTextColor.WHITE),
                Component.text(wrapPlaceholder(BUFFER_SPLIT_CONFIG_ID), NamedTextColor.GOLD)
                        .append(Component.text(" portions taken in ", NamedTextColor.WHITE))
                        .append(Component.text(wrapPlaceholder(BUFFER_INTERVAL_CONFIG_ID) + "s ", NamedTextColor.YELLOW))
                        .append(Component.text("intervals.", NamedTextColor.WHITE))
        );
    }

    //region Config Values

    private static final String DAMAGE_PRESERVE_CONFIG_ID = "damage_preserve_amount";
    private static final String BUFFER_SPLIT_CONFIG_ID = "buffer_split_amount";
    private static final String BUFFER_INTERVAL_CONFIG_ID = "buffer_interval";

    private final ConfigOption<Double> damagePreserveMultiplier = configOption(DAMAGE_PRESERVE_CONFIG_ID, 0.4, FileConfiguration::getDouble, value -> Math.clamp(value, 0, 1), this::toPercentageString);
    private final ConfigOption<Integer> bufferSplitAmount = configOption(BUFFER_SPLIT_CONFIG_ID, 3, FileConfiguration::getInt, value -> Math.max(value, 0));
    private final ConfigOption<Integer> bufferInterval = configOption(BUFFER_INTERVAL_CONFIG_ID, 15, FileConfiguration::getInt, value -> Math.max(value, 0), this::fromTicksToSeconds);

    @Override
    public Map<String, String> extraConfigPathCommentMap() {
        return Map.of(
                DAMAGE_PRESERVE_CONFIG_ID, "How much of damage taken is added preserve pool (in % => 0.4 = 40%)",
                BUFFER_SPLIT_CONFIG_ID, "In how many portions the damage is split off",
                BUFFER_INTERVAL_CONFIG_ID, "Time between each buffered damage portion is applied in ticks (20 ticks = 1 second)"
        );
    }

    //endregion

    public static class HoglinSoulInstance extends SoulInstance<HoglinSoulType> implements OnDamageReceivedTrigger, OnItemDamageTrigger {
        protected HoglinSoulInstance(LivingEntity carrier, HoglinSoulType soulType) {
            super(carrier, soulType);
        }

        private int currentCycle;
        private ScheduledTask preserveApplicationTask;

        private boolean isDealingPreserveDamage;

        private final Map<Integer, List<BufferedDamage>> damageBuffer = new LinkedHashMap<>();

        @Override
        public void onDamageReceived(LivingEntity carrier, EntityDamageEvent event) {
            if (isDealingPreserveDamage || event.getFinalDamage() == 0 /* || event.getDamage() * (1 - soulType().damagePreserveMultiplier.cached()) < 1*/) {
                return;
            }

            double toPreserve = event.getDamage() * soulType().damagePreserveMultiplier.cached();
            double damageTaken = event.getDamage() - toPreserve;

            if (carrier.getNoDamageTicks() > 0 && carrier.getLastDamage() >= damageTaken)
                return;

            event.setDamage(damageTaken);

            int splitAmount = soulType().bufferSplitAmount.cached();
            for (int i = 0; i < splitAmount; i++) {
                BufferedDamage bufferedDamage = new BufferedDamage(event.getDamageSource(), toPreserve / splitAmount);

                int index = currentCycle + i + 1;
                List<BufferedDamage> bufferedDamageList = this.damageBuffer.getOrDefault(index, new ArrayList<>());
                bufferedDamageList.add(bufferedDamage);
                this.damageBuffer.put(index, bufferedDamageList);
            }

            if (preserveApplicationTask == null)
                preserveApplicationTask = carrier.getScheduler().runAtFixedRate(SoulSnatcher.getPlugin(), task -> {
                    if (!carrier.isValid() || damageBuffer.isEmpty()) {
                        task.cancel();
                        preserveApplicationTask = null;
                        return;
                    }

                    List<BufferedDamage> bufferedDamageList = damageBuffer.getOrDefault(currentCycle, Collections.emptyList());
                    damageBuffer.remove(currentCycle);

                    applyBufferedDamage(carrier, bufferedDamageList);
                    currentCycle++;
                }, null, 1, soulType().bufferInterval.cached());
        }

        @Override
        public void onDamageReceivedByEntity(LivingEntity carrier, LivingEntity damager, EntityDamageByEntityEvent event) {
        }

        //TODO: known issue, noDamage ticks for deferred damage allow certain damage sources like magma blocks to instantly apply damage again, causing huge durability damage
        @Override
        public void onItemDamage(Player player, PlayerItemDamageEvent event) {
            if (isDealingPreserveDamage)
                event.setCancelled(true);
        }

        private void applyBufferedDamage(LivingEntity carrier, List<BufferedDamage> bufferedDamageList) {
            var knockbackRes = carrier.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
            double initialKnBkRes = knockbackRes == null ? 0 : knockbackRes.getBaseValue();
            int noDamageTicks = carrier.getNoDamageTicks();

            try {
                if (knockbackRes != null) knockbackRes.setBaseValue(1.0);
                carrier.setNoDamageTicks(0);
                isDealingPreserveDamage = true;

                bufferedDamageList.forEach(bufferedDamage -> carrier.damage(bufferedDamage.damage(), bufferedDamage.source()));

            } finally {
                isDealingPreserveDamage = false;
                carrier.setNoDamageTicks(noDamageTicks);
                if (knockbackRes != null) knockbackRes.setBaseValue(initialKnBkRes);
            }

            carrier.getWorld().spawnParticle(Particle.BLOCK_CRUMBLE, carrier.getEyeLocation(), 2,
                    0.2, 0.2, 0.2, 0.1, Material.REDSTONE_BLOCK.createBlockData());
        }

        private record BufferedDamage(DamageSource source, double damage) {
        }

        @Override
        protected void cleanUp() {
            LivingEntity carrier = carrier();

            if (preserveApplicationTask != null)
                preserveApplicationTask.cancel();

            if (carrier.isValid()) {
                if (!damageBuffer.isEmpty()) {
                    isDealingPreserveDamage = true;
                    damageBuffer.values().stream().flatMap(List::stream).forEach(bufferedDamage -> {
                        int noDamageTicks = carrier.getNoDamageTicks();
                        carrier.setNoDamageTicks(0);
                        carrier.damage(bufferedDamage.damage, bufferedDamage.source);
                        carrier.setNoDamageTicks(noDamageTicks);
                    });
                    isDealingPreserveDamage = false;
                }
                damageBuffer.clear();
            }
        }
    }
}
