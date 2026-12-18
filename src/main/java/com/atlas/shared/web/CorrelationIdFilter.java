package com.atlas.shared.web;

// Importamos librerias
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Asigna un identificador de correlación a cada petición: lo toma del encabezado
 * X-Correlation-Id si es válido, o genera uno nuevo. Lo deja en el log (MDC) y
 * lo devuelve en la respuesta. Se ejecuta antes que la cadena de seguridad,
 * así que hasta los errores 401 llevan identificador.
 */

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    // Solo letras, números, guion y guion bajo, hasta 64 caracteres. Lo que
    // envía el cliente no es de fiar: sin esta validación podría colar texto
    // arbitrario (saltos de línea, etiquetas) en los logs.

    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String incoming = request.getHeader(HEADER);
        String id = (incoming != null && VALID.matcher(incoming).matches())
                ? incoming
                : UUID.randomUUID().toString();

        MDC.put(MDC_KEY, id);
        response.setHeader(HEADER, id);
        try {
            chain.doFilter(request, response);
        } finally {

            // Los hilos se reutilizan: hay que limpiar para no arrastrar el id a otra petición
            MDC.remove(MDC_KEY);
        }
    }
}