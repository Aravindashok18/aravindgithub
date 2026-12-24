package org.springframework.data.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class Page<T> {
    private final List<T> content;
    private final int number;
    private final int size;
    private final long totalElements;

    public Page(List<T> content, int number, int size, long totalElements) {
        this.content = content;
        this.number = number;
        this.size = size;
        this.totalElements = totalElements;
    }

    public <U> Page<U> map(Function<? super T, ? extends U> converter) {
        List<U> out = new ArrayList<>();
        for (T t : content) {
            out.add(converter.apply(t));
        }
        return new Page<U>(out, number, size, totalElements);
    }

    public List<T> getContent() { return content; }
    public int getNumber() { return number; }
    public int getSize() { return size; }
    public long getTotalElements() { return totalElements; }
}
