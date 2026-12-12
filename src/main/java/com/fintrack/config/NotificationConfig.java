package com.fintrack.config;

import jakarta.servlet.http.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.web.servlet.support.RequestContextUtils;

@Configuration
public class NotificationConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void postHandle(HttpServletRequest request,HttpServletResponse response,Object handler,ModelAndView view) {
                if ("POST".equals(request.getMethod()) && view!=null && view.getViewName()!=null
                        && view.getViewName().startsWith("redirect:")) {
                    RequestContextUtils.getOutputFlashMap(request).putIfAbsent("success","Changes saved");
                }
            }
        });
    }
}
