package jakarta.persistence;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface Column { boolean nullable() default true; boolean unique() default false; boolean updatable() default true; int length() default 255; int precision() default 0; int scale() default 0; }
