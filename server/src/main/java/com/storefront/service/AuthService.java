package com.storefront.service;

import com.storefront.model.AppUser;
import com.storefront.model.Role;
import com.storefront.repository.AppUserRepository;
import com.storefront.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final com.storefront.repository.StoreRepository storeRepository;

    public AuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder,
            JwtTokenProvider tokenProvider,
            com.storefront.repository.StoreRepository storeRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.storeRepository = storeRepository;
    }

    public AppUser register(String username, String password, Role role) {
        return register(username, password, role, null);
    }

    public AppUser register(String username, String password, Role role, Long storeId) {
        String encodedPassword = passwordEncoder.encode(password);
        AppUser user = new AppUser(username, encodedPassword, role);

        if (storeId != null) {
            storeRepository.findById(storeId).ifPresent(store -> {
                user.addStore(store);
            });
        }
        return userRepository.save(user);
    }

    public java.util.List<AppUser> getAllUsers() {
        return (java.util.List<AppUser>) userRepository.findAll();
    }

    public Optional<AppUser> login(String username, String password) {
        Optional<AppUser> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            logger.debug("Authentication failed: user not found");
            return Optional.empty();
        }

        AppUser user = userOpt.get();
        boolean matches = passwordEncoder.matches(password, user.getPasswordHash());
        if (!matches) {
            logger.debug("Authentication failed: invalid credentials");
        }

        return matches ? Optional.of(user) : Optional.empty();
    }

    public String generateToken(AppUser user) {
        return tokenProvider.generateToken(user.getUsername(), user.getRole().name(), user.getId());
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    public AppUser getUserById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
    }

    public AppUser updateUser(Long id, com.storefront.dto.UserUpdateDTO updateData) {
        AppUser user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        if (updateData.getPassword() != null && !updateData.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(updateData.getPassword()));
        }

        if (updateData.getStoreIds() != null) {
            java.util.Set<com.storefront.model.Store> newStores = new java.util.HashSet<>();
            for (Long storeId : updateData.getStoreIds()) {
                storeRepository.findById(storeId).ifPresent(newStores::add);
            }
            user.setStores(newStores);
        }

        return userRepository.save(user);
    }
}
