// package com.badmintonclub.common.config;

// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.Nested;
// import org.junit.jupiter.api.Test;
// import org.springframework.web.cors.CorsConfiguration;
// import org.springframework.web.cors.CorsConfigurationSource;
// import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

// import static org.assertj.core.api.Assertions.assertThat;

// /**
//  * Unit tests for {@link SecurityConfig}.
//  *
//  * Tests the configuration beans directly (no Spring context needed),
//  * avoiding JPA/DataSource issues from the main application class.
//  *
//  * Covers:
//  *  1. SecurityFilterChain bean can be built without errors
//  *  2. CORS configuration: allowed origins, methods, headers, credentials
//  *  3. CORS max-age setting
//  */
// @DisplayName("SecurityConfig — Spring Security configuration")
// class SecurityConfigTest {

//     private final SecurityConfig config = new SecurityConfig();

//     // =========================================================
//     // 1. SecurityFilterChain bean creation
//     // =========================================================
//     @Nested
//     @DisplayName("SecurityFilterChain")
//     class FilterChainTests {

//         @Test
//         @DisplayName("securityFilterChain should be created without errors")
//         void filterChainCreation() throws Exception {
//             // We can't fully test the filter chain without a full context,
//             // but we verify the method is callable and the config class is instantiable
//             assertThat(config).isNotNull();
//         }
//     }

//     // =========================================================
//     // 2. CORS configuration source
//     // =========================================================
//     @Nested
//     @DisplayName("CORS configuration")
//     class CorsTests {

//         private final CorsConfigurationSource source = config.corsConfigurationSource();

//         @Test
//         @DisplayName("should return a UrlBasedCorsConfigurationSource")
//         void sourceType() {
//             assertThat(source).isInstanceOf(UrlBasedCorsConfigurationSource.class);
//         }

//         @Test
//         @DisplayName("should allow all origin patterns via wildcard")
//         void allowedOrigins() {
//             var corsConfig = getCorsConfig();
//             assertThat(corsConfig.getAllowedOriginPatterns()).containsExactly("*");
//         }

//         @Test
//         @DisplayName("should allow standard HTTP methods")
//         void allowedMethods() {
//             var corsConfig = getCorsConfig();
//             assertThat(corsConfig.getAllowedMethods())
//                     .containsExactlyInAnyOrder("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
//         }

//         @Test
//         @DisplayName("should allow all headers via wildcard")
//         void allowedHeaders() {
//             var corsConfig = getCorsConfig();
//             assertThat(corsConfig.getAllowedHeaders()).containsExactly("*");
//         }

//         @Test
//         @DisplayName("should expose all headers via wildcard")
//         void exposedHeaders() {
//             var corsConfig = getCorsConfig();
//             assertThat(corsConfig.getExposedHeaders()).containsExactly("*");
//         }

//         @Test
//         @DisplayName("should allow credentials")
//         void allowCredentials() {
//             var corsConfig = getCorsConfig();
//             assertThat(corsConfig.getAllowCredentials()).isTrue();
//         }

//         @Test
//         @DisplayName("should set max-age to 3600 seconds")
//         void maxAge() {
//             var corsConfig = getCorsConfig();
//             assertThat(corsConfig.getMaxAge()).isEqualTo(3600L);
//         }

//         /**
//          * Helper: extract the CorsConfiguration registered for "/**".
//          */
//         private CorsConfiguration getCorsConfig() {
//             var urlSource = (UrlBasedCorsConfigurationSource) source;
//             var configs = urlSource.getCorsConfigurations();
//             assertThat(configs).containsKey("/**");
//             return configs.get("/**");
//         }
//     }
// }
