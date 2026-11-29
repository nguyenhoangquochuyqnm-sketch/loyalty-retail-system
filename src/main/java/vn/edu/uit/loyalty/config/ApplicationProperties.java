package vn.edu.uit.loyalty.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.web.cors.CorsConfiguration;

/**
 * Properties specific to Loyalty System, configured via {@code application.yml}.
 */
@Getter
@ConfigurationProperties(prefix = "application", ignoreUnknownFields = false)
public class ApplicationProperties {

    private final ClientApp clientApp = new ClientApp();
    private final Mail mail = new Mail();
    private final ApiDocs apiDocs = new ApiDocs();
    private final Http http = new Http();
    private final Cache cache = new Cache();
    private final Security security = new Security();
    private final CorsConfiguration cors = new CorsConfiguration();

    @Getter
    @Setter
    public static class ClientApp {

        private String name = "loyaltySystemApp";
    }

    @Getter
    @Setter
    public static class Mail {

        private String from = "loyaltySystem@localhost";
    }

    @Getter
    @Setter
    public static class ApiDocs {

        private String title = "Loyalty System API";
        private String description = "Loyalty System API documentation";
        private String version = "0.0.1";
        private String license = "unlicensed";
    }

    @Getter
    public static class Http {

        private final Cache cache = new Cache();

        @Getter
        @Setter
        public static class Cache {

            private int timeToLiveInDays = 1461;
        }
    }

    @Getter
    public static class Cache {

        private final Redis redis = new Redis();

        @Getter
        @Setter
        public static class Redis {

            private String[] server = { "redis://localhost:6379" };
            private int expiration = 3600;
            private boolean cluster = false;
            private int connectionPoolSize = 64;
            private int connectionMinimumIdleSize = 24;
            private int subscriptionConnectionPoolSize = 50;
            private int timeout = 10000;
            private int connectTimeout = 10000;
            private int retryAttempts = 3;
            private boolean keepAlive = true;
        }
    }

    @Getter
    @Setter
    public static class Security {

        private String contentSecurityPolicy =
            "default-src 'self'; frame-src 'self' data:; script-src 'self' 'unsafe-inline' 'unsafe-eval' https://storage.googleapis.com; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self' data:";
        private final Jwt jwt = new Jwt();

        @Getter
        @Setter
        public static class Jwt {

            private String base64Secret;
            private long tokenValidityInSeconds = 86400L;
        }
    }
}
