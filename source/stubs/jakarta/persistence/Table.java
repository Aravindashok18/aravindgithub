package jakarta.persistence;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface Table { String name() default ""; Index[] indexes() default {}; }
