package com.example.interview_backend.support;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 운영과 같은 방식(빈 MySQL → Flyway 마이그레이션 → Hibernate validate)으로 기동되는지 확인한다.
 * 엔티티를 바꾸고 db/migration 에 마이그레이션을 추가하지 않으면 컨텍스트 기동이 실패해 CI 에서 잡힌다.
 * (validate 는 테이블·컬럼·타입을 비교한다. 인덱스·유니크 제약은 비교하지 않으므로 마이그레이션에 직접 챙긴다)
 */
@DataJpaTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(MySqlTestcontainersConfig.class)
class FlywaySchemaValidationTest {

    @Autowired
    Flyway flyway;

    @Test
    void 마이그레이션으로_만든_스키마가_엔티티와_일치한다() {
        assertThat(flyway.info().applied()).isNotEmpty();
        assertThat(flyway.info().pending()).isEmpty();
    }
}
