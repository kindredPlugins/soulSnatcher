package at.gaderman.soulSnatcher.utils;

import com.destroystokyo.paper.ParticleBuilder;

public class ParticleUtils {
    /// Suppressed method for using #speed on {@link ParticleBuilder} since newer versions compiler-mark it and
    /// old versions still need it
    @SuppressWarnings("removal")
    public static ParticleBuilder withOldSpeed(ParticleBuilder builder, double speed){
        return builder.extra(speed);
    }
}
