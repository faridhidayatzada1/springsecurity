package com.java.user.springsecurity.config;

import com.java.user.springsecurity.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthRequestFilter extends OncePerRequestFilter {

    private final JwtTokenConfigProperties tokenConfigProperties;

    // filterimiz logindən əvvəl işləsin. UsernmaPassword except edir, bizə də logindən əvvəl işlənməsi lazımdır.
    //filter class-i create etdikden sonra, include etmeliyik SecurityChain methodumuza.


    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        log.info("Authorization header: {}", header);
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        try {
            // Tokeni validate et və claims-i oxu
            Claims claims = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(tokenConfigProperties.getJwtProperties().getSecret().getBytes()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            log.info("claims: {}", claims);

            String serviceName = claims.getSubject();
            log.info("serviceName: {}", serviceName);
            List<String> roles = claims.get("roles", List.class);

            List<SimpleGrantedAuthority> authorities = roles.stream()
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());

            // Authentication obyektini yarat və kontekstə qoy
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(serviceName, null, authorities);
            log.info("auth: {}", auth);
            SecurityContextHolder.getContext().setAuthentication(auth);

        } catch (Exception e) {
            e.printStackTrace();
            SecurityContextHolder.clearContext(); // Token etibarsızdırsa təmizlə
        }

        filterChain.doFilter(request, response);
    }
}

