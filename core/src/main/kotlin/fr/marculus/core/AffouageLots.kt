package fr.marculus.core

import fr.marculus.core.model.ActionTige
import fr.marculus.core.model.Contexte
import fr.marculus.core.model.Tige

/**
 * Lots d'affouage : les tiges sont rangées, dans l'ordre du martelage, dans des lots dont le
 * volume compté ([volumes]) est borné par [Contexte.volumeMaxLotM3]. La tige qui atteint ou
 * dépasse la borne **ferme** son lot ; la suivante ouvre le lot d'après.
 *
 * Le lot d'une tige est **figé** sur elle au martelage (il a été dit à voix haute et marqué sur
 * l'arbre) : rien ici ne renumérote le passé. Seul l'état courant — lot ouvert et son cumul — est
 * dérivé du journal, avec les volumes et les annulations d'aujourd'hui.
 */
object AffouageLots {

    /**
     * Volumes **unitaires** d'une tige pour l'affouage : tige, houppier, et [lotM3], ce qui compte
     * dans le lot : la somme des parties cochées de son essence ([Contexte.partsLotDe]).
     */
    data class VolumesAffouage(val tigeM3: Double, val houppierM3: Double, val lotM3: Double, val vide: Boolean = false)

    /**
     * Tige et houppier sont ceux du cubage ([Cubage.volumesUnitaire]). Le lot compte la tige si elle
     * est cochée, plus le houppier s'il est coché (mission 026, décision de Pascal du 2026-11-10 ;
     * remplace « houppier seul s'il y en a un », 2026-10-24). Un houppier non calculable (part 0 en
     * Schaeffer, essence non couverte par EMERGE, tarif Aucun) vaut 0 : le cocher n'ajoute rien.
     */
    fun volumes(contexte: Contexte, tige: Tige): VolumesAffouage {
        val c = VolumesMartelage.cubage(contexte, tige)
        val parts = contexte.partsLotDe(tige.essence)
        val lot = (if (parts.tige) c.volumeTigeM3 else 0.0) + (if (parts.houppier) c.volumeHouppierM3 else 0.0)
        // vide : refus NEMETON ou hauteur à saisir : ni 0 ni compté au lot (exports : cellule vide).
        return VolumesAffouage(c.volumeTigeM3, c.volumeHouppierM3, lot, c.volumeVide)
    }

    /**
     * Bilan d'un lot : tiges et volumes (m³) **nets**, annulations déduites — tige, houppier et
     * [volumeM3], le volume compté au lot. [lot] null regroupe les tiges comptées sans lot (avant
     * que l'affouage soit coché).
     */
    data class BilanLot(
        val lot: Int?,
        val nbTiges: Int,
        val volumeM3: Double,
        val complet: Boolean,
        val volumeTigeM3: Double = 0.0,
        val volumeHouppierM3: Double = 0.0,
    )

    /**
     * Bilan par lot, dans l'ordre des numéros (les tiges sans lot en dernier). Calculé sur le
     * journal net ([JournalNet]) : une tige annulée ne compte dans aucun lot. Un lot vidé par
     * annulation n'apparaît plus.
     */
    fun bilan(contexte: Contexte, journal: List<Tige>): List<BilanLot> =
        JournalNet.tiges(journal)
            .filter { it.action == ActionTige.PLUS }
            // Un arbre refusé par NEMETON n'entre pas dans le décompte de tiges de son lot (décision sous délégation, 2026-12-19).
            .filterNot { VolumesMartelage.cubage(contexte, it).refus != null }
            .groupBy { it.lot }
            .map { (lot, tiges) ->
                val vols = tiges.map { volumes(contexte, it) to it.quantite }
                val v = vols.sumOf { (vt, n) -> vt.lotM3 * n }
                BilanLot(
                    lot = lot,
                    nbTiges = tiges.sumOf { it.quantite },
                    volumeM3 = v,
                    complet = lot != null && contexte.volumeMaxLotM3 > 0.0 && v >= contexte.volumeMaxLotM3,
                    volumeTigeM3 = vols.sumOf { (vt, n) -> vt.tigeM3 * n },
                    volumeHouppierM3 = vols.sumOf { (vt, n) -> vt.houppierM3 * n },
                )
            }
            .sortedWith(compareBy(nullsLast()) { it.lot })

    /** Lot ouvert et volume (m³ comptés au lot) déjà cumulé dedans. */
    data class Etat(val lot: Int, val cumulM3: Double)

    /**
     * Lot courant : le plus grand lot porté par une tige PLUS du journal, annulée ou non (1 si
     * aucune) — il ne redescend jamais — et le volume des tiges **nettes** ([JournalNet]) qui
     * portent ce lot : une seule règle d'annulation.
     */
    fun etat(contexte: Contexte, journal: List<Tige>): Etat {
        val lot = journal.filter { it.action == ActionTige.PLUS }.mapNotNull { it.lot }.maxOrNull()?.coerceAtLeast(1) ?: 1
        val cumul = JournalNet.tiges(journal)
            .filter { it.action == ActionTige.PLUS && it.lot == lot }
            .sumOf { volumes(contexte, it).lotM3 * it.quantite }
        return Etat(lot, cumul)
    }

    /**
     * La tige [nouvelle] (pas encore au journal, son lot déjà fixé) ferme-t-elle son lot ?
     * C'est elle qui fait atteindre ou dépasser la borne : on annonce alors « lot N complet ».
     */
    fun fermeLot(contexte: Contexte, journal: List<Tige>, nouvelle: Tige): Boolean {
        val lot = nouvelle.lot ?: return false
        if (contexte.volumeMaxLotM3 <= 0.0) return false
        val e = etat(contexte, journal + nouvelle)
        return e.lot == lot && e.cumulM3 >= contexte.volumeMaxLotM3
    }

    /** Lot où ira la prochaine tige : le lot courant, ou le suivant s'il a atteint la borne. */
    fun prochainLot(contexte: Contexte, journal: List<Tige>): Int {
        val e = etat(contexte, journal)
        return if (contexte.volumeMaxLotM3 > 0.0 && e.cumulM3 >= contexte.volumeMaxLotM3) e.lot + 1 else e.lot
    }
}
