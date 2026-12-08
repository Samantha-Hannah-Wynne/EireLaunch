package com.example.eirelaunch.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Public pages vs routes restricted to each account role
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/", "/internships/**", "/css/**", "/login",
                                "/js/**", "/error", "/favicon.ico").permitAll()
                        .requestMatchers("/register").anonymous()
                        .requestMatchers("/recruiter/**").hasRole("RECRUITER")
                        .requestMatchers("/student/**").hasRole("STUDENT")
                        .requestMatchers("/lecturer/**").hasRole("LECTURER")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/account", true)
                        .failureUrl("/login?error")
                        .permitAll())
                // Clear the session and cookie on logout
                .logout(logout -> logout.logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
