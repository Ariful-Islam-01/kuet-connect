package com.kuet.kuet_connect.security;

import com.kuet.kuet_connect.entity.AlumniProfile;
import com.kuet.kuet_connect.entity.User;
import com.kuet.kuet_connect.repository.AlumniProfileRepository;
import com.kuet.kuet_connect.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("securityUtils")
public class SecurityUtils {

    private final UserRepository userRepository;
    private final AlumniProfileRepository alumniProfileRepository;

    public SecurityUtils(UserRepository userRepository, AlumniProfileRepository alumniProfileRepository) {
        this.userRepository = userRepository;
        this.alumniProfileRepository = alumniProfileRepository;
    }

    public Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    public Optional<CustomUserDetails> getCurrentUserDetails() {
        Authentication auth = getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails userDetails) {
            return Optional.of(userDetails);
        }
        return Optional.empty();
    }

    public Optional<Long> getCurrentUserId() {
        return getCurrentUserDetails().map(CustomUserDetails::getId);
    }

    public Optional<User> getCurrentUser() {
        return getCurrentUserId().flatMap(userRepository::findById);
    }

    public boolean isCurrentAlumniVerified() {
        return getCurrentUserId()
                .flatMap(alumniProfileRepository::findByUserId)
                .map(AlumniProfile::isVerified)
                .orElse(false);
    }

    public boolean hasRole(String roleName) {
        Authentication auth = getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        String formattedRole = roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(formattedRole));
    }
}
