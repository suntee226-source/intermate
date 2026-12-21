package com.example.interview_backend.security.handler;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.security.jwt.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver resolver;

    public JwtAuthenticationEntryPoint(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) {
        resolver.resolveException(request, response, null, new BusinessException(resolveErrorCode(request)));
    }
    private ErrorCode resolveErrorCode(HttpServletRequest request) {
        Object jwtError = request.getAttribute(JwtAuthenticationFilter.JWT_ERROR_ATTRIBUTE);
        if ("EXPIRED".equals(jwtError)) {
            return ErrorCode.EXPIRED_TOKEN;
        }
        if ("SESSION_INVALID".equals(jwtError)) {
            return ErrorCode.SESSION_EXPIRED;
        }
        if ("INVALID".equals(jwtError)) {
            return ErrorCode.INVALID_TOKEN;
        }
        return ErrorCode.UNAUTHORIZED;
    }
}
