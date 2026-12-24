package org.springframework.web.bind.annotation;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface RequestParam { String value() default ""; String defaultValue() default ""; }
