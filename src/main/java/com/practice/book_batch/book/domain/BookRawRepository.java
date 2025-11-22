package com.practice.book_batch.book.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRawRepository extends JpaRepository<BookRaw, Long> {
    //중복체크용
    boolean existsByItemId(Long itemId);
}
