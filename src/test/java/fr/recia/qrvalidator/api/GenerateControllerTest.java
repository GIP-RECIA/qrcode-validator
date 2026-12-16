package fr.recia.qrvalidator.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.recia.qrvalidator.domain.model.Uid;
import fr.recia.qrvalidator.domain.port.in.GenerateTokenUseCase;
import fr.recia.qrvalidator.infrastructure.config.QrvProperties;
import fr.recia.qrvalidator.infrastructure.metrics.QrMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Base64;

class GenerateControllerTest {

    private GenerateTokenUseCase useCase;
    private QrMetrics metrics;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        useCase = mock(GenerateTokenUseCase.class);
        metrics = new QrMetrics(new SimpleMeterRegistry());
        QrvProperties props = new QrvProperties();
        props.getAuth().setClientId("mce-client");
        props.getAuth().setSecret("s3cret");
        mvc = MockMvcBuilders.standaloneSetup(new GenerateController(useCase, metrics))
                .addFilters(new BasicAuthFilter(props, metrics))
                .build();
    }

    private String auth() {
        return "Basic " + Base64.getEncoder().encodeToString("mce-client:s3cret".getBytes());
    }

    private String auth(String secret) {
        return "Basic " + Base64.getEncoder().encodeToString(("mce-client:" + secret).getBytes());
    }

    private MockMvc mvcWith(QrvProperties props) {
        return MockMvcBuilders.standaloneSetup(new GenerateController(useCase, metrics))
                .addFilters(new BasicAuthFilter(props, metrics))
                .build();
    }

    private QrvProperties props() {
        QrvProperties p = new QrvProperties();
        p.getAuth().setClientId("mce-client");
        p.getAuth().setSecret("s3cret");
        return p;
    }

    @Test
    void sansHeaderAuthRenvoie401() throws Exception {
        mvc.perform(post("/api/generate").contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(useCase);
    }

    @Test
    void mauvaisSecretRenvoie401() throws Exception {
        String bad = "Basic " + Base64.getEncoder().encodeToString("mce-client:wrong".getBytes());
        mvc.perform(post("/api/generate").header("Authorization", bad)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(useCase);
    }

    @Test
    void uidManquantRenvoie400Contractuel() throws Exception {
        mvc.perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"))
                .andExpect(jsonPath("$.message").value("uid manquant"));
        verifyNoInteractions(useCase);
    }

    @Test
    void uidVideRenvoie400() throws Exception {
        mvc.perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
    }

    @Test
    void jsonMalformedRenvoie400InvalidRequest() throws Exception {
        mvc.perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_request"));
        verifyNoInteractions(useCase);
    }

    @Test
    void ipNonAutoriseeRenvoie403SansAuth() throws Exception {
        QrvProperties p = props();
        p.getAuth().setAllowedIps(java.util.List.of("10.0.0.1"));
        // MockMvc remoteAddr par defaut = 127.0.0.1, hors whitelist.
        mvcWith(p).perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(useCase);
    }

    @Test
    void ipAutoriseeQuandRemoteAddrDansWhitelist() throws Exception {
        QrvProperties p = props();
        p.getAuth().setAllowedIps(java.util.List.of("127.0.0.1"));
        when(useCase.execute(any(Uid.class)))
                .thenReturn(new GenerateTokenUseCase.GeneratedToken("a".repeat(64), "A1B2", 120));
        // MockMvc remoteAddr par defaut = 127.0.0.1
        mvcWith(p).perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void ipAutoriseeParCidrIpv4() throws Exception {
        QrvProperties p = props();
        p.getAuth().setAllowedIps(java.util.List.of("127.0.0.0/8"));
        when(useCase.execute(any(Uid.class)))
                .thenReturn(new GenerateTokenUseCase.GeneratedToken("a".repeat(64), "A1B2", 120));
        mvcWith(p).perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void ipHorsCidrRenvoie403() throws Exception {
        QrvProperties p = props();
        p.getAuth().setAllowedIps(java.util.List.of("10.0.0.0/8"));
        // MockMvc remoteAddr = 127.0.0.1, hors CIDR 10.0.0.0/8
        mvcWith(p).perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void xForwardedForNimposePasLAutorisation() throws Exception {
        QrvProperties p = props();
        p.getAuth().setAllowedIps(java.util.List.of("10.0.0.1"));
        // XFF spoofe ne doit pas suffire : seule remoteAddr compte.
        mvcWith(p).perform(post("/api/generate").header("Authorization", auth())
                        .header("X-Forwarded-For", "10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(useCase);
    }

    @Test
    void ancienSecretAcceptePendantRotation() throws Exception {
        QrvProperties p = props();
        p.getAuth().setPreviousSecret("ancien-s3cret");
        when(useCase.execute(any(Uid.class)))
                .thenReturn(new GenerateTokenUseCase.GeneratedToken("a".repeat(64), "A1B2", 120));
        mvcWith(p).perform(post("/api/generate").header("Authorization", auth("ancien-s3cret"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void casNominalRenvoieTokenCodeExpiresIn() throws Exception {
        when(useCase.execute(any(Uid.class)))
                .thenReturn(new GenerateTokenUseCase.GeneratedToken("a".repeat(64), "A1B2", 120));
        mvc.perform(post("/api/generate").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"jdupont\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("a".repeat(64)))
                .andExpect(jsonPath("$.code").value("A1B2"))
                .andExpect(jsonPath("$.expiresIn").value(120));
    }
}
