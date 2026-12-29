package at.gaderman.soulSnatcher.souls;

import org.bukkit.entity.EntityType;
import org.checkerframework.checker.nonempty.qual.NonEmpty;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/// Used if a soul belongs to a group of similar entity types, useful when split and there would be no reason to
/// separate them into unique souls, introduced because of llamas
public interface AdditionalSoulSourceHolder {

    @NotNull @NonEmpty List<EntityType> additionalSoulSources();

}
