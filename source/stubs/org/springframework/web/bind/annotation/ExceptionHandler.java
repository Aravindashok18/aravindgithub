package org.springframework.web.bind.annotation;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface ExceptionHandler { Class<? extends Throwable>[] value() default {}; }
