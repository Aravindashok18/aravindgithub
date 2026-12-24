package org.springframework.data.jpa.repository;

import java.util.List;
import java.util.Optional;

/** The four JpaRepository methods the ledger uses. The demo supplies in-memory implementations. */
public interface JpaRepository<T, ID> {
    T save(T entity);
    Optional<T> findById(ID id);
    List<T> findAll();
    long count();
}
