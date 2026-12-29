package com.scrumteam.ewallet.service.rate;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.exception.InvalidRateException;
import com.scrumteam.ewallet.model.ExchangeRate;
import com.scrumteam.ewallet.repository.ExchangeRateRepository;
import com.scrumteam.ewallet.service.calcul.MoneyUtils;
import com.scrumteam.ewallet.web.ExchangeRateView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ExchangeRateService {

    private final ExchangeRateRepository repository;

    public ExchangeRateService(ExchangeRateRepository repository) {
        this.repository = repository;
    }

    /** Retourne le taux actif pour 1 source = rate cible. */
    @Transactional(readOnly = true)
    public BigDecimal getTaux(Currency source, Currency cible) {
        if (source == null || cible == null) {
            throw new InvalidRateException("Paire de devises invalide.");
        }
        if (source == cible) {
            return BigDecimal.ONE;
        }

        Optional<BigDecimal> direct = findActiveRate(source, cible);
        if (direct.isPresent()) {
            return direct.get();
        }

        Optional<BigDecimal> inverse = findActiveRate(cible, source);
        if (inverse.isPresent()) {
            return BigDecimal.ONE.divide(
                    inverse.get(),
                    MoneyUtils.CALCULATION_SCALE,
                    MoneyUtils.ROUNDING_MODE
            );
        }

        if (source != Currency.XAF && cible != Currency.XAF) {
            Optional<BigDecimal> sourceEnXaf = findActiveRate(source, Currency.XAF);
            Optional<BigDecimal> cibleEnXaf = findActiveRate(cible, Currency.XAF);
            if (sourceEnXaf.isPresent() && cibleEnXaf.isPresent()) {
                return sourceEnXaf.get().divide(
                        cibleEnXaf.get(),
                        MoneyUtils.CALCULATION_SCALE,
                        MoneyUtils.ROUNDING_MODE
                );
            }
        }

        throw new InvalidRateException("Aucun taux disponible pour " + source + " vers " + cible + ".");
    }

    /** Retourne le nombre de XAF pour 1 unité de devise étrangère (null si XAF). */
    @Transactional(readOnly = true)
    public BigDecimal getTauxXafParUnite(Currency devise) {
        if (devise == null || devise == Currency.XAF) {
            return null;
        }
        return getTaux(devise, Currency.XAF);
    }

    /** Retourne la carte des taux en XAF pour USD et EUR (utilisée par les écrans). */
    @Transactional(readOnly = true)
    public Map<String, BigDecimal> getRatesInXaf() {
        Map<String, BigDecimal> taux = new LinkedHashMap<>();
        for (Currency devise : Currency.values()) {
            if (devise != Currency.XAF) {
                taux.put(devise.name(), getTaux(devise, Currency.XAF));
            }
        }
        return taux;
    }

    /**
     * Retourne les taux de conversion réellement utilisés
     * par le backend pour chaque paire de devises.
     */
    @Transactional(readOnly = true)
    public Map<String, BigDecimal> getTauxConversion() {

        Map<String, BigDecimal> taux = new LinkedHashMap<>();

        for (Currency source : Currency.values()) {
            for (Currency cible : Currency.values()) {

                String cle = source.name() + "_" + cible.name();

                taux.put(cle, getTaux(source, cible));
            }
        }

        return taux;
    }

    @Transactional
    public ExchangeRate modifierTaux(Currency source, Currency cible,
                                     BigDecimal nouveauTaux, String updatedBy) {
        return modifierTaux(source, cible, nouveauTaux, LocalDateTime.now(), updatedBy);
    }

    /** Enregistre une nouvelle ligne de taux (conserve l'historique). */
    @Transactional
    public ExchangeRate modifierTaux(Currency source, Currency cible,
                                     BigDecimal nouveauTaux, LocalDateTime dateEffet,
                                     String updatedBy) {
        checkPair(source, cible);
        if (nouveauTaux == null || nouveauTaux.signum() <= 0) {
            throw new InvalidRateException("Le taux doit être strictement positif.");
        }
        LocalDateTime effective = dateEffet != null ? dateEffet : LocalDateTime.now();
        return repository.save(new ExchangeRate(source, cible, nouveauTaux, effective, updatedBy));
    }

    @Transactional(readOnly = true)
    public List<ExchangeRate> getHistoriqueTaux(Currency source, Currency cible) {
        checkPair(source, cible);
        return repository.findByFromCurrencyAndToCurrencyOrderByEffectiveAtDescIdDesc(source, cible);
    }

    @Transactional(readOnly = true)
    public List<ExchangeRateView> getTousLesTaux() {
        return repository.findAllByOrderByEffectiveAtDescIdDesc().stream()
                .map(r -> new ExchangeRateView(
                        r.getId(),
                        r.getFromCurrency(),
                        r.getToCurrency(),
                        r.getRate(),
                        r.getEffectiveAt(),
                        r.getUpdatedBy()))
                .toList();
    }

    // Recherche uniquement les taux dont la date d'effet est atteinte.
    private Optional<BigDecimal> findActiveRate(
            Currency source, Currency cible) {

        LocalDateTime now = LocalDateTime.now();

        return repository
                .findFirstByFromCurrencyAndToCurrencyAndEffectiveAtLessThanEqualOrderByEffectiveAtDescIdDesc(
                        source, cible, now)
                .map(ExchangeRate::getRate);
    }

    private void checkPair(Currency source, Currency cible) {
        if (source == null || cible == null || source == cible) {
            throw new InvalidRateException("La devise source et la devise cible doivent être différentes.");
        }
    }
}
