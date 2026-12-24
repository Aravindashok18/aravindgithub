package jakarta.persistence;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface Enumerated { EnumType value() default EnumType.ORDINAL; }
