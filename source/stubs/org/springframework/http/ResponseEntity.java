package org.springframework.http;

public class ResponseEntity<T> {
    private final HttpStatus status;
    private final T body;

    private ResponseEntity(HttpStatus status, T body) {
        this.status = status;
        this.body = body;
    }

    public static Builder status(HttpStatus status) { return new Builder(status); }
    public static Builder noContent() { return new Builder(HttpStatus.NO_CONTENT); }

    public HttpStatus getStatusCode() { return status; }
    public T getBody() { return body; }

    public static class Builder {
        private final HttpStatus status;

        Builder(HttpStatus status) { this.status = status; }

        public <T> ResponseEntity<T> body(T body) { return new ResponseEntity<T>(status, body); }
        public <T> ResponseEntity<T> build() { return new ResponseEntity<T>(status, null); }
    }
}
