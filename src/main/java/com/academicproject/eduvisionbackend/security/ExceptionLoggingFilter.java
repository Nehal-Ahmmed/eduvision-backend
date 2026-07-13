package com.academicproject.eduvisionbackend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class ExceptionLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            System.out.println(">>> Incoming request: " + request.getMethod() + " " + request.getRequestURI());
            filterChain.doFilter(request, response);
            System.out.println("<<< Request completed: " + request.getMethod() + " " + request.getRequestURI() + " (Status: " + response.getStatus() + ")");
        } catch (Throwable t) {
            System.err.println("\n!!! EXCEPTION CAUGHT IN SECURITY FILTER CHAIN FOR: " + request.getMethod() + " " + request.getRequestURI());
            System.err.println("Exception class: " + t.getClass().getName());
            System.err.println("Exception message: " + t.getMessage());
            t.printStackTrace();
            System.err.println("!!! END OF CAUGHT EXCEPTION\n");
            throw t;
        }
    }
}
