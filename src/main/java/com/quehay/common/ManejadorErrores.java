package com.quehay.common;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.quehay.auth.CredencialesInvalidasException;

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

	@ExceptionHandler(CredencialesInvalidasException.class)
	ProblemDetail credencialesInvalidas(CredencialesInvalidasException ex) {
		return problema(HttpStatus.UNAUTHORIZED, "Credenciales inválidas", ex.getMessage());
	}

	@ExceptionHandler(SolicitudInvalidaException.class)
	ProblemDetail solicitudInvalida(SolicitudInvalidaException ex) {
		return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", ex.getMessage());
	}

	@ExceptionHandler(DatosInvalidosException.class)
	ResponseEntity<ProblemDetail> datosInvalidos(DatosInvalidosException ex) {
		ProblemDetail problema = validacion(ex.getErrores());
		problema.setStatus(ex.getStatus());
		return ResponseEntity.status(ex.getStatus()).body(problema);
	}

	@ExceptionHandler(DemasiadasSolicitudesException.class)
	ResponseEntity<ProblemDetail> demasiadasSolicitudes(DemasiadasSolicitudesException ex) {
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
				.header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundosDeEspera()))
				.body(problema(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas solicitudes", ex.getMessage()));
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

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problema = validacion(Map.of("imagen", "La imagen no puede superar los 5 MB"));
		problema.setStatus(HttpStatus.CONTENT_TOO_LARGE);
		return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).headers(headers).body(problema);
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestPart(MissingServletRequestPartException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String detalle = "Falta la parte '%s' de la solicitud".formatted(ex.getRequestPartName());
		return ResponseEntity.badRequest().headers(headers)
				.body(problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", detalle));
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return ResponseEntity.badRequest().headers(headers).body(problema(HttpStatus.BAD_REQUEST,
				"Solicitud inválida", "Los datos enviados no tienen un formato válido"));
	}

	@Override
	protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String detalle = ex.getContentType() == null ? "Falta el tipo de contenido de la solicitud"
				: "El tipo de contenido '%s' no es compatible con esta operación".formatted(ex.getContentType());
		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).headers(headers)
				.body(problema(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado", detalle));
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
