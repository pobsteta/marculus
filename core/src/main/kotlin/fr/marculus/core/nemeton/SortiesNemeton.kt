package fr.marculus.core.nemeton

/**
 * Résultat NEMETON d'un arbre (missions 039 et 281, paquet 0.5.1).
 *
 * @property valeurs clé = nom de sortie du jeu de contrôle (jusqu'à 10 sorties, voir [TarifNemeton.SORTIES]) ; une
 *   sortie qui n'existe pas pour l'essence est absente, jamais 0 ; vide si [refus].
 * @property alerte texte(s) « hors domaine : … » du paquet, séparés par « ; » ; `null` dans le domaine. Les valeurs
 *   sont alors calculées, l'écran doit alerter.
 * @property refus texte de refus du paquet (D, H ou essence non couverte) ; `null` si un calcul a eu lieu.
 * @property incoherence texte du paquet quand la tige d'un résineux dépasse son aérien hors domaine (ni bois fort
 *   total ni menu bois) ; `null` sinon.
 * @property essence essence réellement utilisée après repli (nom du paquet) ; vide pour RDV.
 * @property niveauRepli `essence`, `genre` ou `classe` : niveau du repli D5 qui a donné [essence].
 * @property version version du paquet (clé `version` du manifeste), qui voyage avec chaque calcul.
 */
data class SortiesNemeton(
    val valeurs: Map<String, Double>,
    val alerte: String?,
    val refus: String?,
    val incoherence: String?,
    val essence: String,
    val niveauRepli: String,
    val version: String,
) {
    /** L'arbre sort du domaine de calage (au moins un motif d'alerte). */
    val horsDomaine: Boolean get() = alerte != null
}
