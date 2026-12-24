package org.springframework.web.bind.annotation;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface RequestMapping { String[] value() default {}; }
