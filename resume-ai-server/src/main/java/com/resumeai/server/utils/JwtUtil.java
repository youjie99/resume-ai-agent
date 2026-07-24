package com.resumeai.server.utils;


import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;


import javax.crypto.SecretKey;

import java.util.Date;


@Component
public class JwtUtil {


    @Value("${jwt.secret}")
    private String secret;


    private SecretKey key(){


        return Keys.hmacShaKeyFor(
                secret.getBytes()
        );

    }



    public String createToken(Long userId){


        return Jwts.builder()

                .setSubject(
                        userId.toString()
                )

                .setIssuedAt(
                        new Date()
                )

                .setExpiration(
                        new Date(
                                System.currentTimeMillis()
                                        +
                                        1000*60*60*24
                        )
                )

                .signWith(
                        key()
                )

                .compact();


    }





    public Long getUserId(String token){


        Claims claims =
                Jwts.parserBuilder()

                        .setSigningKey(
                                key()
                        )

                        .build()

                        .parseClaimsJws(token)

                        .getBody();



        return Long.valueOf(
                claims.getSubject()
        );


    }


}
