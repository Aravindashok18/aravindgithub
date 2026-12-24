package org.springframework.web.bind;

import java.util.ArrayList;
import java.util.List;

public class MethodArgumentNotValidException extends RuntimeException {
    private final BindingResult bindingResult = new BindingResult();

    public MethodArgumentNotValidException(String field, String message) {
        bindingResult.errors.add(new FieldError(field, message));
    }

    public BindingResult getBindingResult() { return bindingResult; }

    public static class BindingResult {
        final List<FieldError> errors = new ArrayList<>();

        public List<FieldError> getFieldErrors() { return errors; }
    }

    public static class FieldError {
        private final String field;
        private final String defaultMessage;

        FieldError(String field, String defaultMessage) {
            this.field = field;
            this.defaultMessage = defaultMessage;
        }

        public String getField() { return field; }
        public String getDefaultMessage() { return defaultMessage; }
    }
}
