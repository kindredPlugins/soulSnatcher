
package at.gaderman.soulSnatcher.compatibility.versioning;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Function;

/// Some events like {@link EntityPotionEffectEvent} changed {@link EntityEvent#getEntity()} to return a {@link LivingEntity}
/// which leads to a NoSuchMethod exception on method calls on older versions pre 26.3
public final class VersionedEntityEvent {

    private static final Function<EntityPotionEffectEvent, LivingEntity> GET_ENTITY = resolveGetEntity();

    private VersionedEntityEvent() {
    }

    public static LivingEntity getEntity(EntityPotionEffectEvent event) {
        return GET_ENTITY.apply(event);
    }

    private static Function<EntityPotionEffectEvent, LivingEntity> resolveGetEntity() {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();

        try {
            // 1.21.5 .. 26.3: getEntity() returns Entity
            MethodHandle handle = lookup.findVirtual(EntityPotionEffectEvent.class, "getEntity",
                    MethodType.methodType(org.bukkit.entity.Entity.class)
            );

            return event -> invokeGetEntity(handle, event);

        } catch (ReflectiveOperationException ignored) {
            // Fall through to 26.4+
        }

        try {
            // 26.4+: getEntity() returns LivingEntity
            MethodHandle handle = lookup.findVirtual(EntityPotionEffectEvent.class, "getEntity",
                    MethodType.methodType(LivingEntity.class)
            );

            return event -> invokeGetEntity(handle, event);

        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static LivingEntity invokeGetEntity(MethodHandle handle, EntityPotionEffectEvent event) {
        try {
            Object entity = handle.invoke(event);

            if (!(entity instanceof LivingEntity livingEntity)) {
                throw new IllegalStateException("Expected LivingEntity but got: " + entity.getClass().getName());
            }

            return livingEntity;

        } catch (Throwable t) {
            throw new IllegalStateException("Could not retrieve entity from EntityPotionEffectEvent", t);
        }
    }
}