package com.denmentor.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String env = "development";
    private Cors cors = new Cors();
    private Jwt jwt = new Jwt();
    private Storage storage = new Storage();
    private Razorpay razorpay = new Razorpay();
    private Fcm fcm = new Fcm();
    private Bootstrap bootstrap = new Bootstrap();

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://localhost:5174");
    }

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long accessExpirationMs = 900_000L;
        private long refreshExpirationMs = 604_800_000L;
    }

    @Getter
    @Setter
    public static class Storage {
        private String provider = "local";
        private String localPath = "./storage/private-medical-vault";
    }

    @Getter
    @Setter
    public static class Razorpay {
        private String keyId = "";
        private String keySecret = "";
        private String webhookSecret = "";

        public boolean isLiveConfigured() {
            return keyId != null && !keyId.isBlank() && keySecret != null && !keySecret.isBlank();
        }
    }

    @Getter
    @Setter
    public static class Fcm {
        private String serviceAccountPath = "";
    }

    @Getter
    @Setter
    public static class Bootstrap {
        private String superAdminEmail;
        private String superAdminPassword;
        private String superAdminName = "Den Mentor Owner";
    }
}

