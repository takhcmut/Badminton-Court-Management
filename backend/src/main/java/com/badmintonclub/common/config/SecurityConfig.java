package com.badmintonclub.common.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.badmintonclub.common.security.JwtAuthenticationFilter;
import com.badmintonclub.modules.auth.application.CustomUserDetailsService;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService customUserDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/bookings/test-email").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/payments/vnpay/return").permitAll()
                // Court owner/admin/staff/private APIs
                .requestMatchers(HttpMethod.POST, "/api/courts").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.PUT, "/api/courts/*").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.DELETE, "/api/courts/*").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.PUT, "/api/courts/*/pricing").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.GET, "/api/courts/owner/*").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.GET, "/api/courts/my").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.GET, "/api/courts/my/dashboard-summary").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.GET, "/api/courts/my/*").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.GET, "/api/courts/my/*/availability").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.GET, "/api/courts/my-managed-court")
                .hasAnyRole("ADMIN", "STAFF")
                // Maintenance / court issue report APIs
                .requestMatchers(HttpMethod.POST, "/api/court-issue-reports").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/court-issue-reports/owner").hasAnyRole("ADMIN", "OWNER")
                .requestMatchers(HttpMethod.PATCH, "/api/court-issue-reports/*/status").hasAnyRole("ADMIN", "OWNER")
                // Club APIs
                .requestMatchers(HttpMethod.GET, "/api/clubs/my").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/clubs/*/management").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/clubs").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/clubs/*").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/clubs/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/clubs/*/join-requests").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/clubs/*/join-requests/*/approve").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/clubs/*/join-requests/*/reject").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/clubs/*/members").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/clubs/invitations/*/accept").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/clubs/invitations/*/decline").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/clubs/*/members/*/role").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/clubs/*/members/*").authenticated()
                // Booking APIs
                .requestMatchers(HttpMethod.POST, "/api/bookings").hasAnyRole(
                "ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"
        )
                .requestMatchers(HttpMethod.GET, "/api/booking-items/find-player")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.GET, "/api/booking-items/*/session")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.PATCH, "/api/booking-items/*/player-config")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/*/publish")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/*/unpublish")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/*/invites")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/*/join-requests")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/participations/*/confirm")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/participations/*/reject")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/participations/*/cancel")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/participations/*/self-reject")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-items/participations/*/self-cancel")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.GET, "/api/booking-items/courts/*")
                .hasAnyRole("ADMIN", "OWNER", "STAFF")
                .requestMatchers(HttpMethod.PATCH, "/api/booking-items/*/status")
                .hasAnyRole("ADMIN", "STAFF")
                .requestMatchers(HttpMethod.POST, "/api/payments/participations/*/share/create")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-orders/*/invites")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                .requestMatchers(HttpMethod.POST, "/api/booking-orders/invites/*/review")
                .hasAnyRole("ADMIN", "STAFF")
                .requestMatchers(HttpMethod.POST, "/api/booking-orders/invites/*/cancel")
                .hasAnyRole("ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER")
                // Review, loyalty, and event notification APIs
                .requestMatchers(HttpMethod.GET, "/api/courts/*/reviews").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/bookings/*/reviews").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/bookings/*/reviews/eligibility").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/booking-items/*/reviews").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/reviews/*/replies").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/reviews/*/helpful").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/reviews/*/helpful").authenticated()
                .requestMatchers("/api/owner/reviews/**").hasAnyRole("ADMIN", "OWNER", "STAFF")
                .requestMatchers(HttpMethod.GET, "/api/users/me/membership").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/users/me/xp-activities").authenticated()
                .requestMatchers("/api/events/*/notification-subscription").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/uploads/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/uploads").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/notifications").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/notifications/mark-all-read").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/notifications/*/read").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/administrative-divisions").permitAll()
                // Public / player court APIs
                .requestMatchers(HttpMethod.GET, "/api/clubs").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/clubs/filter-options").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/clubs/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/courts").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/courts/filter-options").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/courts/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/courts/*/availability").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/courts/*/pricing").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/dashboard").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/events").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/events/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/events").hasAnyRole("ADMIN", "CLUB_LEADER")
                .requestMatchers(HttpMethod.PUT, "/api/events/*").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/api/events/*/cancel").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/events/*/join").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/events/*/registrations/cancel").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/events/*/participants/*").authenticated()
                .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("*"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
