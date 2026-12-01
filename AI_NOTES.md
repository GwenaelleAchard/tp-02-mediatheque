# AI_NOTES

Nom :
Outil(s) d'IA utilisé(s) : GitHub Copilot

## MED-201 - La pénalité de Mme Lefèvre

**Étape 1 (tests à partir du code)**
- Prompt : tests JUnit proposés à partir de `CalculateurPenalites.java`.
- Résultat des tests : les tests reflétaient l'ancienne règle du code (`joursFacturables <= 0`) et ne détec­taient pas le décalage d'un jour.

**Étape 2 (tests à partir de la spécification)**
- Prompt : tests JUnit à partir de la tolérance de 3 jours et des signatures publiques seulement.
- Résultat des tests : le cas Mme Lefèvre produit 0 € après correction ; il aurait été rouge avec l'ancien calcul.

**Pourquoi les tests de l'étape 1 étaient verts :** Ils déduisaient leurs valeurs attendues de l'implémentation ou des valeurs déjà codées, sans vérifier les règles métier. Ils testaient une erreur contre elle-même.

## MED-202 - Mesurer la force des tests

| | Avant | Après |
|---|---|---|
| Couverture de lignes | mesure de départ à relever dans le rapport initial | 97 % sur les classes mutées |
| Score de mutation | 93 % après l'implémentation initiale | 98 % |

**Mutants survivants**

| Classe, ligne | Mutant | Tué par quel test, ou pourquoi il ne peut pas l'être |
|---|---|---|
| `CalculateurPenalites`, `joursFacturables <= 0` | changed conditional boundary | Cas exactement à 3 jours de retard ajouté ; traite la frontière où 3 jours reste toléré. |
| `EmpruntRepositoryEnMemoire`, filtre adhérent | replaced boolean return with true | Test avec deux adhérents et un adhérent inconnu ajouté. |
| `ServiceReservation`, filtre en cours | replaced boolean return / negate conditional | Test enfant avec une réservation disponible ajouté ; plusieurs statuts sont maintenant observés. |
| `ServiceReservation`, filtre attente | replaced boolean return with true | Test « une réservation disponible n'est pas remise à nouveau disponible » ajouté. |

**Test proposé par l'IA, modifié ou rejeté :** Le test IA initial pour R5 supposait que redemander `documentRendu` pouvait replacer la réservation disponible. J'ai rejeté cette hypothèse hors spécification : le test vérifie maintenant qu'aucune nouvelle mise à disposition n'a lieu.

## MED-203 - Les réservations

**Cas listés sans IA**

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| R1 | document emprunté accepté ; document disponible refusé | nominal / erreur |
| R2 | même document réservé deux fois | erreur |
| R3 | quota adulte 3 ; quota enfant 1 ; réservation disponible compte en cours | limite / erreur |
| R4 | file de deux réservations | nominal |
| R5 | plus ancienne mise à disposition | nominal |
| R6 | dimanche 22/11 reporté au mardi 24/11 | limite |
| R7 | rendu sans réservation | limite |
| R8 | retrait valable inclusivement, expiration le lendemain | limite |
| R9 | expiration du premier puis disponibilité du suivant | nominal |

**Comparaison avec les tests générés par l'IA**
- Trouvés par l'IA, pas par moi : date limite d'un retrait pendant les jours de fermeture.
- Trouvés par moi, pas par l'IA : limite exacte du nombre de réservations enfant/adulte et exemple complet.
- Règles supposées par l'IA, absentes de la spécification : aucune règle supplémentaire n'a été acceptée sans validation ; les suppositions ont été corrigées ou retirées.

**Décisions validées par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| Une réservation disponible compte-t-elle comme « en cours » pour R3 ? | On considère qu'elle compte : elle doit consommer le quota jusqu'à son retrait ou expiration. |
| Après R8, une date limite de R9 est-elle calculée depuis le jour d'expiration ou depuis l'ancienne date ? | Depuis le jour d'expiration, puis application du report au mardi si dimanche/lundi. |

## MED-204 - Quality gate de mutation

- Score mesuré : 98 % (78 mutants tués sur 80).
- Seuil choisi, et pourquoi : 90 %. C'est au-dessus du niveau initial observé, exigeant sans prétendre atteindre 100 % à cause des mutants équivalents ou de coût disproportionné.
- Score de la Pull Request de preuve : à mesurer sur la PR qui supprime tous les `assertEquals` de `ServiceReservationTest`.

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué : non réalisé.
- Avec instructions, Copilot a trouvé / manqué : non réalisé.
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ? À tester.
- Une approbation de Copilot doit-elle compter pour merger ? Non, elle reste indicative ; seuls les tests, la revue humaine et les règles du dépôt décident du merge.
