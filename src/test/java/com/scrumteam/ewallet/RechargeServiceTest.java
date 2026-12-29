package com.scrumteam.ewallet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RechargeServiceTest {

    private RechargeRequestRepository rechargeRepository;
    private WalletRepository walletRepository;
    private UserRepository userRepository;

    private RechargeService rechargeService;

    private User client;
    private User admin;
    private Wallet wallet;
    private RechargeRequest demande;

    @BeforeEach
    void setUp() {

        // Simulation des repositories.
        rechargeRepository = mock(RechargeRequestRepository.class);
        walletRepository = mock(WalletRepository.class);
        userRepository = mock(UserRepository.class);

        rechargeService = new RechargeService(
            rechargeRepository,
            walletRepository,
            userRepository
        );

        // Simulation d'un client actif.
        client = mock(User.class);

        when(client.getId()).thenReturn(1L);
        when(client.getRole()).thenReturn(Role.CLIENT);
        when(client.getStatus()).thenReturn(UserStatus.ACTIVE);

        // Simulation d'un administrateur actif.
        admin = mock(User.class);

        when(admin.getRole()).thenReturn(Role.ADMIN);
        when(admin.getStatus()).thenReturn(UserStatus.ACTIVE);

        // Simulation du portefeuille du client.
        wallet = mock(Wallet.class);

        when(wallet.getId()).thenReturn(1L);
        when(wallet.getUser()).thenReturn(client);
        when(wallet.getCurrency()).thenReturn(Currency.XAF);
        when(wallet.getBalance())
            .thenReturn(new BigDecimal("250000"));

        // Simulation d'une demande de recharge.
        demande = mock(RechargeRequest.class);

        when(demande.getWallet()).thenReturn(wallet);
        when(demande.getAmount())
            .thenReturn(new BigDecimal("50000"));

        when(demande.getStatus())
            .thenReturn(RechargeStatus.EN_ATTENTE);

        // Configuration des recherches.
        when(userRepository.findByEmailOrUsername("amina"))
            .thenReturn(Optional.of(client));

        when(userRepository.findByEmailOrUsername("admin"))
            .thenReturn(Optional.of(admin));

        // Simulation de la recherche de l'identifiant du portefeuille.
        when(walletRepository.findWalletId(
                1L, Currency.XAF))
            .thenReturn(Optional.of(1L));

        when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

        when(rechargeRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(demande));
    }

    /**
     * Une demande ne doit pas modifier immédiatement le solde.
     */
    @Test
    void demanderRechargeSansModifierSolde() {

        when(rechargeRepository.save(any(RechargeRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        RechargeRequest resultat =
            rechargeService.demanderRecharge(
                "amina",
                Currency.XAF,
                new BigDecimal("50000")
            );

        assertEquals(
            RechargeStatus.EN_ATTENTE,
            resultat.getStatus()
        );

        assertEquals(
            0,
            resultat.getAmount()
                .compareTo(new BigDecimal("50000"))
        );

        verify(wallet, never()).setBalance(any());
        verify(walletRepository, never()).save(any());
    }

    /**
     * Une approbation doit créditer le montant demandé.
     */
    @Test
    void approuverRechargeAugmenteSolde() {

        rechargeService.approuverRecharge(1L, "admin");

        verify(wallet).setBalance(
            new BigDecimal("300000")
        );

        verify(demande).traiter(
            RechargeStatus.APPROUVEE,
            admin
        );

        verify(walletRepository).save(wallet);
        verify(rechargeRepository).save(demande);
    }

    /**
     * Un refus ne doit pas modifier le solde.
     */
    @Test
    void refuserRechargeSansModifierSolde() {

        rechargeService.refuserRecharge(1L, "admin");

        verify(demande).traiter(
            RechargeStatus.REFUSEE,
            admin
        );

        verify(wallet, never()).setBalance(any());
        verify(walletRepository, never()).save(any());
    }

    /**
     * Une demande approuvée ne peut pas être approuvée à nouveau.
     */
    @Test
    void interdireDoubleApprobation() {

        when(demande.getStatus())
            .thenReturn(RechargeStatus.APPROUVEE);

        assertThrows(
            IllegalStateException.class,
            () -> rechargeService.approuverRecharge(1L, "admin")
        );

        verify(wallet, never()).setBalance(any());
    }

    /**
     * Une demande refusée ne peut plus être approuvée.
     */
    @Test
    void interdireApprobationApresRefus() {

        when(demande.getStatus())
            .thenReturn(RechargeStatus.REFUSEE);

        assertThrows(
            IllegalStateException.class,
            () -> rechargeService.approuverRecharge(1L, "admin")
        );

        verify(wallet, never()).setBalance(any());
    }

    /**
     * Un client ne peut pas approuver sa propre demande.
     */
    @Test
    void interdireApprobationParClient() {

        assertThrows(
            IllegalStateException.class,
            () -> rechargeService.approuverRecharge(1L, "amina")
        );

        verify(wallet, never()).setBalance(any());
    }

    /**
     * Un montant négatif doit être rejeté.
     */
    @Test
    void refuserMontantNegatif() {

        assertThrows(
            IllegalArgumentException.class,
            () -> rechargeService.demanderRecharge(
                "amina",
                Currency.XAF,
                new BigDecimal("-5000")
            )
        );

        verify(rechargeRepository, never()).save(any());
    }

    /**
     * Un montant nul doit être rejeté.
     */
    @Test
    void refuserMontantZero() {

        assertThrows(
            IllegalArgumentException.class,
            () -> rechargeService.demanderRecharge(
                "amina",
                Currency.XAF,
                BigDecimal.ZERO
            )
        );

        verify(rechargeRepository, never()).save(any());
    }

    /**
     * Un client inactif ne peut pas demander de recharge.
     */
    @Test
    void interdireRechargeClientInactif() {

        when(client.getStatus())
            .thenReturn(UserStatus.INACTIVE);

        assertThrows(
            IllegalStateException.class,
            () -> rechargeService.demanderRecharge(
                "amina",
                Currency.XAF,
                new BigDecimal("50000")
            )
        );

        verify(rechargeRepository, never()).save(any());
    }

    /**
     * Une demande inexistante ne peut pas être approuvée.
     */
    @Test
    void refuserDemandeInexistante() {

        when(rechargeRepository.findByIdForUpdate(99L))
            .thenReturn(Optional.empty());

        assertThrows(
            IllegalArgumentException.class,
            () -> rechargeService.approuverRecharge(99L, "admin")
        );

        verify(wallet, never()).setBalance(any());
    }
}