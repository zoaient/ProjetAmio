package eu.telecomnancy.amio.lightwatch.service;

import android.content.Context;
import android.os.Looper;

import eu.telecomnancy.amio.lightwatch.data.FakeSensorDataSource;
import eu.telecomnancy.amio.lightwatch.data.IotLabSensorDataSource;
import eu.telecomnancy.amio.lightwatch.data.SensorDataSource;
import eu.telecomnancy.amio.lightwatch.detection.MoteStateStore;
import eu.telecomnancy.amio.lightwatch.model.MoteReading;
import eu.telecomnancy.amio.lightwatch.settings.Settings;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class MonitoringEngine {

    public static final class MonitoringResult {
        private final List<MoteReading> readings;
        private final MoteStateStore.Transitions transitions;

        private MonitoringResult(List<MoteReading> readings,
                                 MoteStateStore.Transitions transitions) {
            this.readings = Collections.unmodifiableList(new ArrayList<>(readings));
            this.transitions = transitions;
        }

        public List<MoteReading> getReadings() {
            return readings;
        }

        public MoteStateStore.Transitions getTransitions() {
            return transitions;
        }
    }

    private static volatile MonitoringEngine instance;

    private final Context applicationContext;
    private final SensorDataSource dataSource;
    private final MoteStateStore stateStore;
    private List<MoteReading> latestReadings = Collections.emptyList();

    private MonitoringEngine(Context context) {
        applicationContext = context.getApplicationContext();
        dataSource = new IotLabSensorDataSource();
        stateStore = new MoteStateStore(new Settings(applicationContext));
    }

    public static MonitoringEngine getInstance(Context context) {
        Objects.requireNonNull(context, "context");
        MonitoringEngine current = instance;
        if (current == null) {
            synchronized (MonitoringEngine.class) {
                current = instance;
                if (current == null) {
                    current = new MonitoringEngine(context);
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Fetches readings and updates the shared detection state.
     *
     * <p>This method performs blocking I/O and must only be called from a
     * background thread.</p>
     */
    public synchronized List<MoteReading> fetchLatest() throws IOException {
        return monitor().getReadings();
    }

    /**
     * Fetches readings, updates the shared detection state, and returns detected transitions.
     * Must only be called from a background thread because fetching may block.
     */
    public synchronized MonitoringResult monitor() throws IOException {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw new IllegalStateException("Sensor readings must not run on the main thread");
        }

        List<MoteReading> readings = dataSource.fetchLatest();
        MoteStateStore.Transitions transitions = stateStore.updateStates(readings);
        MonitoringResult result = new MonitoringResult(readings, transitions);
        latestReadings = result.getReadings();
        return result;
    }

    public synchronized List<MoteReading> getLatestReadings() {
        return latestReadings;
    }

    public MoteStateStore getStateStore() {
        return stateStore;
    }
}
