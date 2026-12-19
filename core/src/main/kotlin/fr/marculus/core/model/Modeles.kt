package fr.marculus.core.model

import fr.nemeton.terrain.geo.Position
import fr.nemeton.terrain.gnss.QualiteFix

/** Convention de mesure fixée au niveau du contexte, commune à toutes les essences. */
enum class ModeMesure { DIAMETRE, CIRCONFERENCE }

/**
 * Tarif de cubage (volume bois fort tige). Les quatre Schaeffer à une entrée sont les types des
 * tables IFN (rapide, intermédiaire, lent, très lent). Stocké par son nom (base, `.marsync`, CSV) :
 * l'ordre ne sert qu'au menu.
 */
enum class TarifCubage {
    AUCUN, SCHAEFFER_RAPIDE, SCHAEFFER_INTERMEDIAIRE, SCHAEFFER_LENT, SCHAEFFER_TRES_LENT, EMERGE, NEMETON;

    /** Tarif Schaeffer (une entrée, numéro 1..20), sans houppier. */
    val estSchaeffer: Boolean
        get() = this == SCHAEFFER_RAPIDE || this == SCHAEFFER_INTERMEDIAIRE ||
            this == SCHAEFFER_LENT || this == SCHAEFFER_TRES_LENT
}

/** Tarif de cubage d'une essence : type et numéro (1..20, Schaeffer seulement). */
data class TarifEssence(val tarif: TarifCubage, val numero: Int = 0) {
    /** Remet le numéro à 0 hors Schaeffer (EMERGE et AUCUN n'utilisent pas de numéro). */
    fun normalise(): TarifEssence = if (tarif.estSchaeffer || numero == 0) this else copy(numero = 0)
}

/** Un `+` ajoute une tige ; un `−` enregistre une annulation (jamais d'effacement). */
enum class ActionTige { PLUS, ANNULATION }

/** Colonne Kanban / workflow d'un contexte de martelage. */
enum class EtatKanban { PROPOSEE, VALIDEE, PLANIFIEE, REALISEE, ABANDONNEE }

/**
 * Axe des classes (diamètre ou circonférence) d'un contexte : commun à toutes les essences,
 * ce qui rend la feuille de martelage rectangulaire.
 */
data class AxeClasses(val min: Int, val max: Int, val pas: Int) {
    init {
        require(pas > 0) { "Le pas doit être strictement positif (reçu $pas)" }
        require(min <= max) { "min ($min) doit être inférieur ou égal à max ($max)" }
    }

    /** Classes de min à max (inclus), par pas. S'arrête à la dernière classe ≤ max. */
    fun classes(): List<Int> =
        generateSequence(min) { it + pas }.takeWhile { it <= max }.toList()

    /**
     * La [classe] est en dehors de la grille (min–max). Décision de Pascal (2026-12-19, mission 284) : à la saisie libre, une
     * tige hors grille est ACCEPTÉE, avec un avertissement non bloquant ; on peut légitimement noter une tige au-delà.
     */
    fun horsGrille(classe: Int): Boolean = classe < min || classe > max
}

/**
 * Parties d'un arbre comptées dans son lot d'affouage, pour une essence : la tige et/ou le houppier
 * (mission 026, décision de Pascal du 2026-11-10). Défaut : les deux. Les deux décochées sont
 * permises : l'essence compte 0 m³ au lot, ses tiges restent comptées en nombre.
 */
data class PartsLot(val tige: Boolean = true, val houppier: Boolean = true)

/** Une colonne de la feuille : une essence avec ses couleurs de cellule (ARGB). */
data class EssenceColonne(
    val nom: String,
    val couleurFondArgb: Int,
    val couleurTexteArgb: Int,
)

/** Clé d'un compteur : une cellule de la feuille de martelage. */
data class CompteurCle(val essence: String, val classe: Int)

/**
 * Réglages par compteur (cellule) : seuils numériques.
 * `avisSiMoins` = borne basse, `avisSiPlus` = borne haute (doit être > avisSiMoins).
 * Une alerte s'affiche tant que le total sort de l'intervalle.
 */
data class ConfigCompteur(
    val essence: String,
    val classe: Int,
    val avisSiPlus: Int? = null,
    val avisSiMoins: Int? = null,
) {
    fun alerteMoins(total: Int): Boolean = avisSiMoins != null && total < avisSiMoins
    fun alertePlus(total: Int): Boolean = avisSiPlus != null && total > avisSiPlus
}

/** Une opération de martelage. Remplace la notion de « groupe » de l'app de référence. */
data class Contexte(
    val id: String,
    val nom: String,
    val mode: ModeMesure,
    val axe: AxeClasses,
    val essences: List<EssenceColonne>,
    val commentaire: String? = null,
    val increment: Int = 1,
    val exporte: Boolean = false,
    /** Chemin du GeoPackage (parcelles + ortho) rattaché à ce contexte, ou null. */
    val cheminGpkg: String? = null,
    /**
     * Tarif **par défaut** (ou AUCUN) : celui des essences absentes de [tarifsEssence] — contextes
     * d'avant le tarif par essence, plans Nemeton, lecteurs anciens du `.marsync` et du CSV.
     */
    val tarif: TarifCubage = TarifCubage.AUCUN,
    /** Numéro du tarif par défaut (1..20) : fixe M = 0,8 + 0,1·N (volume de l'arbre de 45 cm). */
    val tarifNumero: Int = 0,
    /** Coefficient de forme (repli EMERGE pour essence non couverte) : V = f·π/4·D²·H. */
    val coefficientForme: Double = 0.5,
    /** Date de martelage (epoch millis, minuit UTC), ou null si non renseignée. */
    val dateMartelage: Long? = null,
    /** Colonne Kanban (workflow) du contexte. */
    val statut: EtatKanban = EtatKanban.PROPOSEE,
    /** Dernière modification (ms epoch), comme dans le `.marsync` : la plus récente gagne. */
    val modifie: Long = 0,
    /** Exporté au moins une fois : martelage fait. Ne retombe jamais, contrairement à [exporte]. */
    val dejaExporte: Boolean = false,
    /** Martelage d'affouage : chaque tige est rangée dans un lot de volume borné. */
    val affouage: Boolean = false,
    /**
     * Volume (m³ comptés au lot : parties cochées de [partsLot], voir `AffouageLots.volumes`) au-delà
     * duquel un lot d'affouage est clos.
     */
    val volumeMaxLotM3: Double = 0.0,
    /**
     * Tarifs sans houppier (Schaeffer, bois fort tige) : part du volume bois fort **total**, par
     * essence (fraction 0 ≤ p < 1), qui est du houppier — voir [fr.marculus.core.Cubage.volumesUnitaire].
     * Absente ou 0 : pas de houppier. Ignorée en EMERGE, qui calcule le houppier lui-même.
     */
    val partHouppier: Map<String, Double> = emptyMap(),
    /** Tarif propre à chaque essence ; une essence absente prend [tarif] / [tarifNumero]. */
    val tarifsEssence: Map<String, TarifEssence> = emptyMap(),
    /**
     * Affouage : parties comptées au lot, par essence ([PartsLot]). Une essence absente compte la
     * tige et le houppier ([partsLotDe]). Sans effet hors affouage.
     */
    val partsLot: Map<String, PartsLot> = emptyMap(),
    /** Conversion d'affichage du volume maximal d'un lot : stères pour 1 m³. */
    val steresParM3: Double = STERES_PAR_M3_DEFAUT,
    /** Commune du martelage (code INSEE), qui donne la SER des tarifs IFN ; null si non renseignée. */
    val communeInsee: String? = null,
    /** Sylvoécorégion retenue pour les tarifs proposés (code IFN, ex. `C20`), ou null. */
    val ser: String? = null,
    /** Millésime des tables IFN des numéros proposés (ex. `2011-2025`, tel que publié par nemeton), pour la reproductibilité. */
    val millesimeTarifs: String? = null,
) {
    val essencesNoms: List<String> get() = essences.map { it.nom }

    /** Parties comptées au lot pour [essence] : celles réglées, sinon tige et houppier. */
    fun partsLotDe(essence: String): PartsLot = partsLot[essence] ?: PartsLot()

    companion object {
        /** Bûches de 1 m : environ 1,5 stère pour 1 m³ de bois plein. */
        const val STERES_PAR_M3_DEFAUT = 1.5
    }
}

/**
 * Un événement du journal append-only. Une tige = un arbre martelé (PLUS) ou une annulation
 * conservée (ANNULATION). `quantite` porte l'incrément du contexte (1 par défaut = 1 arbre).
 * Les totaux sont dérivés du journal, jamais stockés.
 */
data class Tige(
    val uuid: String,
    val contexteId: String,
    val essence: String,
    val classe: Int,
    val action: ActionTige,
    val horodatage: Long,
    val quantite: Int = 1,
    val hauteurTexte: String? = null,
    val qualiteArbre: String? = null,
    val position: Position? = null,
    val operateur: String? = null,
    /** Parcelle attribuée au moment du martelage (instantané figé), ou null. */
    val parcelle: String? = null,
    /** Qualité du fix GNSS au moment du martelage (RTK fixe/flottant…), ou null. */
    val qualiteFix: QualiteFix? = null,
    /** Précision horizontale (m) au moment du martelage, ou null. */
    val precisionM: Double? = null,
    /** Dernière modification (ms epoch), comme dans le `.marsync`. */
    val modifie: Long = 0,
    /** Lot d'affouage annoncé au martelage (instantané figé), ou null hors affouage. */
    val lot: Int? = null,
)
