package com.practice.book_batch.book.job;

import com.practice.book_batch.book.domain.BookRaw;
import com.practice.book_batch.book.domain.BookRawRepository;
import com.practice.book_batch.book.dto.AladdinResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class AladdinBookImportJobConfig {

    private final BookRawRepository bookRawRepository;

    @Value("${aladdin.ttbkey}")
    private String ttbKey;

    @Bean
    public Job aladdinBookImportjob(JobRepository jobRepository, Step fetchBookStep) {
        return new JobBuilder("aladdinImportJob",jobRepository)
                .start(fetchBookStep)
                .build();
    }

    @Bean
    public Step fetchBookStep(JobRepository jobRepository, PlatformTransactionManager txManager){
        return new StepBuilder("fetchBookStep",jobRepository)
                .tasklet(fetchAndSaveTasklet(), txManager)
                .build();
    }

    @Bean
    public Tasklet fetchAndSaveTasklet(){
        return (contribution, chunkContext) -> {
            log.info(">> 알라딘 API 호출 시작 베스트셀러1000권..");

            RestTemplate restTemplate = new RestTemplate();
            ObjectMapper objectMapper = new ObjectMapper(); // [추가] 수동 파싱 도구

            //1. URL 안전하게 만들기(인코딩 문제 방지)
            URI uri = UriComponentsBuilder.fromUriString("http://www.aladin.co.kr/ttb/api/ItemList.aspx")
                    .queryParam("ttbkey",ttbKey)
                    .queryParam("QueryType","Bestseller")
                    .queryParam("MaxResults","50")
                    .queryParam("start","1")
                    .queryParam("SearchTarget","Book")
                    .queryParam("output","js")
                    .queryParam("Version","20131101")
                    .build().toUri();

            log.info(">> 생성된 URI: {}", uri);


            // 2. [핵심] 헤더 위조 ("나 브라우저야!")
            HttpHeaders headers = new HttpHeaders();
            headers.add("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");
            HttpEntity<String> entity = new HttpEntity<>(headers);

            try{
                //3. exchange()로 요청 (헤더 포함) & 일단 String으로 받기
                ResponseEntity<String> response = restTemplate.exchange(
                        uri,
                        HttpMethod.GET,
                        entity,
                        String.class
                );

                String responseBody = response.getBody();

                //[디버깅용] 진짜 뭐가 왔는지 눈으로 확인
//                log.info(">> 응답 데이터 :: {}",responseBody);

                //[수정 2] 수동으로 JSON 변환 (String -> Java Object)
                AladdinResponse aladdinResponse = objectMapper.readValue(responseBody,AladdinResponse.class);

                if(aladdinResponse != null && aladdinResponse.getItem() != null){
                    List<BookRaw> books = aladdinResponse.getItem().stream()
                            .map(item -> BookRaw.builder()
                                    .itemId(item.getItemId())
                                    .title(item.getTitle())
                                    .author(item.getAuthor())
                                    .pubDate(item.getPubDate())
                                    .description(item.getDescription())
                                    .isbn(item.getIsbn())
                                    .isbn13(item.getIsbn13())
                                    .priceStandard(item.getPriceStandard())
                                    .priceSales(item.getPriceSales())
                                    .mallType(item.getMallType())
                                    .cover(item.getCover())
                                    .publisher(item.getPublisher())
                                    .categoryName(item.getCategoryName())
                                    .adult(item.isAdult())
                                    //시리즈 정보 Null Safe 처리
                                    .seriesId(item.getSeriesInfo() != null ? item.getSeriesInfo().getSeriesId() : null)
                                    .seriesName(item.getSeriesInfo() != null ? item.getSeriesInfo().getSeriesName() : null)
                                    .seriesLink(item.getSeriesInfo() != null ? item.getSeriesInfo().getSeriesLink() : null)
                                    .build())
                            .toList();

                    //기존 데이터 무시하고 일단 다 넣기 (나중에 중복처리 로직 추가 가능 or 중복처리 쿼리 생성하여 그걸로 처리)
                    bookRawRepository.saveAll(books);
                    log.info(">> 총 {}권 적재완료!",books.size());

                }
            }catch (Exception e){
                log.error(">> 배치 실패 {}",e.getMessage());
                throw e;
            }
            return RepeatStatus.FINISHED;
        };
    }
}
