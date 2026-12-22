package dev.hablandoespanol;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ApplicationContextTest {

    @Autowired
    JdbcClient jdbc;

    @Test
    void startsAgainstPostgresWithPgvector() {
        jdbc.sql("create extension if not exists vector").update();
        String version = jdbc.sql("select extversion from pg_extension where extname = 'vector'")
                .query(String.class).single();
        assertThat(version).isNotBlank();
    }
}
