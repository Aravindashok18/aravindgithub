package org.springframework.data.jpa.repository;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface Query { String value() default ""; }
