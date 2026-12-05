package com.realestate.backend.config;

import com.realestate.backend.repository.UserRepository;
import com.realestate.backend.security.JwtAuthenticationFilter;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return username -> userRepository.findByEmail(username)
                .map(user -> org.springframework.security.core.userdetails.User.builder()
                        .username(user.getEmail())
                        .password(user.getPassword())
                        .roles(user.getRole() != null ? user.getRole().name() : "CLIENT")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé avec l'email : " + username));
    }

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"error\": \"Unauthorized\", \"message\": \"" + authException.getMessage() + "\"}");
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error", "/error/**").permitAll()
                        .requestMatchers("/api/auth/google/password/**").authenticated()
                        .requestMatchers("/api/auth/google/email/**").authenticated()
                        .requestMatchers("/api/auth", "/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/residences/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/support/**").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers(HttpMethod.GET, "/api/public/profiles", "/api/public/profiles/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/public/profiles/me/images/**").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers(HttpMethod.PUT, "/api/public/profiles/me/bio").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers("/api/owner/**").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers(HttpMethod.DELETE, "/api/properties/*/hard").denyAll()
                        .requestMatchers(HttpMethod.PATCH, "/api/properties/*/toggle-availability", "/api/residences/*/toggle-availability").denyAll()
                        .requestMatchers("/api/favorites", "/api/favorites/**").hasRole("CLIENT")
                        .requestMatchers("/api/properties", "/api/properties/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/residences/all").hasRole("ADMIN")
                        .requestMatchers("/api/residences", "/api/residences/**").permitAll()
                        .requestMatchers("/api/files", "/api/files/**", "/files/**").permitAll()
                        .requestMatchers("/uploads", "/uploads/**").permitAll()
                        .requestMatchers("/api/uploads", "/api/uploads/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/bookings").authenticated()
                        .requestMatchers("/api/bookings", "/api/bookings/**").permitAll()
                        .requestMatchers("/api/availabilities", "/api/availabilities/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/reviews").hasRole("CLIENT")
                        .requestMatchers("/api/reviews", "/api/reviews/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/notifications", "/api/notifications/**").hasRole("ADMIN")
                        .requestMatchers("/api/notifications", "/api/notifications/**").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/users/*/password").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/users/*/profile").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/users/*/identity-documents").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/users/me/deactivate").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers(HttpMethod.POST, "/api/users/me/reactivate").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers(HttpMethod.POST, "/api/users/me/delete-account").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers(HttpMethod.PUT, "/api/users/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/users").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/users/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/reports").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.POST, "/api/reports/user").hasAnyRole("CLIENT", "PROFESSIONAL")
                        .requestMatchers("/api/reports", "/api/reports/**").hasRole("ADMIN")
                        .requestMatchers("/api/users", "/api/users/**").permitAll()
                        .anyRequest().authenticated()
                );

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}

