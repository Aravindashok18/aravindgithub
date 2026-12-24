package jakarta.persistence;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface GeneratedValue { GenerationType strategy() default GenerationType.AUTO; }
