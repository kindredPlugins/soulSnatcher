package at.gaderman.soulSnatcher.souls.instances.combat;

import at.gaderman.soulSnatcher.souls.SoulInstance;
import at.gaderman.soulSnatcher.souls.SoulType;
import at.gaderman.soulSnatcher.souls.config.ConfigHoldingSoulType;
import at.gaderman.soulSnatcher.souls.instances.SoulCategory;
import at.gaderman.soulSnatcher.souls.triggers.damage.OnDamageReceivedTrigger;
import com.google.auto.service.AutoService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.LlamaSpit;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@AutoService(SoulType.class)
public class LlamaSoulType extends ConfigHoldingSoulType {

    @Override
    public @NotNull SoulInstance<LlamaSoulType> create(LivingEntity carrier) {
        return new LlamaSoulInstance(carrier, this);
    }

    @Override
    public @NotNull String id() {
        return "llama_soul";
    }

    @Override
    public @NotNull EntityType entityType() {
        return EntityType.LLAMA;
    }

    @Override
    public @NotNull SoulCategory category() {
        return SoulCategory.COMBAT;
    }

    @Override
    protected @NotNull String skullTexture() {
        return "c2b1ecff77ffe3b503c30a548eb23a1a08fa26fd67cdff389855d74921368";
    }

    @Override
    public @NotNull Component defaultDisplayName() {
        return Component.text("Llama", TextColor.color(0x8d5d26));
    }

    @Override
    public @NotNull List<Component> defaultDescription() {
        return List.of(
                Component.text("When attacked, ")
                        .append(Component.text("spit ", NamedTextColor.AQUA))
                        .append(Component.text("back")),
                Component.text("onto the attacker.")
        );
    }

    //region Config Values

//    private static final String RAM_COOLDOWN_CONFIG_ID = "ram_cooldown";
//    private static final String RAM_STRENGTH_CONFIG_ID = "ram_strength";
//    private static final String RAM_THROUGH_STRENGTH_CONFIG_ID = "ram_through_strength";
//    private static final String RAM_DAMAGE_CONFIG_ID = "ram_damage";
//
//    private final ConfigOption<Integer> ramCooldown = configOption(RAM_COOLDOWN_CONFIG_ID, 6000, FileConfiguration::getInt, value -> Math.max(value, 0), this::fromMillisToSeconds);
//    private final ConfigOption<Double> ramStrength = configOption(RAM_STRENGTH_CONFIG_ID, 4.0, FileConfiguration::getDouble, value -> Math.max(value, 0));
//    private final ConfigOption<Double> ramThroughStrength = configOption(RAM_THROUGH_STRENGTH_CONFIG_ID, 3.0, FileConfiguration::getDouble, value -> Math.max(value, 0));
//    private final ConfigOption<Double> ramDamage = configOption(RAM_DAMAGE_CONFIG_ID, 1.3, FileConfiguration::getDouble, value -> Math.max(value, 0));
//
//    @Override
//    public Map<String, String> extraConfigPathCommentMap() {
//        return Map.of(
//                RAM_COOLDOWN_CONFIG_ID, "Cooldown between ram attacks in milliseconds (1000ms = 1s)",
//                RAM_STRENGTH_CONFIG_ID, "Strength of the ram attack applied on the target as horizontal force",
//                RAM_THROUGH_STRENGTH_CONFIG_ID, "Strength of the ram through boost applied on the attacker as horizontal force",
//                RAM_DAMAGE_CONFIG_ID, "Damage multiplier of the ram attack"
//        );
//    }

    //endregion

    public static class LlamaSoulInstance extends SoulInstance<LlamaSoulType> implements OnDamageReceivedTrigger {
        protected LlamaSoulInstance(LivingEntity carrier, LlamaSoulType soulType) {
            super(carrier, soulType);
        }

        @Override
        public void onDamageReceived(LivingEntity carrier, EntityDamageEvent event) {
            //ignored
        }

        @Override
        public void onDamageReceivedByEntity(LivingEntity carrier, LivingEntity damager, EntityDamageByEntityEvent event) {
            if(!carrier.hasLineOfSight(damager)) return;

            Vector direction = damager.getEyeLocation().subtract(carrier.getEyeLocation()).toVector().normalize()
                    .multiply(1.3);
            carrier.launchProjectile(LlamaSpit.class, direction);
            carrier.getWorld().playSound(carrier.getLocation(), Sound.ENTITY_LLAMA_SPIT, 1f, 1f);
        }
    }
}
