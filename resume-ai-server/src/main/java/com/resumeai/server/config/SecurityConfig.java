package com.resumeai.server.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;


@Configuration
@EnableWebSecurity
public class SecurityConfig {


    private final JwtFilter jwtFilter;



    public SecurityConfig(
            JwtFilter jwtFilter
    ){

        this.jwtFilter = jwtFilter;

    }



    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http
    ) throws Exception {


        http

                //关闭csrf
                .csrf(
                        csrf -> csrf.disable()
                )


                //允许跨域
                .cors(
                        cors -> {}
                )


                //接口权限
                .authorizeHttpRequests(
                        auth -> auth


                                //注册登录放行
                                .requestMatchers(
                                        "/auth/**"
                                )
                                .permitAll()



                                .requestMatchers(
                                        "/test",
                                        "/error",
                                        "/actuator/health",
                                        "/actuator/health/**",
                                        "/actuator/prometheus"
                                ).permitAll()
                                .anyRequest()
                                .authenticated()

                );



        //JWT过滤器加入
        http.addFilterBefore(
                jwtFilter,
                UsernamePasswordAuthenticationFilter.class
        );



        return http.build();

    }



}
