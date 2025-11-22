package com.practice.book_batch.book.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AladdinItem {
    private Long itemId;
    private String title;
    private String author;
    private String pubDate;
    private String description;
    private String isbn;
    private String isbn13;
    private Integer priceStandard;
    private Integer priceSales;
    private String mallType;
    private String cover;
    private String publisher;
    private String categoryName;
    private boolean adult;

    //시리즈 정보(중첩객체)
    private SeriesInfo seriesInfo;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SeriesInfo{
        private Long seriesId;
        private String seriesName;
        private String seriesLink;
    }

}
