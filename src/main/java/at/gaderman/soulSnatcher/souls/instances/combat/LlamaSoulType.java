package at.gaderman.soulSnatcher.souls.instances.combat;

import at.gaderman.soulSnatcher.souls.AdditionalSoulSourceHolder;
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
import org.checkerframework.checker.nonempty.qual.NonEmpty;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@AutoService(SoulType.class)
public class LlamaSoulType extends ConfigHoldingSoulType implements AdditionalSoulSourceHolder {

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
    public @NotNull @NonEmpty List<EntityType> additionalSoulSources() {
        return List.of(EntityType.TRADER_LLAMA);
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
