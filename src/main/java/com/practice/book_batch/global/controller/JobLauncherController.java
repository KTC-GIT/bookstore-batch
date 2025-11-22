package com.practice.book_batch.global.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class JobLauncherController {

    private final JobLauncher jobLauncher;
    private final Job aladdinImportJob;

    @GetMapping("/batch/run")
    public String runJob(@RequestParam(value = "jobName", defaultValue = "aladdin") String jobName){
        try {
            //[핵심] 현재 시간을 파라미터로 넣어서 "매번 새로운 Job"으로 인식하게 만듦
            JobParameters params = new JobParametersBuilder()
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters();

            if ("aladdin".equals(jobName)) {
                jobLauncher.run(aladdinImportJob, params);
            }

            return "배치 실행 요청 완료! (book_raw 테이블 확인)";
        }catch (Exception e){
            e.printStackTrace();
            return "실패 : "+e.getMessage();
        }
    }
}
