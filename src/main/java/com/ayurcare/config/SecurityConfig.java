package com.ayurcare.config;

import com.ayurcare.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmail(email)
                .map(u -> {
                    String role = (u.getRole() == null || u.getRole().isBlank())
                            ? "USER"
                            : u.getRole().trim().toUpperCase();
                    return org.springframework.security.core.userdetails.User.withUsername(u.getEmail())
                            .password(u.getPassword())
                            .roles(role)
                            .build();
                })
                .orElseThrow(() -> new org.springframework.security.core.userdetails.UsernameNotFoundException(
                        "User not found"));
    }

    @Bean
    DaoAuthenticationProvider authenticationProvider(UserDetailsService uds, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(uds);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, DaoAuthenticationProvider provider) throws Exception {
        http
            .authenticationProvider(provider)
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/index.html", "/css/**", "/images/**", "/favicon.ico",
                    "/signin", "/signup", "/signout",
                    "/signin.html", "/signup.html",
                    "/consult.html", "/consult", "/error"
                ).permitAll()
                .requestMatchers(HttpMethod.POST, "/api/consultations").permitAll()
                .requestMatchers("/admin", "/admin/**", "/api/consultations/**").hasRole("ADMIN")
                .anyRequest().permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/signout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessUrl("/signin")
            )
            .exceptionHandling(e -> e
                .authenticationEntryPoint((request, response, ex) -> {
                    boolean sessionExpired = request.getRequestedSessionId() != null
                            && !request.isRequestedSessionIdValid();
                    String target = sessionExpired ? "/signin?expired=true" : "/signin";
                    response.sendRedirect(request.getContextPath() + target);
                })
                .accessDeniedHandler((request, response, ex) -> response.sendRedirect("/"))
            )
            .formLogin(f -> f.disable())
            .httpBasic(b -> b.disable());

        return http.build();
    }
}