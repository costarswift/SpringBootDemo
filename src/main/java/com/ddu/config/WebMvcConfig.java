package com.ddu.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Slf4j
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ApiLogInterceptor())
                .addPathPatterns("/**");
    }

    @Slf4j
    private static class ApiLogInterceptor implements HandlerInterceptor {

        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            String method = request.getMethod();
            String uri = request.getRequestURI();
            long startTime = System.nanoTime();
            request.setAttribute("startTime", startTime);

            log.info(">>> {} {}", method, uri);
            return true;
        }

        @Override
        public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
            Long startTime = (Long) request.getAttribute("startTime");
            long duration = startTime != null ? (System.nanoTime() - startTime) / 1_000_000 : 0;
            log.info("<<< {} {} - {}ms", request.getRequestURI(), response.getStatus(), duration);
        }
    }
}
