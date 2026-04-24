package br.com.mydocs.awsupload;

import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableRabbit
@EnableAsync
@EnableScheduling
@SpringBootApplication(scanBasePackages = {"br.com.mydocs"})
@EntityScan(basePackages = {"br.com.mydocs.model"})
@EnableJpaRepositories(basePackages = {
        "br.com.mydocs.awsupload.adapter.infrastructure.domain.repository",
        "br.com.mydocs.model"
})
public class AwsUploadApplication {
    public static void main(final String[] args) {
        SpringApplication.run(AwsUploadApplication.class, args);
    }
}
