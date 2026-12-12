package kh.edu.istad.iam;

import kh.edu.istad.iam.domain.usecase.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import kh.edu.istad.iam.domain.port.out.*;

@Configuration
public class UseCaseConfiguration {

    @Bean
    IamServiceApplication customerDomainService() {
        return new IamServiceApplication();
    }

}
