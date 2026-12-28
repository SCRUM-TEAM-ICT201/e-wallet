package com.scrumteam.ewallet.repository;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.model.ExchangeRate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    Optional<ExchangeRate> findFirstByFromCurrencyAndToCurrencyOrderByEffectiveAtDescIdDesc(
            Currency fromCurrency, Currency toCurrency);

    Optional<ExchangeRate> findFirstByFromCurrencyAndToCurrencyAndEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(
            Currency fromCurrency, Currency toCurrency, LocalDateTime now);

    List<ExchangeRate> findByFromCurrencyAndToCurrencyOrderByEffectiveAtDescIdDesc(
            Currency fromCurrency, Currency toCurrency);

    List<ExchangeRate> findAllByOrderByEffectiveAtDescIdDesc();
}
