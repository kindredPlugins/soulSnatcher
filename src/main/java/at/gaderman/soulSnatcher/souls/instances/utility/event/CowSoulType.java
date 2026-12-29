package at.gaderman.soulSnatcher.souls.instances.utility.event;

import at.gaderman.soulSnatcher.SoulSnatcher;
import at.gaderman.soulSnatcher.config.ConfigOption;
import at.gaderman.soulSnatcher.souls.SoulInstance;
import at.gaderman.soulSnatcher.souls.SoulType;
import at.gaderman.soulSnatcher.souls.config.ConfigHoldingSoulType;
import at.gaderman.soulSnatcher.souls.instances.SoulCategory;
import at.gaderman.soulSnatcher.souls.triggers.action.OnEntityPotionEffectTrigger;
import com.google.auto.service.AutoService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

@AutoService(SoulType.class)
public class CowSoulType extends ConfigHoldingSoulType {

    @Override
    public @NotNull SoulInstance<CowSoulType> create(LivingEntity carrier) {
        return new CowSoulInstance(carrier, this);
    }

    @Override
    public @NotNull String id() {
        return "cow_soul";
    }

    @Override
    public @NotNull EntityType entityType() {
        return EntityType.COW;
    }

    @Override
    public @NotNull SoulCategory category() {
        return SoulCategory.UTILITY;
    }

    @Override
    protected @NotNull String skullTexture() {
        return "8f8ce3915a21168d8394214552cdb5652e855e9e382001d596972fe3c009ea7d";
    }

    @Override
    public @NotNull Component defaultDisplayName() {
        return Component.text("Cow", TextColor.color(0x292017));
    }

    @Override
    public @NotNull List<Component> defaultDescription() {
        return List.of(
                Component.text("When being affected by a "),
                Component.text("negative ", NamedTextColor.RED)
                        .append(Component.text("effect, automatically", NamedTextColor.WHITE)),
                Component.text("cleanse them after a "),
                Component.text(wrapPlaceholder(MILK_DELAY_TICKS_CONFIG_ID) + "s ", NamedTextColor.YELLOW)
                        .append(Component.text("delay.", NamedTextColor.WHITE))
        );
    }

    //region Config Values

    private static final String MILK_DELAY_TICKS_CONFIG_ID = "milk_delay_ticks";
    private final ConfigOption<Integer> milkDelayTicks = configOption(MILK_DELAY_TICKS_CONFIG_ID, 15, FileConfiguration::getInt, value -> Math.max(value, 0), this::fromTicksToSeconds);

    @Override
    public Map<String, String> extraConfigPathCommentMap() {
        return Map.of(MILK_DELAY_TICKS_CONFIG_ID, "How much delay before the milk clears all negative effects in ticks (20 ticks = 1 second)");
    }

    //endregion

    public static class CowSoulInstance extends SoulInstance<CowSoulType> implements OnEntityPotionEffectTrigger {
        protected CowSoulInstance(LivingEntity carrier, CowSoulType soulType) {
            super(carrier, soulType);

            if (carrier.getActivePotionEffects().stream().anyMatch(effect -> effect.getType().getEffectCategory() == PotionEffectType.Category.HARMFUL))
                applyMilk(carrier);
        }

        private boolean milkInProcess;

        private void applyMilk(LivingEntity carrier) {
            milkInProcess = true;
            carrier.getWorld().playSound(carrier.getLocation(), Sound.ENTITY_WANDERING_TRADER_DRINK_MILK, 1f, 1f);

            SoulSnatcher.getPlugin().registerDelayedTask(() -> {
                milkInProcess = false;

                if (!carrier.isValid()) return;

                Runnable clearPotionEffects = () -> carrier.getActivePotionEffects().stream()
                        .filter(effect -> effect.getType().getEffectCategory() == PotionEffectType.Category.HARMFUL)
                        .forEach(effect -> carrier.removePotionEffect(effect.getType()));

                if (Bukkit.isStopping())
                    clearPotionEffects.run();
                else
                    carrier.getScheduler().run(SoulSnatcher.getPlugin(), _ -> clearPotionEffects.run(), null);

                carrier.getWorld().spawnParticle(Particle.END_ROD, carrier.getLocation().add(0, 1, 0), 30, 0.2, 0.2, 0.2, 0.1);
                carrier.getWorld().playSound(carrier.getLocation(), Sound.ENTITY_SPLASH_POTION_THROW, 1f, 2f);
            }, soulType().milkDelayTicks.cached());
        }

        @Override
        public void onEntityPotionEffect(LivingEntity carrier, EntityPotionEffectEvent event) {
            if (event.getNewEffect() == null) return;
            if (milkInProcess || event.getNewEffect().getType().getEffectCategory() != PotionEffectType.Category.HARMFUL)
                return;

            applyMilk(carrier);
        }
    }
}
