package lab.orderflow;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {
    @Bean
    UserDetailsService users(
            @Value("${ORDERFLOW_OPERATOR_PASSWORD}") String operator,
            @Value("${ORDERFLOW_READER_PASSWORD}") String reader) {
        if (!valid(operator) || !valid(reader) || operator.equals(reader))
            throw new IllegalArgumentException("Use distinct 16-72 byte demo passwords");
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
            User.withUsername("operator").password(encoder.encode(operator)).roles("OPERATOR").build(),
            User.withUsername("reader").password(encoder.encode(reader)).roles("READER").build());
    }

    private boolean valid(String password) {
        int bytes = password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        return !password.isBlank() && bytes >= 16 && bytes <= 72;
    }

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
            // CLI-only loopback demo; no browser clients or cookie authentication.
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                // Let the container render errors from requests that already passed authorization.
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/prometheus").hasRole("OPERATOR")
                .requestMatchers(HttpMethod.GET, "/orders/*").hasAnyRole("READER", "OPERATOR")
                .requestMatchers(HttpMethod.PUT, "/orders/*", "/orders/*/cancellation").hasRole("OPERATOR")
                .anyRequest().denyAll())
            .httpBasic(Customizer.withDefaults())
            .build();
    }
}
