package eu.telecomnancy.amio.lightwatch.detection;

import eu.telecomnancy.amio.lightwatch.model.MoteReading;
import eu.telecomnancy.amio.lightwatch.settings.Settings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class MoteStateStore {
    public enum LightState { UNKNOWN, ON, OFF }

    public static final class Transitions {
        private final Set<String> turnedOn;
        private final Set<String> turnedOff;

        private Transitions(Set<String> turnedOn, Set<String> turnedOff) {
            this.turnedOn = Collections.unmodifiableSet(new LinkedHashSet<>(turnedOn));
            this.turnedOff = Collections.unmodifiableSet(new LinkedHashSet<>(turnedOff));
        }

        public Set<String> getTurnedOn() {
            return turnedOn;
        }

        public Set<String> getTurnedOff() {
            return turnedOff;
        }
    }

    // Considérant qu'on n'ajoute pas de capteurs pendant l'execution du tout
    public class MoteState {
        private MoteReading reading;
        private LightState lightState;

        public MoteState(MoteReading reading, LightState lightState) {
            this.reading = Objects.requireNonNull(reading, "reading");
            this.lightState = Objects.requireNonNull(lightState, "lightState");
        }

        public MoteReading getReading() {
            return reading;
        }

        public LightState getLightState() {
            return lightState;
        }
    }

    private final List<MoteState> states = new ArrayList<>();
    private final LightDetector lightDetector;

    public MoteStateStore() {
        this(Settings.defaults());
    }

    public MoteStateStore(Settings settings) {
        lightDetector = new LightDetector(settings);
    }

    public synchronized LightState getState(MoteReading reading) {
        for (MoteState state : states) {
            if (state.getReading().getMoteId().equals(reading.getMoteId())) {
                return state.getLightState();
            }
        }
        return LightState.UNKNOWN;
    }
    public synchronized Transitions updateStates(List<MoteReading> readings) {
        Set<String> turnedOn = new LinkedHashSet<>();
        Set<String> turnedOff = new LinkedHashSet<>();
        for (MoteReading reading : readings) {
            MoteState state = findState(reading.getMoteId());
            if (state == null) {
                states.add(new MoteState(reading, LightState.UNKNOWN));
            } else {
                MoteReading previousReading = state.getReading();
                if (lightDetector.isComparable(previousReading, reading)) {
                    if (lightDetector.isRise(previousReading, reading)) {
                        state.lightState = LightState.ON;
                        turnedOn.add(reading.getMoteId());
                    } else if (lightDetector.isDrop(previousReading, reading)) {
                        state.lightState = LightState.OFF;
                        turnedOff.add(reading.getMoteId());
                    }
                }
                state.reading = reading;
            }
        }
        return new Transitions(turnedOn, turnedOff);
    }

    private MoteState findState(String moteId) {
        for (MoteState state : states) {
            if (state.getReading().getMoteId().equals(moteId)) {
                return state;
            }
        }
        return null;
    }
}
