package io.github.pobsteta.marculus.ui.contextes

import fr.marculus.core.Cubage
import fr.marculus.core.model.PartsLot
import fr.marculus.core.model.TarifCubage

/**
 * Le champ « % houppier » est-il affiché pour ce tarif ? Seuls les tarifs sans houppier propre (Schaeffer) en ont
 * l'usage : absent en Aucun, en EMERGE et en NEMETON, qui calculent le houppier (mission 289, après la 284).
 * Une part déjà saisie reste en base sans être utilisée ; repasser l'essence en Schaeffer la fait réapparaître.
 */
internal fun partHouppierAffichee(tarif: TarifCubage): Boolean =
    tarif != TarifCubage.AUCUN && tarif != TarifCubage.EMERGE && tarif != TarifCubage.NEMETON

/**
 * Les cases cochées d'une essence peuvent-elles ajouter du volume au lot ? Faux : l'écran dit
 * « Cette essence ne compte pas dans le lot » (mission 027, décision de Pascal du 2026-11-10).
 * Même lecture que [fr.marculus.core.AffouageLots.volumes] : la tige vaut 0 en tarif Aucun, et le
 * houppier vaut 0 en Schaeffer à part 0 % ou vide, en EMERGE sur une essence non couverte
 * ([Cubage.estCouverteEmerge]), en Aucun. [partPourcent] : la saisie, en %, telle qu'à l'écran.
 */
internal fun compteAuLot(essence: String, tarif: TarifCubage, parts: PartsLot, partPourcent: String): Boolean {
    if (tarif == TarifCubage.AUCUN) return false
    if (parts.tige) return true
    if (!parts.houppier) return false
    return when {
        tarif == TarifCubage.EMERGE -> Cubage.estCouverteEmerge(essence)
        tarif == TarifCubage.NEMETON -> true // houppier = bois fort total − tige ; la part en % ne s'applique pas
        else -> {
            val p = partPourcent.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
            p / 100.0 > 0.0
        }
    }
}
