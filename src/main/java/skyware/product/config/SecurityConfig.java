package skyware.product.config;




import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import skyware.product.config.ratelimit.middleware.RateLimitFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    // Remove UserDetailsService dependency - not needed!

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, CustomAccessDeniedHandler customAccessDeniedHandler) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .addFilterBefore(new RateLimitFilter(), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(
                                "/skyware/api/superadmin/login",
                                "/skyware/api/superadmin/forgot-password",
                                "/skyware/api/superadmin/reset-password",
                                "/skyware/api/company/login",
                                "/skyware/api/company/register",
                                "/skyware/api/company/verify-otp",
                                "/skyware/api/company/activate",
                                "/skyware/api/company/send-activation-email",
                                "/skyware/api/organaisation/login",
                                "/skyware/api/organaisation/register",
                                "/skyware/api/organaisation/verify-otp",
                                "/skyware/api/organaisation/activate",
                                "/skyware/api/organaisation/send-activation-email",
                                "/skyware/api/teacher/login",
                                "/skyware/api/teacher/register",
                                "/skyware/api/teacher/verify-otp",
                                "/skyware/api/student/login",
                                "/skyware/api/student/register",
                                "/skyware/api/student/verify-otp",
                                "/skyware/api/student/resend-otp"
                        ).permitAll()
                        .requestMatchers(
                                "/skyware/api/teacher/company",
                                "/skyware/api/teacher/company/list",
                                "/skyware/api/teacher/company/all",
                                "/skyware/api/teacher/company/teacher/**",
                                "/skyware/api/teacher-company",
                                "/skyware/api/teacher-company/list",
                                "/skyware/api/teacher-company/all",
                                "/skyware/api/teacher-company/teacher/**"
                        ).hasAnyRole("SUPERADMIN", "ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/skyware/api/teacher/company/count",
                                "/skyware/api/teacher/company/total",
                                "/skyware/api/teacher/company/teachers/count",
                                "/skyware/api/teacher/company/teachers/total",
                                "/skyware/api/teacher/company/my-teachers/count",
                                "/skyware/api/teacher/company/active/count",
                                "/skyware/api/teacher/company/inactive/count",
                                "/skyware/api/teacher/company/teachers/active/count",
                                "/skyware/api/teacher/company/teachers/inactive/count",
                                "/skyware/api/teacher/company/active",
                                "/skyware/api/teacher/company/active-list",
                                "/skyware/api/teacher/company/inactive",
                                "/skyware/api/teacher/company/inactive-list",
                                "/skyware/api/teacher/company/teachers/active",
                                "/skyware/api/teacher/company/teachers/active-list",
                                "/skyware/api/teacher/company/teachers/inactive",
                                "/skyware/api/teacher/company/teachers/inactive-list",
                                "/skyware/api/teacher-company/count",
                                "/skyware/api/teacher-company/total",
                                "/skyware/api/teacher-company/teachers/count",
                                "/skyware/api/teacher-company/teachers/total",
                                "/skyware/api/teacher-company/my-teachers/count",
                                "/skyware/api/teacher-company/active/count",
                                "/skyware/api/teacher-company/inactive/count",
                                "/skyware/api/teacher-company/teachers/active/count",
                                "/skyware/api/teacher-company/teachers/inactive/count",
                                "/skyware/api/teacher-company/active",
                                "/skyware/api/teacher-company/active-list",
                                "/skyware/api/teacher-company/inactive",
                                "/skyware/api/teacher-company/inactive-list",
                                "/skyware/api/teacher-company/teachers/active",
                                "/skyware/api/teacher-company/teachers/active-list",
                                "/skyware/api/teacher-company/teachers/inactive",
                                "/skyware/api/teacher-company/teachers/inactive-list"
                        ).hasRole("COMPANY")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/skyware/api/teacher/company/teachers",
                                "/skyware/api/teacher/company/my-teachers",
                                "/skyware/api/teacher/company/company/*",
                                "/skyware/api/teacher/company/*",
                                "/skyware/api/teacher-company/teachers",
                                "/skyware/api/teacher-company/my-teachers",
                                "/skyware/api/teacher-company/company/*",
                                "/skyware/api/teacher-company/*"
                        ).hasAnyRole("SUPERADMIN", "ADMIN", "COMPANY")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/skyware/api/organaisation/sidebar",
                                "/skyware/api/organaisation/sidebar/list",
                                "/skyware/api/organaisation/sidebar/all",
                                "/skyware/api/company/sidebar",
                                "/skyware/api/company/sidebar/list",
                                "/skyware/api/company/sidebar/all",
                                "/skyware/api/sidebar-org",
                                "/skyware/api/sidebar-org/list",
                                "/skyware/api/sidebar-org/all"
                        ).hasAnyRole("COMPANY", "SUPERADMIN", "ADMIN")
                        .requestMatchers(
                                "/skyware/api/organaisation/sidebar/add",
                                "/skyware/api/company/sidebar/add",
                                "/skyware/api/sidebar-org/add"
                        ).hasAnyRole("SUPERADMIN", "ADMIN")
                        .requestMatchers(
                                "/skyware/api/company/list",
                                "/skyware/api/company/all",
                                "/skyware/api/company",
                                "/skyware/api/company/count",
                                "/skyware/api/company/total",
                                "/skyware/api/company/add",
                                "/skyware/api/company/create",
                                "/skyware/api/company/update",
                                "/skyware/api/company/update/**",
                                "/skyware/api/company/delete",
                                "/skyware/api/company/delete/**",
                                "/skyware/api/company/details/**",
                                "/skyware/api/company/get/**",
                                "/skyware/api/student/list",
                                "/skyware/api/student/all",
                                "/skyware/api/student",
                                "/skyware/api/student/active",
                                "/skyware/api/student/active-list",
                                "/skyware/api/student/inactive",
                                "/skyware/api/student/inactive-list",
                                "/skyware/api/student/count",
                                "/skyware/api/student/total",
                                "/skyware/api/student/add",
                                "/skyware/api/student/create",
                                "/skyware/api/student/save",
                                "/skyware/api/student/create-or-update",
                                "/skyware/api/student/add-or-update",
                                "/skyware/api/student/update",
                                "/skyware/api/student/update/**",
                                "/skyware/api/student/*/update",
                                "/skyware/api/student/edit/**",
                                "/skyware/api/student/delete",
                                "/skyware/api/student/delete/**",
                                "/skyware/api/student/*/delete",
                                "/skyware/api/student/details",
                                "/skyware/api/student/details/**",
                                "/skyware/api/student/get",
                                "/skyware/api/student/get/**",
                                "/skyware/api/company/pending-approval",
                                "/skyware/api/company/unapproved",
                                "/skyware/api/company/admin-approve-pending",
                                "/skyware/api/company/pending",
                                "/skyware/api/company/active",
                                "/skyware/api/company/active-list",
                                "/skyware/api/company/inactive",
                                "/skyware/api/company/inactive-list",
                                "/skyware/api/company/approved",
                                "/skyware/api/company/admin-approved",
                                "/skyware/api/company/admin-approve-active",
                                "/skyware/api/company/approve",
                                "/skyware/api/company/approve/**",
                                "/skyware/api/company/admin-approve",
                                "/skyware/api/company/admin-approve/**",
                                "/skyware/api/company/*/approve",
                                "/skyware/api/company/*/admin-approve",
                                "/skyware/api/company/toggle-status",
                                "/skyware/api/company/toggle-status/**",
                                "/skyware/api/company/status/**",
                                "/skyware/api/company/*/toggle-status",
                                "/skyware/api/teacher/list",
                                "/skyware/api/teacher/all",
                                "/skyware/api/teacher",
                                "/skyware/api/teacher/active",
                                "/skyware/api/teacher/active-list",
                                "/skyware/api/teacher/inactive",
                                "/skyware/api/teacher/inactive-list",
                                "/skyware/api/teacher/count",
                                "/skyware/api/teacher/total",
                                "/skyware/api/teacher/add",
                                "/skyware/api/teacher/create",
                                "/skyware/api/teacher/save",
                                "/skyware/api/teacher/update",
                                "/skyware/api/teacher/update/**",
                                "/skyware/api/teacher/delete",
                                "/skyware/api/teacher/delete/**",
                                "/skyware/api/teacher/details/**",
                                "/skyware/api/teacher/get/**",
                                "/skyware/api/teacher/toggle-status",
                                "/skyware/api/teacher/toggle-status/**",
                                "/skyware/api/teacher/status/**",
                                "/skyware/api/teacher/*/toggle-status",
                                "/skyware/api/teacher/map-specialisation",
                                "/skyware/api/teacher/specialisation/**",
                                "/skyware/api/teacher-specialisation/**",
                                "/skyware/api/teacher/map-company",
                                "/skyware/api/teacher/company/**",
                                "/skyware/api/teacher-company/**",
                                "/skyware/api/course/**",
                                "/skyware/api/specialisation/**",
                                "/skyware/api/superadmin/counts",
                                "/skyware/api/superadmin/dashboard/counts",
                                "/skyware/api/superadmin/total-counts",
                                "/skyware/api/superadmin/registration-graph",
                                "/skyware/api/superadmin/registration-graph/**"
                        ).hasAnyRole("SUPERADMIN", "ADMIN")
                        .requestMatchers(
                                "/public/**",
                                "/static/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/uploads/**",
                                "/public/uploads/**",
                                "/actuator/**",
                                "/error",
                                "/api/auth/**",
                                "/skyware/api/superadmin/**",
                                "/skyware/api/company/**",
                                "/skyware/api/teacher/**",
                                "/skyware/api/student/**"// Basic auth endpoints (login, register)
                        ).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/superadmin/**").hasRole("SUPERADMIN")
                        .requestMatchers("/api/user/**").hasRole("USER")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            Map<String, Object> responseBody = new HashMap<>();
                            responseBody.put("status", false);
                            responseBody.put("statusCode", 401);
                            responseBody.put("message", "Unauthorized: Valid Super Admin token is required.");
                            ObjectMapper mapper = new ObjectMapper();
                            response.getWriter().write(mapper.writeValueAsString(responseBody));
                        })
                        .accessDeniedHandler(customAccessDeniedHandler)
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                // Remove authenticationProvider - not needed for JWT-only validation
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // Remove authenticationProvider() bean
    // Remove authenticationManager() bean

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH","DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With", "*"));
        configuration.setExposedHeaders(Arrays.asList("Authorization", "Content-Disposition", "Content-Type"));
        configuration.setMaxAge(3600L);
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    @Bean("loginTaskExecutor")
    public ThreadPoolTaskExecutor loginTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("otp-email-");
        executor.initialize();
        return executor;
    }

}
