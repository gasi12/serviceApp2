package com.example.serviceApp.security.config;

import com.example.serviceApp.UserDetailsServiceImplementation;
import com.example.serviceApp.customer.CustomerUserDetailsService;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserDetailsServiceImplementation userDetailsServiceImplementation;
    private final CustomerUserDetailsService customerUserDetailsService;


    @Override

    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");

        final String jwt;
        final String email;
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer")) {
                filterChain.doFilter(request, response);
                return;
            }
            jwt = authHeader.substring(7);

            // Check if the token is a refresh token
            if (jwtService.isRefreshToken(jwt)) {
                // If it is a refresh token, you might want to handle it differently
                // For example, you could send an error response or redirect to a refresh endpoint
                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                response.getWriter().write("Refresh token cannot be used for authentication");
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                return;
            }

            email = jwtService.extractUsername(jwt); // This method might throw ExpiredJwtException
            String userType = jwtService.extractUserType(jwt); // This method should extract the userType claim from the JWT

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails;
                log.info(userType);
                userDetails = userDetailsServiceImplementation.loadUserByUsername(email);

                if (jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    authenticationToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );
                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                }
            }
        } catch (ExpiredJwtException e) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.getWriter().write(e.getMessage());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            return;
        }
        filterChain.doFilter(request, response);
    }
//    protected void doFilterInternal(@NonNull HttpServletRequest request,@NonNull HttpServletResponse response,@NonNull FilterChain filterChain)
//            throws ServletException, IOException {
//        final String authHeader = request.getHeader("Authorization");
//
//        final String jwt;
//        final String email;
//        try {
//            if(authHeader == null || !authHeader.startsWith("Bearer")){
//                filterChain.doFilter(request,response);
//                return;
//            }
//            jwt = authHeader.substring(7);
//
//            email = jwtService.extractUsername(jwt); // This method might throw ExpiredJwtException
//            String userType = jwtService.extractUserType(jwt); // This method should extract the userType claim from the JWT
//
//            if(email!=null && SecurityContextHolder.getContext().getAuthentication() == null){
//                UserDetails userDetails;
//                log.info(userType);
//                userDetails = userDetailsServiceImplementation.loadUserByUsername(email);
////                if ("customer".equals(userType)) {
////                    userDetails = customerUserDetailsService.loadUserByUsername(email);
////                } else {
////                    userDetails = userDetailsService.loadUserByUsername(email);
////                }
//
//                if(jwtService.isTokenValid(jwt,userDetails)){
//                    UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
//                            userDetails,
//                            null,
//                            userDetails.getAuthorities()
//                    );
//                    authenticationToken.setDetails(
//                            new WebAuthenticationDetailsSource().buildDetails(request)
//                    );
//                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
//                }
//            }
//        } catch (ExpiredJwtException e) {
//            response.setStatus(HttpStatus.UNAUTHORIZED.value());
//            response.getWriter().write(e.getMessage());
//            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
//            return;
//        }
//        filterChain.doFilter(request,response);
//    }

}