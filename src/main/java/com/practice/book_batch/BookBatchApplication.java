package com.practice.book_batch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableJpaAuditing
@SpringBootApplication
public class BookBatchApplication {

	public static void main(String[] args) {
		SpringApplication.run(BookBatchApplication.class, args);
	}

}
