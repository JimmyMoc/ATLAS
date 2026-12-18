package com.atlas.shared.web;

// Importamos librerias
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Utilidades para construir respuestas de error en formato RFC 9457. */
public final class Problems {

    private Problems() {
    }

    /** Crea un error estándar con título, detalle e identificador de correlación. */
    public static ProblemDetail of(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        addCorrelationId(problem);
        return problem;
    }

    /** Añade el identificador de la petición actual, si existe. */
    public static void addCorrelationId(ProblemDetail problem) {
        String id = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (id != null) {
            problem.setProperty("correlationId", id);
        }
    }
}