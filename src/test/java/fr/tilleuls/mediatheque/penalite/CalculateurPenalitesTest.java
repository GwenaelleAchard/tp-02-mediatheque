package fr.tilleuls.mediatheque.penalite;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculateurPenalitesTest {

    private static final LocalDate DATE_RETOUR_PREVU = LocalDate.of(2026, 3, 10);

    private final GrilleTarifaire grille;
    private final CalculateurPenalites calculateur;

    CalculateurPenalitesTest() {
        Map<TypeDocument, BigDecimal> tarifs = new EnumMap<>(TypeDocument.class);
        tarifs.put(TypeDocument.LIVRE, new BigDecimal("0.20"));
        tarifs.put(TypeDocument.BD, new BigDecimal("0.20"));
        tarifs.put(TypeDocument.DVD, new BigDecimal("0.30"));
        grille = new GrilleTarifaire(tarifs, new BigDecimal("5.00"), 3);
        calculateur = new CalculateurPenalites(grille);
    }

    private Emprunt emprunt(Categorie categorie, TypeDocument type) {
        Adherent adherent = new Adherent("A-0042", "Jeanne Martin", categorie);
        Document document = new Document("D-0001", "Un document", type);
        return new Emprunt(adherent, document,
                DATE_RETOUR_PREVU.minusDays(type.dureeEmpruntJours()), DATE_RETOUR_PREVU);
    }

    @Test
    void aucune_penalite_a_la_date_prevue() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.LIVRE), DATE_RETOUR_PREVU));
    }

    @Test
    void aucune_penalite_si_le_document_est_rendu_en_avance() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.LIVRE),
                        DATE_RETOUR_PREVU.minusDays(10)));
    }

    @Test
    void aucune_penalite_pendant_la_tolerance() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.LIVRE),
                        DATE_RETOUR_PREVU.plusDays(2)));
    }

    @Test
    void premier_jour_facturable_apres_la_tolerance() {
        assertEquals(new BigDecimal("0.20"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.LIVRE),
                        DATE_RETOUR_PREVU.plusDays(4)));
    }

    @Test
    void calcule_la_penalite_selon_le_nombre_de_jours_facturables() {
        assertEquals(new BigDecimal("1.00"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.LIVRE),
                        DATE_RETOUR_PREVU.plusDays(8)));
    }

    @Test
    void calcule_le_tarif_du_dvd() {
        assertEquals(new BigDecimal("1.50"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.DVD),
                        DATE_RETOUR_PREVU.plusDays(8)));
    }

    @Test
    void calcule_le_tarif_de_la_bd() {
        assertEquals(new BigDecimal("1.00"),
                calculateur.calculer(emprunt(Categorie.ETUDIANT, TypeDocument.BD),
                        DATE_RETOUR_PREVU.plusDays(8)));
    }

    @Test
    void un_enfant_ne_paie_jamais_de_penalite() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(emprunt(Categorie.ENFANT, TypeDocument.DVD),
                        DATE_RETOUR_PREVU.plusDays(60)));
    }

    @Test
    void la_penalite_est_plafonnee() {
        assertEquals(new BigDecimal("5.00"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.DVD),
                        DATE_RETOUR_PREVU.plusDays(60)));
    }

    @Test
    void le_montant_plafonne_est_arrondi_a_deux_decimales() {
        GrilleTarifaire grilleArrondie = new GrilleTarifaire(
                Map.of(TypeDocument.LIVRE, new BigDecimal("0.335")),
                new BigDecimal("100"),
                0);

        CalculateurPenalites calculateurArrondi = new CalculateurPenalites(grilleArrondie);
        BigDecimal montant = calculateurArrondi.calculer(
                emprunt(Categorie.ADULTE, TypeDocument.LIVRE), DATE_RETOUR_PREVU.plusDays(1));

        assertEquals(new BigDecimal("0.34"), montant);
    }

    @Test
    void les_jours_de_retard_incluent_le_jour_du_retour() {
        Emprunt emprunt = emprunt(Categorie.ADULTE, TypeDocument.LIVRE);

        assertEquals(1, CalculateurPenalites.joursDeRetard(emprunt, DATE_RETOUR_PREVU.plusDays(1)));
        assertEquals(4, CalculateurPenalites.joursDeRetard(emprunt, DATE_RETOUR_PREVU.plusDays(4)));
    }

    @Test
    void refuse_un_type_de_document_sans_tarif() {
        GrilleTarifaire grilleIncomplete = new GrilleTarifaire(
                Map.of(TypeDocument.LIVRE, new BigDecimal("0.20")),
                new BigDecimal("5.00"),
                3);

        CalculateurPenalites calculateurIncomplet = new CalculateurPenalites(grilleIncomplete);

        assertThrows(IllegalArgumentException.class,
                () -> calculateurIncomplet.calculer(emprunt(Categorie.ADULTE, TypeDocument.DVD),
                        DATE_RETOUR_PREVU.plusDays(10)));
    }

    @Test
    void MED201_mme_lefevre_trois_jours_de_retard_reste_sans_penalite() {
        Adherent martine = new Adherent("A-1187", "Martine Lefèvre", Categorie.ADULTE);
        Document petitPrince = new Document("D-PETIT-PRINCE", "Le Petit Prince", TypeDocument.LIVRE);
        Emprunt emprunt = new Emprunt(martine, petitPrince,
                LocalDate.of(2026, 9, 22), LocalDate.of(2026, 10, 13));

        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(emprunt, LocalDate.of(2026, 10, 16)));
    }

    @Test
    void trois_jours_de_retard_sont_exactement_a_la_limite_sans_penalite() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(emprunt(Categorie.ADULTE, TypeDocument.LIVRE),
                        DATE_RETOUR_PREVU.plusDays(3)));
    }
}
