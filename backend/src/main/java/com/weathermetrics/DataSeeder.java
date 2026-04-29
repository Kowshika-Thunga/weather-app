package com.weathermetrics;

import com.weathermetrics.model.SensorMetric;
import com.weathermetrics.repository.SensorMetricRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final SensorMetricRepository repository;
    private final Random random = new Random(42);

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        log.info("Seeding sample weather data...");

        String[] sensors = {"sensor-1", "sensor-2", "sensor-3"};
        String[] metrics = {"temperature", "humidity", "wind_speed", "pressure"};

        // Base values per sensor (slightly different locations)
        double[][] bases = {
            {18.0, 65.0, 12.0, 1013.0},  // sensor-1
            {21.0, 55.0,  8.0, 1010.0},  // sensor-2
            {15.0, 72.0, 18.0, 1016.0},  // sensor-3
        };

        List<SensorMetric> records = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        // Generate 30 days of hourly readings (every 3 hours)
        for (int dayOffset = 30; dayOffset >= 0; dayOffset--) {
            for (int hour = 0; hour < 24; hour += 3) {
                LocalDateTime ts = now.minusDays(dayOffset).withHour(hour).withMinute(0).withSecond(0);

                for (int s = 0; s < sensors.length; s++) {
                    for (int m = 0; m < metrics.length; m++) {
                        double base = bases[s][m];
                        double noise = (random.nextDouble() - 0.5) * base * 0.15;
                        double value = Math.round((base + noise) * 100.0) / 100.0;

                        records.add(SensorMetric.builder()
                            .sensorId(sensors[s])
                            .metricName(metrics[m])
                            .value(value)
                            .timestamp(ts)
                            .build());
                    }
                }
            }
        }

        repository.saveAll(records);
        log.info("Seeded {} weather metric records across {} sensors and {} metrics",
            records.size(), sensors.length, metrics.length);
    }
}
