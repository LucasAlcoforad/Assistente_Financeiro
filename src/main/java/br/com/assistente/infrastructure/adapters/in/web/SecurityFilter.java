package br.com.assistente.infrastructure.adapters.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityFilter extends OncePerRequestFilter {

    public static final String HEADER_SERVICE_TOKEN = "X-Service-Token";
    public static final String HEADER_TELEGRAM_ID = "X-Telegram-Id";
    public static final String ATTRIBUTE_TELEGRAM_ID = "telegramId";

    private final String expectedToken;
    private final ObjectMapper objectMapper;

    public SecurityFilter(
            @Value("${assistente.service.token}") String expectedToken,
            ObjectMapper objectMapper) {
        this.expectedToken = expectedToken;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null || !uri.startsWith("/api/")) {
            return true;
        }
        return "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String serviceToken = request.getHeader(HEADER_SERVICE_TOKEN);
        if (serviceToken == null || !serviceToken.equals(expectedToken)) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Token de serviço inválido ou não fornecido.");
            return;
        }

        String telegramIdHeader = request.getHeader(HEADER_TELEGRAM_ID);
        if (telegramIdHeader == null || telegramIdHeader.isBlank()) {
            writeError(response, HttpStatus.BAD_REQUEST, "Header X-Telegram-Id é obrigatório.");
            return;
        }

        long telegramId;
        try {
            telegramId = Long.parseLong(telegramIdHeader.trim());
        } catch (NumberFormatException e) {
            writeError(response, HttpStatus.BAD_REQUEST, "Header X-Telegram-Id deve ser um número válido.");
            return;
        }

        if (telegramId <= 0) {
            writeError(response, HttpStatus.BAD_REQUEST, "Header X-Telegram-Id deve ser um número positivo.");
            return;
        }

        request.setAttribute(ATTRIBUTE_TELEGRAM_ID, telegramId);
        filterChain.doFilter(request, response);
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of("erro", message));
    }
}
