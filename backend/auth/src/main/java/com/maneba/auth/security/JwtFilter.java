package com.maneba.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtService service;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain) throws ServletException, IOException {
        //Check if the request is from free pass urls
        if(request.getServletPath().contains("/api/auth/")){
            filterChain.doFilter(request, response);
            return;//no auth required return
        }

        //Get uthentication header
        final String header =  request.getHeader(HttpHeaders.AUTHORIZATION);

        //Check if header is null or It starts with Bearer
        if(header == null || !header.startsWith("Bearer ")){
            //return
            filterChain.doFilter(request, response);
            return;
        }

        //Get the token and username
        final String token = header.substring(7);
        final String username = service.extractUsername(token);

        //Check if username is not null and securitycontextholder is not authenticated
        if(username != null && SecurityContextHolder.getContext().getAuthentication() == null){
            final UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            //Check if token is valid
            if(service.isTokenValid(token, userDetails.getUsername())){
                //Authenticate user
                //Set user as authenticated
                final UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                //
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                //
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }

        filterChain.doFilter(request, response);
    }
}
