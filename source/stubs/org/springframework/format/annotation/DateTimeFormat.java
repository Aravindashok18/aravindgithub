package org.springframework.format.annotation;

public @interface DateTimeFormat {
    ISO iso() default ISO.NONE;

    enum ISO { DATE, TIME, DATE_TIME, NONE }
}
