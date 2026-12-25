package io.github.xolwinter.justapply.profile;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** There is a single profile: the person using the app. */
@Repository
public class ProfileRepository {

    private final JdbcClient jdbc;

    ProfileRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Profile get() {
        return jdbc.sql("SELECT * FROM profile").query(Profile.class).optional().orElse(Profile.EMPTY);
    }

    public void save(Profile profile) {
        jdbc.sql("""
                INSERT OR REPLACE INTO profile (id, name, email, phone, city, links, languages_fr, languages_en, hide)
                VALUES (1, :name, :email, :phone, :city, :links, :languagesFr, :languagesEn, :hide)
                """).paramSource(profile).update();
    }
}
