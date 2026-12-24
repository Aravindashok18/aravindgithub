package jakarta.validation.constraints;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface NotNull { String message() default ""; }
