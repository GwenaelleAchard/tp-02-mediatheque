package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepositoryEnMemoire;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.StatutReservation;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceReservationTest {

    private final ReservationRepositoryEnMemoire reservations = new ReservationRepositoryEnMemoire();
    private final EmpruntRepositoryEnMemoire emprunts = new EmpruntRepositoryEnMemoire();

    private Adherent adulte(String numero) {
        return new Adherent(numero, "Adherent " + numero, Categorie.ADULTE);
    }

    private Adherent enfant(String numero) {
        return new Adherent(numero, "Enfant " + numero, Categorie.ENFANT);
    }

    private Document livre(String code) {
        return new Document(code, "Livre " + code, TypeDocument.LIVRE);
    }

    private Clock clock(LocalDate date) {
        return Clock.fixed(date.atStartOfDay(ZoneId.of("Europe/Paris")).toInstant(), ZoneId.of("Europe/Paris"));
    }

    private ServiceReservation service(LocalDate date) {
        return new ServiceReservation(reservations, emprunts, clock(date));
    }

    private void emprunter(Adherent adherent, Document document, LocalDate date) {
        emprunts.enregistrer(new Emprunt(adherent, document, date.minusDays(21), date.plusDays(21)));
    }

    @Test
    void R1_refuse_un_document_non_emprunte() {
        Document document = livre("L-1");

        ReservationRefuseeException erreur = assertThrows(ReservationRefuseeException.class,
                () -> service(LocalDate.of(2026, 11, 10)).reserver(adulte("A-1"), document));

        assertTrue(erreur.getMessage().contains("pas actuellement emprunté"));
    }

    @Test
    void R1_accepte_un_document_actuellement_emprunte() {
        Adherent emprunteur = adulte("A-0");
        Adherent reservant = adulte("A-1");
        Document document = livre("L-1");
        emprunter(emprunteur, document, LocalDate.of(2026, 11, 1));

        Reservation reservation = service(LocalDate.of(2026, 11, 10)).reserver(reservant, document);

        assertEquals(StatutReservation.EN_ATTENTE, reservation.statut());
        assertEquals(LocalDate.of(2026, 11, 10), reservation.dateReservation());
    }

    @Test
    void R2_refuse_un_double_reservation_sur_un_meme_document() {
        Adherent adherent = adulte("A-1");
        Document document = livre("L-1");
        emprunter(adulte("A-0"), document, LocalDate.of(2026, 11, 1));
        service(LocalDate.of(2026, 11, 10)).reserver(adherent, document);

        assertThrows(ReservationRefuseeException.class,
                () -> service(LocalDate.of(2026, 11, 11)).reserver(adherent, document));
    }

    @Test
    void R3_adulte_limite_a_trois_reservations_en_cours() {
        Adherent adherent = adulte("A-1");
        for (int i = 1; i <= 3; i++) {
            Document document = livre("L-" + i);
            emprunter(adulte("A-0"), document, LocalDate.of(2026, 11, 1));
            service(LocalDate.of(2026, 11, 10)).reserver(adherent, document);
        }

        Document quatrième = livre("L-4");
        emprunter(adulte("A-0"), quatrième, LocalDate.of(2026, 11, 1));
        assertThrows(ReservationRefuseeException.class,
                () -> service(LocalDate.of(2026, 11, 11)).reserver(adherent, quatrième));
    }

    @Test
    void R3_enfant_limite_a_une_reservation_en_cours() {
        Adherent enfant = enfant("E-1");
        Document premier = livre("L-1");
        emprunter(adulte("A-0"), premier, LocalDate.of(2026, 11, 1));
        service(LocalDate.of(2026, 11, 10)).reserver(enfant, premier);

        Document second = livre("L-2");
        emprunter(adulte("A-0"), second, LocalDate.of(2026, 11, 1));
        assertThrows(ReservationRefuseeException.class,
                () -> service(LocalDate.of(2026, 11, 11)).reserver(enfant, second));
    }

    @Test
    void R3_compte_aussi_une_reservation_disponible() {
        Adherent enfant = enfant("E-1");
        Document premier = livre("L-1");
        emprunter(adulte("A-0"), premier, LocalDate.of(2026, 11, 1));
        service(LocalDate.of(2026, 11, 10)).reserver(enfant, premier);
        service(LocalDate.of(2026, 11, 19)).documentRendu(premier);

        Document second = livre("L-2");
        emprunter(adulte("A-0"), second, LocalDate.of(2026, 11, 1));
        assertThrows(ReservationRefuseeException.class,
                () -> service(LocalDate.of(2026, 11, 20)).reserver(enfant, second));
    }

    @Test
    void R4_reservations_du_meme_document_sont_servies_dans_lordre() {
        Document document = livre("L-1");
        emprunter(adulte("A-0"), document, LocalDate.of(2026, 11, 1));
        Adherent petit = adulte("A-1");
        Adherent leroy = adulte("A-2");

        Reservation premier = service(LocalDate.of(2026, 11, 10)).reserver(petit, document);
        Reservation second = service(LocalDate.of(2026, 11, 12)).reserver(leroy, document);

        assertEquals(premier, service(LocalDate.of(2026, 11, 19)).documentRendu(document).orElseThrow());
        assertEquals(StatutReservation.DISPONIBLE, premier.statut());
        assertEquals(StatutReservation.EN_ATTENTE, second.statut());
    }

    @Test
    void R5_R6_document_rendu_met_la_plus_ancienne_reservation_disponible_avec_deadline_reportee() {
        Document document = livre("Misérables");
        emprunter(adulte("A-0"), document, LocalDate.of(2026, 11, 1));
        Reservation petit = service(LocalDate.of(2026, 11, 10)).reserver(adulte("A-1"), document);

        Reservation disponible = service(LocalDate.of(2026, 11, 19)).documentRendu(document).orElseThrow();

        assertEquals(petit, disponible);
        assertEquals(StatutReservation.DISPONIBLE, disponible.statut());
        assertEquals(LocalDate.of(2026, 11, 24), disponible.dateLimiteRetrait());
    }

    @Test
    void R5_une_reservation_disponible_n_est_pas_remise_a_nouveau_disponible() {
        Document document = livre("L-1");
        emprunter(adulte("A-0"), document, LocalDate.of(2026, 11, 1));
        service(LocalDate.of(2026, 11, 10)).reserver(adulte("A-1"), document);
        service(LocalDate.of(2026, 11, 19)).documentRendu(document);

        assertTrue(service(LocalDate.of(2026, 11, 20)).documentRendu(document).isEmpty());
    }

    @Test
    void R7_document_rendu_sans_reservation_reste_sans_resultat() {
        Document document = livre("L-1");

        assertTrue(service(LocalDate.of(2026, 11, 19)).documentRendu(document).isEmpty());
    }

    @Test
    void R8_reservation_disponible_reste_valable_a_sa_date_limite_incluse() {
        Document document = livre("L-1");
        emprunter(adulte("A-0"), document, LocalDate.of(2026, 11, 1));
        service(LocalDate.of(2026, 11, 10)).reserver(adulte("A-1"), document);
        Reservation disponible = service(LocalDate.of(2026, 11, 19)).documentRendu(document).orElseThrow();

        assertEquals(List.of(), service(LocalDate.of(2026, 11, 24)).expirerReservations());
        assertEquals(StatutReservation.DISPONIBLE, disponible.statut());
    }

    @Test
    void R8_reservation_disponible_expire_le_lendemain() {
        Document document = livre("L-1");
        emprunter(adulte("A-0"), document, LocalDate.of(2026, 11, 1));
        service(LocalDate.of(2026, 11, 10)).reserver(adulte("A-1"), document);
        Reservation disponible = service(LocalDate.of(2026, 11, 19)).documentRendu(document).orElseThrow();

        List<Reservation> expirees = service(LocalDate.of(2026, 11, 25)).expirerReservations();

        assertEquals(List.of(disponible), expirees);
        assertEquals(StatutReservation.EXPIREE, disponible.statut());
    }

    @Test
    void R9_exemple_complet_expiration_puis_reservation_suivante() {
        Document document = livre("Les Misérables");
        Adherent dupont = adulte("A-0");
        Adherent petit = adulte("A-1");
        Adherent leroy = adulte("A-2");
        emprunter(dupont, document, LocalDate.of(2026, 10, 20));

        Reservation reservePetit = service(LocalDate.of(2026, 11, 10)).reserver(petit, document);
        Reservation reserveLeroy = service(LocalDate.of(2026, 11, 12)).reserver(leroy, document);

        Reservation premierDisponible = service(LocalDate.of(2026, 11, 19)).documentRendu(document).orElseThrow();
        assertEquals(reservePetit, premierDisponible);
        assertEquals(LocalDate.of(2026, 11, 24), premierDisponible.dateLimiteRetrait());

        List<Reservation> expirees = service(LocalDate.of(2026, 11, 25)).expirerReservations();

        assertEquals(List.of(reservePetit), expirees);
        assertEquals(StatutReservation.EXPIREE, reservePetit.statut());
        assertEquals(StatutReservation.DISPONIBLE, reserveLeroy.statut());
        assertEquals(LocalDate.of(2026, 11, 28), reserveLeroy.dateLimiteRetrait());
        assertFalse(reserveLeroy.statut() == StatutReservation.EN_ATTENTE);
    }
}
