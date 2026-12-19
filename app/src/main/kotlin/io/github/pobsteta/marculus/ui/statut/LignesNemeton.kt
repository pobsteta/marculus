package io.github.pobsteta.marculus.ui.statut

import fr.marculus.core.VolumesMartelage
import fr.marculus.core.nemeton.TarifNemeton
import io.github.pobsteta.marculus.R

/**
 * Une ligne de l'écran Statut pour une sortie NEMETON. [total] est `null` quand aucune tige n'a la sortie : l'écran
 * montre « — » et la mention du paquet, sans rien reconstruire. [partielle] : le total ne porte que sur [nbAvec] tiges
 * sur [nbTiges] (toutes les tiges NEMETON, refusées et sans hauteur comprises).
 */
internal data class LigneSortieNemeton(
    val libelle: Int,
    val total: Double?,
    val nbAvec: Int,
    val nbTiges: Int,
    val enTonnes: Boolean,
) {
    val partielle: Boolean get() = nbAvec < nbTiges
}

private val SORTIES_AFFICHEES = listOf(
    TarifNemeton.V_BOIS_FORT_TIGE to R.string.statut_nemeton_bois_fort_tige,
    TarifNemeton.V_BOIS_FORT_TOTAL to R.string.statut_nemeton_bois_fort_total,
    TarifNemeton.V_MENU_BOIS to R.string.statut_nemeton_menu_bois,
    TarifNemeton.V_AERIEN to R.string.statut_nemeton_aerien,
    TarifNemeton.BIOMASSE to R.string.statut_nemeton_biomasse,
    TarifNemeton.CARBONE to R.string.statut_nemeton_carbone,
)

/** Lignes des sorties NEMETON, dans l'ordre de l'écran ; vide sans tige NEMETON. */
internal fun lignesSortiesNemeton(volumes: VolumesMartelage.Totaux): List<LigneSortieNemeton> =
    SORTIES_AFFICHEES.mapNotNull { (cle, libelle) ->
        val s = volumes.sortiesNemeton[cle] ?: return@mapNotNull null
        LigneSortieNemeton(libelle, s.total.takeIf { s.nbAvec > 0 }, s.nbAvec, s.nbTiges, cle.endsWith("_t"))
    }
