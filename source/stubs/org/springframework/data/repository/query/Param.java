package org.springframework.data.repository.query;

import java.lang.annotation.*;

@Retention(RetentionPolicy.SOURCE)
public @interface Param { String value(); }
