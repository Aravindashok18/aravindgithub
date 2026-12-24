package jakarta.validation.constraints;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface NotBlank { String message() default ""; }
