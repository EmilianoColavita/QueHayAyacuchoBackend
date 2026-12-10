package com.quehay.common;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Errores de la API como ProblemDetail (RFC 7807), con mensajes en español.
 * Para errores de validación se agrega la propiedad "errores": { campo: mensaje }.
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

	@ExceptionHandler(RecursoNoEncontradoException.class)
	ProblemDetail noEncontrado(RecursoNoEncontradoException ex) {
		return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
	}

	@ExceptionHandler(SolicitudInvalidaException.class)
	ProblemDetail solicitudInvalida(SolicitudInvalidaException ex) {
		return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", ex.getMessage());
	}

	@ExceptionHandler(Exception.class)
	ProblemDetail errorInesperado(Exception ex) {
		log.error("Error no controlado", ex);
		return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
				"Ocurrió un error inesperado. Intentá de nuevo más tarde.");
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		String parametro = ex instanceof MethodArgumentTypeMismatchException m ? m.getName() : ex.getPropertyName();
		String detalle = "El parámetro '%s' tiene un valor inválido: '%s'".formatted(parametro, ex.getValue());
		return ResponseEntity.badRequest().headers(headers)
				.body(problema(HttpStatus.BAD_REQUEST, "Parámetro inválido", detalle));
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errores = new LinkedHashMap<>();
		ex.getParameterValidationResults().forEach(resultado -> {
			String nombre = resultado.getMethodParameter().getParameterName();
			resultado.getResolvableErrors()
					.forEach(error -> errores.putIfAbsent(nombre, error.getDefaultMessage()));
		});
		return ResponseEntity.badRequest().headers(headers).body(validacion(errores));
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errores = new LinkedHashMap<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			errores.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		ex.getBindingResult().getGlobalErrors()
				.forEach(error -> errores.putIfAbsent(error.getObjectName(), error.getDefaultMessage()));
		return ResponseEntity.badRequest().headers(headers).body(validacion(errores));
	}

	@Override
	protected ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).headers(headers)
				.body(problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", "No existe el recurso solicitado"));
	}

	private static ProblemDetail validacion(Map<String, String> errores) {
		ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Datos inválidos",
				errores.isEmpty() ? "Los datos enviados no son válidos" : String.join(". ", List.copyOf(errores.values())));
		problema.setProperty("errores", errores);
		return problema;
	}

	private static ProblemDetail problema(HttpStatus status, String titulo, String detalle) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalle);
		problema.setTitle(titulo);
		return problema;
	}
}
