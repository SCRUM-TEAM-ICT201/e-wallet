package com.scrumteam.ewallet.repository;

import com.scrumteam.ewallet.model.Currency;
import com.scrumteam.ewallet.model.ExchangeRate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    // Latest rate for a pair
    Optional<ExchangeRate> findFirstByFromCurrencyAndToCurrencyOrderByEffectiveAtDesc(
            Currency fromCurrency, Currency toCurrency);

    // Rate history for a pair, newest first
    List<ExchangeRate> findByFromCurrencyAndToCurrencyOrderByEffectiveAtDesc(
            Currency fromCurrency, Currency toCurrency);
}
