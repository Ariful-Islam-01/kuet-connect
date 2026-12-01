package com.kuet.kuet_connect.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // 1. Public endpoints accessible by unauthenticated Guests
                .requestMatchers(
                    "/",
                    "/home",
                    "/login",
                    "/register/**",
                    "/alumni/directory/**",
                    "/alumni/profile/view/**",
                    "/api/alumni",
                    "/api/alumni/{id}",
                    "/api/alumni/departments",
                    "/access-denied",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/webjars/**"
                ).permitAll()

                // 1b. Protected job & application routes (must precede public /jobs/{id} and /api/jobs/{id})
                .requestMatchers("/jobs/new", "/jobs/my-posts", "/api/jobs/my-posts").hasRole("ALUMNI")
                .requestMatchers("/jobs/*/edit").hasAnyRole("ALUMNI", "ADMIN")
                .requestMatchers("/jobs/*/apply", "/applications/my", "/api/applications/my").hasRole("STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/jobs/*/applications").hasRole("STUDENT")
                .requestMatchers(HttpMethod.GET, "/jobs/*/applications", "/api/jobs/*/applications").hasAnyRole("ALUMNI", "ADMIN")

                // 1c. Public guest job browsing
                .requestMatchers(HttpMethod.GET, "/jobs", "/jobs/{id}", "/api/jobs", "/api/jobs/{id}").permitAll()

                // 2. Student-authorized endpoints
                .requestMatchers("/student/**").hasRole("STUDENT")

                // 3. Alumni-authorized endpoints (Protected alumni features restricted to verified alumni via method security)
                .requestMatchers(
                    "/alumni/profile",
                    "/alumni/profile/edit",
                    "/alumni/verify/**",
                    "/alumni/exclusive/**",
                    "/api/alumni/verification-status"
                ).hasRole("ALUMNI")

                // 4. Admin-authorized endpoints
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // 5. Authenticated profile endpoints
                .requestMatchers("/profile/**").authenticated()

                // 6. Any other request requires authentication
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/access-denied")
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );

        return http.build();
    }
}
