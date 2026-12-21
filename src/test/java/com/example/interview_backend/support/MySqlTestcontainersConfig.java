package com.example.interview_backend.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;

/**
 * JPA 테스트용 MySQL 컨테이너. 운영과 같은 MySQL 에서 TEXT·JSON 컬럼과 쿼리를 검증한다.
 * Docker 가 실행 중이어야 한다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MySqlTestcontainersConfig {

    @Bean
    @ServiceConnection
    MySQLContainer mysqlContainer() {
        return new MySQLContainer("mysql:8.4");
    }
}
