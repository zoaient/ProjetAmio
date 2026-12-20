package eu.telecomnancy.amio.lightwatch.detection;

import java.time.Duration;
import java.util.Objects;

import eu.telecomnancy.amio.lightwatch.model.MoteReading;
import eu.telecomnancy.amio.lightwatch.settings.Settings;

public class LightDetector {
    private final Settings settings;

    public LightDetector() {
        this(Settings.defaults());
    }

    public LightDetector(Settings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    /** true si les deux relevés sont assez proches dans le temps pour être
     comparés. */
    public boolean isComparable(MoteReading previous, MoteReading current) {
        return Duration.between(previous.getTimestamp(), current.getTimestamp())
                .compareTo(settings.maxGap()) < 0;
    }
    /** true si la hausse entre les deux relevés traduit un allumage. */
    public boolean isRise(MoteReading previous, MoteReading current) {
        float previousLuminosity= previous.getLuminosity();
        float currentLuminosity= current.getLuminosity();
        return currentLuminosity - previousLuminosity >= settings.riseThreshold();

    }
    /** true si la baisse entre les deux relevés traduit une extinction. */
    public boolean isDrop(MoteReading previous, MoteReading current) {
        float previousLuminosity= previous.getLuminosity();
        float currentLuminosity= current.getLuminosity();
        return currentLuminosity - previousLuminosity <= -settings.riseThreshold();
    }
}
