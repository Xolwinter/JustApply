package io.github.xolwinter.justapply.application;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Remembers what each website asked for. */
@Repository
class SiteRepository {

    private final JdbcClient jdbc;

    SiteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Needs> recall(String site) {
        return jdbc.sql("SELECT needs FROM sites WHERE site = ?").param(site).query(String.class).optional()
                .map(Needs::valueOf);
    }

    void remember(String site, Needs needs) {
        if (!site.isEmpty()) {
            jdbc.sql("INSERT OR REPLACE INTO sites (site, needs) VALUES (?, ?)").params(site, needs.name()).update();
        }
    }
}
