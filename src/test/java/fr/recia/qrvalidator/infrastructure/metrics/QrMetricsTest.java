package fr.recia.qrvalidator.infrastructure.metrics;

import static org.junit.jupiter.api.Assertions.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class QrMetricsTest {

    @Test
    void compteursIncrementesParResultat() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        QrMetrics metrics = new QrMetrics(registry);

        metrics.generateSuccess();
        metrics.generateRejected("unauthorized");
        metrics.generateRejected("ip_forbidden");

        assertEquals(1.0, registry.get("qrv_generate_total").tags("result", "success").counter().count());
        assertEquals(1.0, registry.get("qrv_generate_total").tags("result", "unauthorized").counter().count());
        assertEquals(1.0, registry.get("qrv_generate_total").tags("result", "ip_forbidden").counter().count());
    }
}
