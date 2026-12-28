package com.scrumteam.ewallet.config;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.repository.ExchangeRateRepository;
import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Initialise des taux de change simulés au démarrage si la table est vide. */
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
        service.modifierTaux(Currency.USD, Currency.XAF, new BigDecimal("600"), "system");
        service.modifierTaux(Currency.EUR, Currency.XAF, new BigDecimal("650"), "system");
        service.modifierTaux(Currency.EUR, Currency.USD, new BigDecimal("1.08"), "system");
    }
}
