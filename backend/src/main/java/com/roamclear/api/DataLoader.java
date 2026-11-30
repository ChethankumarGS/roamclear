package com.roamclear.api;

import com.roamclear.api.model.TariffEntity;
import com.roamclear.api.repo.TariffRepository;
import com.roamclear.engine.Csv;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStreamReader;

/** Seeds the tariff table from the bundled sample tariff sheet on first boot. */
@Component
public class DataLoader implements ApplicationRunner {
    private final TariffRepository tariffs;

    public DataLoader(TariffRepository tariffs) {
        this.tariffs = tariffs;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (tariffs.count() > 0) return;
        try (InputStreamReader r = new InputStreamReader(new ClassPathResource("tariffs.csv").getInputStream())) {
            for (String[] c : Csv.rows(r)) {
                tariffs.save(new TariffEntity(c[0], c[1], c[2], Double.parseDouble(c[3]), c[4]));
            }
        }
    }
}
