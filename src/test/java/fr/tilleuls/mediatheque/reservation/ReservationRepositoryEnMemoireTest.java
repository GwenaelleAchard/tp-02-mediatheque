package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReservationRepositoryEnMemoireTest {

    @Test
    void duDocument_ne_retourne_que_le_document_demande() {
        ReservationRepositoryEnMemoire depot = new ReservationRepositoryEnMemoire();
        Adherent adherent = new Adherent("A-1", "Un adhérent", Categorie.ADULTE);
        Document premier = new Document("L-1", "Premier", TypeDocument.LIVRE);
        Document second = new Document("L-2", "Second", TypeDocument.LIVRE);

        Reservation reservationPremier = new Reservation(adherent, premier, LocalDate.of(2026, 11, 10));
        depot.enregistrer(reservationPremier);
        depot.enregistrer(new Reservation(adherent, second, LocalDate.of(2026, 11, 10)));

        assertEquals(java.util.List.of(reservationPremier), depot.duDocument("L-1"));
    }
}
