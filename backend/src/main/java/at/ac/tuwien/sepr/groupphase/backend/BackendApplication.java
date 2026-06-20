package at.ac.tuwien.sepr.groupphase.backend;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
public class BackendApplication {

    private static final Logger log = LoggerFactory.getLogger(BackendApplication.class);

    public static void main(String[] args) {
        log.trace("main()");
        SpringApplication.run(BackendApplication.class, args);
    }

    static {
        // Ensure .env is loaded into System properties even when tests start the context
        loadDotenvToSystemProperties();
    }

    private static void loadDotenvToSystemProperties() {
        java.nio.file.Path[] candidates = new java.nio.file.Path[] {
            java.nio.file.Paths.get(".env"),
            java.nio.file.Paths.get("backend", ".env"),
            java.nio.file.Paths.get(System.getProperty("user.dir"), "backend", ".env")
        };

        for (java.nio.file.Path p : candidates) {
            if (p != null && java.nio.file.Files.exists(p) && java.nio.file.Files.isRegularFile(p)) {
                try (java.io.BufferedReader br = java.nio.file.Files.newBufferedReader(p)) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) {
                            continue;
                        }
                        int idx = line.indexOf('=');
                        if (idx <= 0) {
                            continue;
                        }
                        String key = line.substring(0, idx).trim();
                        String value = line.substring(idx + 1).trim();
                        if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                            value = value.substring(1, value.length() - 1);
                        }
                        // Only set if not already provided as system property
                        if (System.getProperty(key) == null) {
                            System.setProperty(key, value);
                        }
                    }
                } catch (java.io.IOException e) {
                    log.warn("Failed to read .env file {}", p, e);
                }
                break;
            }
        }
    }


    @PostConstruct
    public void init() {
        log.trace("init()");
        Locale.setDefault(Locale.ENGLISH);
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Vienna"));
    }

}
