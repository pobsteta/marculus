package fr.marculus.core

import fr.marculus.core.nemeton.NemetonEmbarque
import fr.marculus.core.nemeton.SortiesNemeton
import fr.marculus.core.nemeton.TarifNemeton

import fr.marculus.core.model.ActionTige
import fr.marculus.core.model.Contexte
import fr.marculus.core.model.TarifCubage
import fr.marculus.core.model.Tige

/**
 * Volumes d'un martelage, tels que l'écran Statut les affiche et que les exports (`.marsync`,
 * CSV format 3) les transmettent : Marculus est la **seule source** de ces chiffres.
 *
 * **Annulation** : elle retire, dans la même case (essence × classe), les dernières tiges
 * comptées avant elle et pas encore annulées — donc **leur** volume. Elle est saisie sans
 * hauteur : en EMERGE, lui calculer un volume propre retirerait 0 m³ et laisserait le volume de
 * la tige annulée dans le total. Une annulation sans tige à retirer (journal fusionné dans le
 * désordre) retire le volume calculé sur sa propre saisie.
 */
object VolumesMartelage {

    /** Méthode de cubage effectivement appliquée à une tige (clé `cubage` des exports). */
    object Methode {
        const val AUCUN = "AUCUN"
        const val EMERGE = "EMERGE"
        const val NON_CUBABLE = "NON_CUBABLE"
        const val NEMETON = "NEMETON"
        /** EMERGE sans hauteur : CLÉ du motif (le texte traduit est la ressource `statut_motif_emerge_non_calcule` de :app) de la ligne « N tiges sans volume » (règle 3, ADR 0012). */
        const val MOTIF_EMERGE_NON_CALCULE = "EMERGE_NON_CALCULE"
        fun schaeffer(tarif: TarifCubage, numero: Int) = "${tarif.name}:$numero"
        fun forme(f: Double) = "FORME:$f"
    }

    /**
     * Valeurs **unitaires** d'une tige (pour une tige, avant multiplication par `quantite`).
     * [volumeBoisFortTotalM3] = tige + houppier (découpe 7 cm) ; [volumeAerienTotalM3] = volume aérien
     * total EMERGE (sans découpe), 0 hors méthode EMERGE.
     */
    data class CubageTige(
        val volumeTigeM3: Double,
        val volumeHouppierM3: Double,
        val volumeBoisFortTotalM3: Double,
        val volumeAerienTotalM3: Double,
        val surfaceTerriereM2: Double,
        val cubage: String,
        /** Sorties du paquet NEMETON (mission 283) ; `null` hors méthode NEMETON. */
        val nemeton: SortiesNemeton? = null,
        /** NEMETON, hauteur pas encore saisie : « hauteur à saisir », sans volume, sans refus (décision de Pascal, 2026-12-19). */
        val sansHauteur: Boolean = false,
    ) {
        /** Aucun volume du tout : refus du paquet ou hauteur à saisir. Les exports et l'écran montrent « vide », jamais 0. */
        val volumeVide: Boolean get() = refus != null || sansHauteur
        /** La sortie [sortie] du paquet manque pour cette tige (jamais reconstruite). */
        private fun manque(vararg sorties: String) = volumeVide || (nemeton != null && sorties.any { it !in nemeton.valeurs })
        val tigeVide: Boolean get() = manque(TarifNemeton.V_BOIS_FORT_TIGE)
        val boisFortTotalVide: Boolean get() = manque(TarifNemeton.V_BOIS_FORT_TOTAL)
        val houppierVide: Boolean get() = manque(TarifNemeton.V_BOIS_FORT_TIGE, TarifNemeton.V_BOIS_FORT_TOTAL)
        val aerienVide: Boolean get() = manque(TarifNemeton.V_AERIEN)
        /**
         * Sorties par arbre du format 11 (mission 284) : `null` hors NEMETON, pour une tige refusée ou sans hauteur, et quand le
         * paquet ne fournit pas la sortie (Autres_feuillus : ni biomasse ni carbone). Jamais 0, jamais reconstruite.
         */
        private fun sortie(cle: String): Double? = if (volumeVide) null else nemeton?.valeurs?.get(cle)
        val menuBoisM3: Double? get() = sortie(TarifNemeton.V_MENU_BOIS)
        val biomasseAerienneT: Double? get() = sortie(TarifNemeton.BIOMASSE)
        val carboneAerienT: Double? get() = sortie(TarifNemeton.CARBONE)
        /** Alerte(s) du paquet à montrer sur la tige : « hors domaine » et incohérence déclarée. */
        val alerteNemeton: String? get() = nemeton?.let { listOfNotNull(it.alerte, it.incoherence).joinToString(" ; ").ifEmpty { null } }
        /** Motif de refus du paquet NEMETON : la tige est gardée, comptée, sans volume. */
        val refus: String? get() = nemeton?.refus
        val nonCubee: Boolean get() = cubage == Methode.NON_CUBABLE || refus != null
        /** Motif « sans volume » : texte du paquet (refus NEMETON) ou « non calculé » d'EMERGE ; `null` si la tige a un volume ou attend sa hauteur. */
        val motifSansVolume: String? get() = refus ?: if (cubage == Methode.NON_CUBABLE) Methode.MOTIF_EMERGE_NON_CALCULE else null
        /** Porteuse d'un volume aérien total : EMERGE, ou NEMETON qui donne cette sortie. */
        val aerien: Boolean get() =
            cubage == Methode.EMERGE || (nemeton != null && refus == null && TarifNemeton.V_AERIEN in nemeton.valeurs)
    }

    /**
     * Somme d'une sortie NEMETON sur les seules tiges qui l'ont : [nbAvec] sur [nbTiges] tiges cubées par NEMETON
     * (décision de Pascal, 2026-12-18 : « bois fort tige sur 120 tiges sur 180 »). Une sortie absente n'est jamais reconstruite.
     */
    data class SommeSortie(val total: Double, val nbAvec: Int, val nbTiges: Int) {
        val partielle: Boolean get() = nbAvec < nbTiges
    }

    /** Totaux **nets** d'un contexte, annulations déduites. */
    data class Totaux(
        val volumeTigeM3: Double,
        val volumeHouppierM3: Double,
        val volumeBoisFortTotalM3: Double,
        val volumeAerienTotalM3: Double,
        val surfaceTerriereM2: Double,
        val nbTigesNonCubees: Int,
        /**
         * Tiges nettes cubées par EMERGE : seules elles entrent dans [volumeAerienTotalM3] (contexte mixte
         * EMERGE + Schaeffer : somme EMERGE seule, signalée « sur [nbTiges] »).
         */
        val nbTigesAerien: Int = 0,
        /** Toutes les tiges nettes, cubées ou non. */
        val nbTiges: Int = 0,
        /** NEMETON : somme de chaque sortie du paquet sur les tiges qui l'ont (voir [SommeSortie]) ; vide sans NEMETON. */
        val sortiesNemeton: Map<String, SommeSortie> = emptyMap(),
        /** NEMETON et autres tiges sans volume : motif (texte du paquet) → nombre de tiges nettes. */
        val motifsSansVolume: Map<String, Int> = emptyMap(),
        /** Versions du paquet NEMETON ayant servi (une seule en pratique). */
        val versionsNemeton: Set<String> = emptySet(),
        /** NEMETON : tiges nettes dont la hauteur est à saisir (ligne à part, hors refus). */
        val nbTigesSansHauteur: Int = 0,
    )

    /** Cubage d'une tige sur **sa propre saisie** (classe, essence, hauteur), avec le tarif de son essence. */
    fun cubage(contexte: Contexte, tige: Tige): CubageTige {
        val g = Cubage.surfaceTerriereUnitaire(contexte, tige.classe)
        val t = Cubage.tarifDe(contexte, tige.essence)
        if (t.tarif == TarifCubage.NEMETON) {
            if (!Cubage.hauteurSaisie(tige.hauteurTexte)) {
                return CubageTige(0.0, 0.0, 0.0, 0.0, g, Methode.NEMETON, null, sansHauteur = true)
            }
            val n = Cubage.sortiesNemeton(contexte, tige.essence, tige.classe, tige.hauteurTexte)
            val v = Cubage.volumesUnitaire(contexte, tige.essence, tige.classe, tige.hauteurTexte)
            return CubageTige(v.tige, v.houppier, v.boisFortTotal, v.volumeAerienTotal, g, Methode.NEMETON, n)
        }
        val methode = when (t.tarif) {
            TarifCubage.NEMETON -> Methode.NEMETON
            TarifCubage.AUCUN -> Methode.AUCUN
            TarifCubage.SCHAEFFER_RAPIDE, TarifCubage.SCHAEFFER_INTERMEDIAIRE,
            TarifCubage.SCHAEFFER_LENT, TarifCubage.SCHAEFFER_TRES_LENT ->
                Methode.schaeffer(t.tarif, t.numero)
            TarifCubage.EMERGE -> when {
                HauteurParser.parse(tige.hauteurTexte ?: "").hauteurTotale == null -> Methode.NON_CUBABLE
                Cubage.estCouverteEmerge(tige.essence) -> Methode.EMERGE
                else -> Methode.forme(contexte.coefficientForme)
            }
        }
        val v = Cubage.volumesUnitaire(contexte, tige.essence, tige.classe, tige.hauteurTexte)
        return CubageTige(v.tige, v.houppier, v.boisFortTotal, v.volumeAerienTotal, g, methode)
    }

    /** Totaux nets du journal, à partir de [JournalNet.tiges] (voir en-tête). */
    fun totaux(contexte: Contexte, journal: List<Tige>): Totaux {
        var vTige = 0.0
        var vHoup = 0.0
        var vTot = 0.0
        var vAer = 0.0
        var g = 0.0
        var nonCubees = 0
        var nbAerien = 0
        var nbTiges = 0
        val sommes = LinkedHashMap<String, DoubleArray>() // total, nbAvec, nbTiges
        val motifs = LinkedHashMap<String, Int>()
        val versions = LinkedHashSet<String>()
        var nbNemeton = 0
        var nbSansHauteur = 0
        fun ajouter(c: CubageTige, n: Int) {
            vTige += c.volumeTigeM3 * n
            vHoup += c.volumeHouppierM3 * n
            vTot += c.volumeBoisFortTotalM3 * n
            vAer += c.volumeAerienTotalM3 * n
            g += c.surfaceTerriereM2 * n
            if (c.nonCubee) nonCubees += n
            if (c.aerien) nbAerien += n
            nbTiges += n
            if (c.cubage == Methode.NON_CUBABLE) motifs.merge(Methode.MOTIF_EMERGE_NON_CALCULE, n, Int::plus)
            if (c.cubage != Methode.NEMETON) return
            nbNemeton += n
            versions += NemetonEmbarque.version
            if (c.sansHauteur) nbSansHauteur += n
            c.refus?.let { motifs.merge(it, n, Int::plus) }
            // M de « sur N sur M » : toutes les tiges NEMETON, refusées et sans hauteur comprises.
            for (sortie in TarifNemeton.SORTIES) {
                val a = sommes.getOrPut(sortie) { DoubleArray(3) }
                a[2] += n.toDouble()
                c.nemeton?.valeurs?.get(sortie)?.let { x -> a[0] += x * n; a[1] += n.toDouble() }
            }
        }
        // Une seule règle d'annulation : JournalNet. Une tige PLUS compte ; une annulation
        // restante (orpheline) retire le cubage de sa propre saisie.
        JournalNet.tiges(journal).forEach { t ->
            val c = cubage(contexte, t)
            ajouter(c, if (t.action == ActionTige.PLUS) t.quantite else -t.quantite)
        }
        return Totaux(vTige, vHoup, vTot, vAer, g, nonCubees.coerceAtLeast(0), nbAerien.coerceAtLeast(0), nbTiges.coerceAtLeast(0),
            sommes.mapValues { (_, a) -> SommeSortie(a[0], a[1].toInt().coerceAtLeast(0), a[2].toInt().coerceAtLeast(0)) }
                .filterValues { it.nbTiges > 0 },
            motifs.filterValues { it > 0 }, if (nbNemeton > 0) versions else emptySet(), nbSansHauteur.coerceAtLeast(0),
        )
    }
}
