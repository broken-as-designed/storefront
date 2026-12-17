package com.storefront.config;

import com.storefront.model.Store;
import com.storefront.repository.StoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner initDatabase(StoreRepository storeRepository,
            com.storefront.repository.AppUserRepository userRepository,
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        return args -> {
            if (storeRepository.findFirstByType(Store.StoreType.MASTER).isEmpty()) {
                Store masterStore = new Store("Master Store", Store.StoreType.MASTER, null);
                storeRepository.save(masterStore);
            }

            String adminUsername = System.getenv("STOREFRONT_ADMIN_USERNAME");
            if (adminUsername == null || adminUsername.isBlank()) {
                adminUsername = "superadmin";
            }

            String adminPassword = System.getenv("STOREFRONT_ADMIN_PASSWORD");
            boolean usingDefaultPassword = false;
            if (adminPassword == null || adminPassword.isBlank()) {
                adminPassword = "password";
                usingDefaultPassword = true;
            }

            if (userRepository.findByUsername(adminUsername).isEmpty()) {
                if (usingDefaultPassword) {
                    logger.warn("Seeding default admin account '{}' with fallback dev password. Set STOREFRONT_ADMIN_PASSWORD in production.", adminUsername);
                }
                com.storefront.model.AppUser admin = new com.storefront.model.AppUser(adminUsername,
                        passwordEncoder.encode(adminPassword), com.storefront.model.Role.SUPER_ADMIN);
                userRepository.save(admin);
            }
        };
    }
}
