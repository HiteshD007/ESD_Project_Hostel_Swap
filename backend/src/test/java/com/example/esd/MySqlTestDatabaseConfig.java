package com.example.esd;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * Tests run on the local MySQL server (no Docker), but never on the real hostel_swap database:
 * each Spring test context gets a throwaway database of its own (hostel_swap_test_xxxxxxxx), built by the
 * real scripts in backend/db, and drops it when the context closes.
 * Server and login: TEST_DB_URL (default jdbc:mysql://localhost:3306/), DB_USERNAME and DB_PASSWORD
 * (read from the environment or backend/.env; default root / root).
 */
@TestConfiguration(proxyBeanMethods = false)
public class MySqlTestDatabaseConfig {

    /** A database created for one test context and dropped with it. */
    public record TestDatabase(String server, String name, String user, String password) implements AutoCloseable {
        static TestDatabase create(Environment env) throws SQLException {
            String server = env.getProperty("TEST_DB_URL", "jdbc:mysql://localhost:3306/");
            if (!server.endsWith("/")) server += "/";
            TestDatabase db = new TestDatabase(server, "hostel_swap_test_" + UUID.randomUUID().toString().substring(0, 8),
                    env.getProperty("DB_USERNAME", "root"), env.getProperty("DB_PASSWORD", "root"));
            db.execute("CREATE DATABASE " + db.name + " CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
            return db;
        }

        String url() {
            return server + name + "?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true";
        }

        @Override
        public void close() throws SQLException {
            execute("DROP DATABASE IF EXISTS " + name);
        }

        private void execute(String sql) throws SQLException {
            try (Connection c = DriverManager.getConnection(server, user, password); Statement s = c.createStatement()) {
                s.execute(sql);
            }
        }
    }

    @Bean(destroyMethod = "close")
    TestDatabase testDatabase(Environment env) throws SQLException {
        return TestDatabase.create(env);
    }

    @Bean(destroyMethod = "close")
    DataSource dataSource(TestDatabase db) {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(db.url());
        ds.setUsername(db.user());
        ds.setPassword(db.password());
        ds.setMaximumPoolSize(5);
        return ds;
    }
}
