package com.example.taskmaster.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

// ロール別認可（GET = USER/ADMIN、書き込み = ADMIN）。
// @EnableWebSecurity で HttpSecurity を有効化し、明示的にフィルタチェーンを構成する。
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/tasks/**")
                    .hasAnyRole("USER", "ADMIN")
                .requestMatchers("/api/tasks/**")
                    .hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt 等に委譲するエンコーダ。withDefaultPasswordEncoder() は Spring Security が
        // 「デモ/テスト専用・本番禁止」とする非推奨 API のため使わない。
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public InMemoryUserDetailsManager userDetailsService(PasswordEncoder passwordEncoder) {
        // ⚠️ デモ用の固定ユーザー。学習用サンプルのため平文 "password" を直書きしている。
        //    本番では (1) 認証情報をソースに書かない (2) DB 等のユーザーストアを使う (3) 秘密は環境変数/Secret 管理。
        UserDetails user = User.withUsername("user")
            .password(passwordEncoder.encode("password")).roles("USER").build();
        UserDetails admin = User.withUsername("admin")
            .password(passwordEncoder.encode("password")).roles("ADMIN").build();
        return new InMemoryUserDetailsManager(user, admin);
    }
}
