package pl.edu.ug.cmms.web;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// przechwytuje wyjątki z kontrolerów rest w jednym miejscu, nie trzeba robić try/catch
@RestControllerAdvice
public class ApiErrors extends ResponseEntityExceptionHandler {

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) {
            super(message);
        }
    }

    public static class ConflictException extends RuntimeException {
        public ConflictException(String message) {
            super(message);
        }
    }

    // gdy dowolny kontroler rzuci NotFoundException, wywołaj tę metodę
    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException e) { // ProblemDetail - klasa springa reprezentuja JSON błędu
        // zwraca zwykły JSON błędu tu status i tekst przekazany wcześniej, np.
        // {
        //     "detail": "machine M-99 does not exist",
        //     "instance": "/api/machines/M-99", (ustala spring chyba ze zdefiniowane, wpisuje sciezke aktualnego zadania)
        //     "status": 404,
        //     "title": "Not Found" (ustala metoda forStatusAndDetail na podstawie kodu statusu)
        // }
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage()); 
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail conflict(ConflictException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, // parametr z obiektem wyjątku zawierającym szczegóły błędów walidacji oraz bazowy ProblemDetail 
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        ex.getFieldErrors().forEach(e -> errors.put(e.getField(), e.getDefaultMessage()));
        ProblemDetail problem = ex.getBody();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }
}
