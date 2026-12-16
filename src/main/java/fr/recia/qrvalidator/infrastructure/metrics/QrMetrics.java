package fr.recia.qrvalidator.infrastructure.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/** Compteurs metier QRV — tags a faible cardinalite (raisons bornees). */
@Component
public class QrMetrics {

    private final MeterRegistry registry;

    public QrMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void generateSuccess() {
        inc("qrv_generate_total", "success");
    }

    public void generateRejected(String reason) {
        inc("qrv_generate_total", reason);
    }

    private void inc(String name, String result) {
        registry.counter(name, "result", result).increment();
    }
}
