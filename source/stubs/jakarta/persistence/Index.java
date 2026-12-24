package jakarta.persistence;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface Index { String name() default ""; String columnList() default ""; }
