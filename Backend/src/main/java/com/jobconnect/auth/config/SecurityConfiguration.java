package com.jobconnect.auth.config;

import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.repository.UserAccountRepository;
import java.time.Clock;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

@Configuration
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfiguration {
    @Bean Clock clock() { return Clock.systemUTC(); }

    @Bean CookieSerializer sessionCookieSerializer(@Value("${server.servlet.session.cookie.secure:false}") boolean secure) {
        var serializer = new DefaultCookieSerializer();
        serializer.setCookieName("JOBCONNECT_SESSION");
        serializer.setCookiePath("/");
        serializer.setUseHttpOnlyCookie(true);
        serializer.setUseSecureCookie(secure);
        serializer.setSameSite("Lax");
        return serializer;
    }

    @Bean PasswordEncoder passwordEncoder() {
        return new DelegatingPasswordEncoder("pbkdf2@SpringSecurity_v5_8",
                Map.of("pbkdf2@SpringSecurity_v5_8", Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8()));
    }

    @Bean UserDetailsService userDetailsService(UserAccountRepository users) {
        return username -> {
            var user = users.findByEmail(username.trim().toLowerCase(Locale.ROOT))
                    .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
            return User.withUsername(user.getEmail()).password(user.getPasswordHash())
                    .roles(user.getAccountType().name())
                    .disabled(user.getStatus() != AccountStatus.ACTIVE).build();
        };
    }

    @Bean AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        // Check all account flags after the password, so a wrong password cannot reveal email-verification status.
        provider.setPreAuthenticationChecks(user -> {});
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
        return new ProviderManager(provider);
    }

    @Bean SecurityContextRepository securityContextRepository() {
        var repository = new HttpSessionSecurityContextRepository();
        repository.setDisableUrlRewriting(true);
        return repository;
    }

    @Bean CsrfTokenRepository csrfTokenRepository() { return new HttpSessionCsrfTokenRepository(); }

    @Bean SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository csrfTokens) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(csrfTokens)));
    }

    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository contexts,
            CsrfTokenRepository csrfTokens) throws Exception {
        // Login and logout retain the same session-backed CSRF protection as registration.
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                .requestMatchers("/api/jobs/saved", "/api/jobs/*/saved").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/applications").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.POST, "/api/applications/jobs/*").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.DELETE, "/api/applications/*").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/applications/employer").hasRole("EMPLOYER")
                .requestMatchers(HttpMethod.PATCH, "/api/applications/*/status").hasRole("EMPLOYER")
                .requestMatchers("/api/employer/**").hasRole("EMPLOYER")
                .requestMatchers(HttpMethod.GET, "/api/interviews").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/interviews/employer").hasRole("EMPLOYER")
                .requestMatchers(HttpMethod.POST, "/api/interviews/applications/*").hasRole("EMPLOYER")
                .requestMatchers(HttpMethod.PATCH, "/api/interviews/*/status").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.DELETE, "/api/interviews/*").hasRole("EMPLOYER")
                .requestMatchers("/api/candidate/**").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/ai/recommendations").hasRole("CANDIDATE")
                .requestMatchers(HttpMethod.GET, "/api/ai/applications/*/screening").hasRole("EMPLOYER")
                .requestMatchers(HttpMethod.POST, "/api/ai/cv-assistant").hasRole("CANDIDATE")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/home", "/api/jobs", "/api/jobs/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/verify-email", "/api/auth/login", "/api/auth/resend-verification", "/api/auth/forgot-password", "/api/auth/reset-password").permitAll()
                // LogoutFilter handles POST before authorization; other methods must not log users out.
                .requestMatchers("/api/auth/logout").denyAll()
                .anyRequest().authenticated())
                .securityContext(context -> context.securityContextRepository(contexts).requireExplicitSave(true))
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokens))
                .requestCache(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .deleteCookies("JOBCONNECT_SESSION")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            response.setStatus(200);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"Đã đăng xuất.\"}");
                        }))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(401);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"Vui lòng đăng nhập.\",\"fieldErrors\":{}}");
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(403);
                            response.setContentType("application/json;charset=UTF-8");
                            String code = exception instanceof CsrfException ? "CSRF_INVALID" : "ACCESS_DENIED";
                            response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"Yêu cầu không hợp lệ. Vui lòng thử lại.\",\"fieldErrors\":{}}");
                        }));
        return http.build();
    }
}
