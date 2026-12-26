package com.scrumteam.ewallet.config;

import com.scrumteam.ewallet.model.Currency;
import com.scrumteam.ewallet.repository.ExchangeRateRepository;
import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Adds FICTITIOUS demo rates at startup if the table is empty. */
@Component
public class RateInitializer implements CommandLineRunner {

    private final ExchangeRateRepository repository;
    private final ExchangeRateService service;

    public RateInitializer(ExchangeRateRepository repository,
                           ExchangeRateService service) {
        this.repository = repository;
        this.service = service;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        addRate(Currency.USD, Currency.XAF, "600");
        addRate(Currency.EUR, Currency.XAF, "650");
        addRate(Currency.EUR, Currency.USD, "1.08");
    }

    private void addRate(Currency from, Currency to, String rate) {
        service.modifierTaux(from, to, new BigDecimal(rate), "system");
    }
}