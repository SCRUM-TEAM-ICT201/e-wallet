package com.scrumteam.ewallet.service.rate;

import com.scrumteam.ewallet.exception.InvalidRateException;
import com.scrumteam.ewallet.model.Currency;
import com.scrumteam.ewallet.model.ExchangeRate;
import com.scrumteam.ewallet.repository.ExchangeRateRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ExchangeRateService {

    private final ExchangeRateRepository repository;

    public ExchangeRateService(ExchangeRateRepository repository) {
        this.repository = repository;
    }

    // Current rate for a pair
    public BigDecimal getTaux(Currency source, Currency cible) {
        checkPair(source, cible);
        return repository
                .findFirstByFromCurrencyAndToCurrencyOrderByEffectiveAtDesc(source, cible)
                .map(ExchangeRate::getRate)
                .orElseThrow(() -> new InvalidRateException(
                        "Aucun taux pour " + source + " vers " + cible));
    }

    // Saves a new row, so old rates are kept
    public ExchangeRate modifierTaux(Currency source, Currency cible,
                                     BigDecimal nouveauTaux, String updatedBy) {
        checkPair(source, cible);
        if (nouveauTaux == null || nouveauTaux.signum() <= 0) {
            throw new InvalidRateException("Le taux doit être strictement positif");
        }
        return repository.save(
                new ExchangeRate(source, cible, nouveauTaux, updatedBy));
    }

    public List<ExchangeRate> getHistoriqueTaux(Currency source, Currency cible) {
        checkPair(source, cible);
        return repository
                .findByFromCurrencyAndToCurrencyOrderByEffectiveAtDesc(source, cible);
    }

    private void checkPair(Currency source, Currency cible) {
        if (source == null || cible == null || source == cible) {
            throw new InvalidRateException("Paire de devises invalide");
        }
    }
}
