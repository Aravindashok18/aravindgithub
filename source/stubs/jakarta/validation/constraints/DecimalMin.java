package jakarta.validation.constraints;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface DecimalMin { String value(); String message() default ""; }
