package org.springframework.transaction.annotation;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface Transactional { boolean readOnly() default false; Propagation propagation() default Propagation.REQUIRED; }
