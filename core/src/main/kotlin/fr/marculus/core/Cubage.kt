package fr.marculus.core

import fr.marculus.core.nemeton.NemetonEmbarque
import fr.marculus.core.nemeton.SortiesNemeton
import fr.marculus.core.nemeton.TarifNemeton

import fr.marculus.core.model.Contexte
import fr.marculus.core.model.ModeMesure
import fr.marculus.core.model.TarifCubage
import fr.marculus.core.model.TarifEssence
import java.text.Normalizer
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Cubage des tiges.
 *
 *  - **Schaeffer** (une entrée, diamètre) : V = (M/1400)(D−5)(D−10) [rapide] / (M/1800)·D·(D−5) [lent],
 *    M = 0,8 + 0,1·N. Vérifié contre les tables ONF.
 *  - **EMERGE** (deux entrées, projet ANR/IGN) : quatre volumes selon le modèle de C. Deleuze (RDV
 *    Techniques ONF 44, 2014 ; portage R `gftools::TarEmerge`) : **bois fort tige** et **houppier**
 *    (découpe 7 cm), leur somme le **bois fort total**, et le **volume aérien total** publié
 *    (`formTot · volCyl`, sans découpe, menu bois compris). Entrées : circonférence à 1,30 m + hauteur
 *    totale ; hdec (décrochement) = 0,8·htot par défaut. Coefficients par essence (a,b,c pour le volume
 *    aérien total ; d,e,f,g pour la part de tige). Repli **coefficient de forme** (f = 0,5) si essence
 *    non couverte ; tige sans hauteur → non cubable (0).
 */
object Cubage {

    /** Coefficient de forme par défaut pour le repli deux entrées. */
    const val COEFFICIENT_FORME = 0.5

    private const val DECOUPE_BOIS_FORT_CM = 7.0

    // Normalisation identique à celle utilisée pour générer EMERGE_COEFS (EmergeCoefs.kt) :
    // minuscules, sans accent, caractères non alphanumériques → espace, espaces compactés.
    internal fun normaliser(s: String): String =
        Normalizer.normalize(s.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex(" +"), " ")
            .trim()

    /**
     * Rattachement **explicite** d'un nom saisi (normalisé) à une clé de [EMERGE_COEFS] et [EMERGE_CODES],
     * écrit à la main (mission 094) : aucune correspondance par préfixe ni par sous-chaîne, car elle
     * dépendait de l'ordre de la table (« Chêne » tombait sur le chêne rouge). Un nom absent d'ici et de
     * la table n'a aucune essence.
     *  - « Chêne » → chêne sessile / pédonculé (décision de Pascal, 2026-11-27, comme NEMETON) ; les
     *    autres chênes ne sont pris que saisis en toutes lettres (« Chêne rouge », « Chêne vert »…).
     *  - Les autres noms courts (Mélèze, Érable, Pin, Frêne, Tilleul…) sont rattachés à l'essence la plus
     *    courante, liste soumise à Pascal : `docs/specs/2026-11-27-rattachement-essences.md`.
     */
    internal val RATTACHEMENT_ESSENCES: Map<String, String> = mapOf(
        "chene" to "chene sessile",
        "sapin" to "sapin pectine",
        "epicea" to "epicea commun",
        "meleze" to "meleze d europe",
        "erable" to "erable sycomore",
        "pin" to "pin generique",
        "pin noir" to "pin noir d autriche",
        "pin laricio" to "pin laricio de corse",
        "laricio" to "pin laricio de corse",
        "alep" to "pin d alep",
        "frene" to "frene commun",
        "tilleul" to "tilleul a petites feuilles",
        "bouleau" to "bouleau verruqueux",
        "peuplier" to "peuplier autre cultive",
        "peuplier tremble" to "tremble",
        "aulne" to "aulne glutineux",
        "robinier" to "robinier faux acacia",
        "noyer" to "noyer commun",
        "orme" to "orme champetre",
        "cedre" to "cedre de l atlas",
        "saule" to "saule generique",
        "platane" to "platane a feuilles d erable",
        "sorbier" to "sorbier des oiseleurs",
        "alisier" to "alisier torminal",
        "noisetier" to "noisetier coudrier",
        "sureau" to "sureau noir",
        "cypres" to "cypres de provence",
        "thuya" to "thuya geant",
        "genevrier" to "genevrier commun",
        "pommier" to "pommier sauvage",
        "poirier" to "poirier commun",
        "marronnier" to "marronnier d inde",
        "tulipier" to "tulipier de virginie",
        "prunier" to "prunier domestique",
        "murier" to "murier blanc",
        "olivier" to "olivier d europe",
        "fruitier" to "fruitiers divers",
        "fruitiers" to "fruitiers divers",
        "charme commun" to "charme",
        // Noms latins courts : la table n'a que le nom complet de la sous-espèce nominale.
        "quercus petraea" to "quercus petraea subsp petraea",
        "quercus robur" to "quercus robur subsp robur",
    )

    private fun cleEmerge(n: String): String = RATTACHEMENT_ESSENCES[n] ?: n

    private fun coefEmerge(essence: String): CoefEmerge? {
        val n = normaliser(essence)
        if (n.isEmpty()) return null
        EMERGE_COEFS[cleEmerge(n)]?.let { return it }
        // Repli par grand groupe, déclaré (modèle gris feuillus / résineux) : seul repli sur un nom inconnu.
        if (n.contains("resineux") || n.contains("conifere")) return EMERGE_RESINEUX
        if (n.contains("feuillu")) return EMERGE_FEUILLUS
        return null
    }

    /** L'essence a des coefficients EMERGE (sinon, repli par coefficient de forme). */
    fun estCouverteEmerge(essence: String): Boolean = coefEmerge(essence) != null

    /** Code ONF (3 caractères) de l'essence si reconnue (nom français ou latin, rattachement explicite), sinon null. */
    fun codeEssence(essence: String): String? {
        val n = normaliser(essence)
        if (n.isEmpty()) return null
        return EMERGE_CODES[cleEmerge(n)]
    }

    /** Volume (m³) Schaeffer d'une tige de diamètre `dCm` selon le tarif et son numéro. */
    fun volume(tarif: TarifCubage, numero: Int, dCm: Double): Double {
        val m = 0.8 + 0.1 * numero
        val v = when (tarif) {
            TarifCubage.SCHAEFFER_RAPIDE -> m / 1400.0 * (dCm - 5.0) * (dCm - 10.0)
            TarifCubage.SCHAEFFER_INTERMEDIAIRE -> m / 1600.0 * (dCm - 2.5) * (dCm - 7.5)
            TarifCubage.SCHAEFFER_LENT -> m / 1800.0 * dCm * (dCm - 5.0)
            TarifCubage.SCHAEFFER_TRES_LENT -> m / 2025.0 * dCm * dCm
            else -> 0.0
        }
        return v.coerceAtLeast(0.0)
    }

    /**
     * Les quatre volumes (m³) d'une tige, chacun sous son nom :
     *  - [tige] : bois fort tige, découpe 7 cm ;
     *  - [houppier] : bois fort du houppier, découpe 7 cm ;
     *  - [boisFortTotal] : [tige] + [houppier] (ce que Marculus appelait « total ») ;
     *  - [volumeAerienTotal] : volume aérien total EMERGE publié, `formTot · volCyl`, sans découpe.
     * Hors modèle EMERGE (Schaeffer, repli coefficient de forme), il n'existe pas de volume aérien
     * total : [volumeAerienTotal] vaut 0 et n'est ni affiché ni exporté.
     */
    data class VolumesEmerge(
        val tige: Double,
        val houppier: Double,
        val boisFortTotal: Double,
        val volumeAerienTotal: Double = 0.0,
    )

    /** Les quatre volumes EMERGE de [essence] (null si elle n'a pas de coefficients), à C130 en cm et hauteur en m. */
    fun volumesEmerge(essence: String, c130cm: Double, htotM: Double): VolumesEmerge? =
        coefEmerge(essence)?.let { emergeVolumes(it, c130cm, htotM) }

    /** Volume bois fort tige (m³, découpe 7 cm) — modèle EMERGE pour une essence couverte. */
    fun volumeEmergeTige(essence: String, c130cm: Double, htotM: Double): Double =
        coefEmerge(essence)?.let { emergeVolumes(it, c130cm, htotM).tige } ?: 0.0

    private fun emergeVolumes(k: CoefEmerge, c130cm: Double, htotM: Double): VolumesEmerge {
        if (htotM <= 1.4 || c130cm <= 0.0) return VolumesEmerge(0.0, 0.0, 0.0, 0.0)
        val hdec = 0.8 * htotM
        val logisHdec = ln(hdec / (htotM - hdec)) // = ln(4) avec hdec = 0,8·htot
        val c13 = c130cm / 100.0 // circonférence à 1,30 m, en m
        val cDec = DECOUPE_BOIS_FORT_CM * PI / 100.0 // circonférence de la découpe bois fort
        val hdn = sqrt(c13) / htotM
        val hsurd = htotM / c13
        val corr130 = 1.0 - 1.3 / htotM
        val volCyl = c13 * c13 * htotM / (4.0 * PI * corr130 * corr130)
        val formTot = k.a + k.b * hdn + k.c * hsurd
        // Volume aérien total publié (Deleuze 2014, p. 26) : sans découpe, menu bois compris.
        val volumeAerienTotal = formTot * volCyl
        var fct = k.d + k.e * logisHdec + k.f * hdn + k.g * (1.0 / c13)
        // Règle 2 : plafond continu de la part de tige (choix de Marculus, décidé par Pascal le 2026-11-27 ;
        // sans source publiée). 0,95 est PROVISOIRE : à mesurer sur des cubages réels de tiges minces.
        // Remplace l'ancien « si fct > 0,95 alors 0,8 », qui faisait un saut de volume.
        fct = min(fct, FCT_PLAFOND)
        val formTige = formTot * fct
        val decTige = if (c13 > cDec) 1.0 - (cDec * corr130 / c13).pow(3) else 0.0
        val tige = (formTige * volCyl * decTige).coerceAtLeast(0.0)
        // Houppier (couronne) : part de volume au-delà de la tige bois fort.
        val unSurFct = 1.0 / fct - 1.0
        var houppier = 0.0
        if (unSurFct > 0.0 && k.alpha > 0.0) {
            val cMax = (c13 / corr130) * ((3.0 - k.beta) * unSurFct / (3.0 * k.alpha)).pow(1.0 / 3.0)
            val decHoup = if (cMax > cDec) {
                1.0 - ((cDec / c13 * corr130) * (((3.0 - k.beta) / (3.0 * k.alpha)) * unSurFct).pow(-1.0 / 3.0)).pow(3.0 - k.beta)
            } else {
                0.0
            }
            houppier = ((formTot - formTige) * volCyl * decHoup)
        }
        if (!houppier.isFinite() || houppier < 0.0) houppier = 0.0
        return VolumesEmerge(tige, houppier, tige + houppier, volumeAerienTotal)
    }

    /** Plafond provisoire de la part de tige EMERGE (`fct`), choix de Marculus (spec §5). */
    private const val FCT_PLAFOND = 0.95

    /** Part de houppier saisissable maximale : au-delà, V_tige·p/(1 − p) n'a plus de sens. */
    const val PART_HOUPPIER_MAX = 0.95

    /** Part de houppier de [essence] (0 si absente), bornée à [0 ; [PART_HOUPPIER_MAX]]. */
    fun partHouppier(contexte: Contexte, essence: String): Double =
        (contexte.partHouppier[essence] ?: 0.0)
            .takeIf { it.isFinite() }
            ?.coerceIn(0.0, PART_HOUPPIER_MAX) ?: 0.0

    /** Tarif de [essence] : le sien ([Contexte.tarifsEssence]), sinon le tarif par défaut du contexte. */
    fun tarifDe(contexte: Contexte, essence: String): TarifEssence =
        contexte.tarifsEssence[essence] ?: TarifEssence(contexte.tarif, contexte.tarifNumero)

    /** Essences dont on regarde le tarif : celles du contexte et celles réglées ; vide → tarif par défaut seul. */
    private fun essencesReglees(contexte: Contexte): List<String> =
        (contexte.essencesNoms + contexte.tarifsEssence.keys + contexte.partHouppier.keys).distinct()

    /** Au moins une essence est cubée (tarif autre qu'AUCUN). */
    fun aTarif(contexte: Contexte): Boolean {
        val essences = essencesReglees(contexte)
        if (essences.isEmpty()) return contexte.tarif != TarifCubage.AUCUN
        return essences.any { tarifDe(contexte, it).tarif != TarifCubage.AUCUN }
    }

    /** Au moins une essence est en NEMETON. */
    fun aNemeton(contexte: Contexte): Boolean {
        val essences = essencesReglees(contexte)
        if (essences.isEmpty()) return contexte.tarif == TarifCubage.NEMETON
        return essences.any { tarifDe(contexte, it).tarif == TarifCubage.NEMETON }
    }

    /**
     * Les lignes générales « bois fort tige / houppier / bois fort total » du Statut sont masquées quand TOUTES les essences
     * cubées passent par NEMETON, dont le bloc dit déjà ces volumes (décision de Pascal, 2026-12-19). Dès qu'une essence
     * cubée passe par un autre tarif (lot mixte), elles restent. Aucune essence cubée : faux, comportement inchangé.
     */
    fun masqueVolumesGeneraux(contexte: Contexte): Boolean {
        val essences = essencesReglees(contexte)
        val cubees = if (essences.isEmpty()) listOf(contexte.tarif) else essences.map { tarifDe(contexte, it).tarif }
        val actifs = cubees.filter { it != TarifCubage.AUCUN }
        return actifs.isNotEmpty() && actifs.all { it == TarifCubage.NEMETON }
    }

    /** Au moins une essence est en EMERGE (le coefficient de forme sert alors de repli). */
    fun aEmerge(contexte: Contexte): Boolean {
        val essences = essencesReglees(contexte)
        if (essences.isEmpty()) return contexte.tarif == TarifCubage.EMERGE
        return essences.any { tarifDe(contexte, it).tarif == TarifCubage.EMERGE }
    }

    /** L'essence a-t-elle un houppier : EMERGE, ou Schaeffer avec une part saisie. */
    fun aHouppier(contexte: Contexte, essence: String): Boolean = when (tarifDe(contexte, essence).tarif) {
        TarifCubage.EMERGE, TarifCubage.NEMETON -> true
        TarifCubage.SCHAEFFER_RAPIDE, TarifCubage.SCHAEFFER_INTERMEDIAIRE,
        TarifCubage.SCHAEFFER_LENT, TarifCubage.SCHAEFFER_TRES_LENT -> partHouppier(contexte, essence) > 0.0
        TarifCubage.AUCUN -> false
    }

    /** Le contexte a-t-il un houppier : au moins une essence en EMERGE, ou en Schaeffer avec une part saisie. */
    fun aHouppier(contexte: Contexte): Boolean {
        val essences = essencesReglees(contexte)
        if (essences.isEmpty()) return contexte.tarif == TarifCubage.EMERGE
        return essences.any { aHouppier(contexte, it) }
    }

    /**
     * Volumes (m³) d'une tige selon le contexte : tige bois fort, houppier, bois fort total (et aérien total en EMERGE).
     * - **EMERGE** : houppier du modèle (0 pour une essence non couverte, repli coefficient de forme).
     * - **Schaeffer** : le tarif donne le bois fort **tige**, soit (1 − p) du total quand p est la
     *   part de houppier de l'essence ([Contexte.partHouppier]) : houppier = V_tige·p/(1 − p).
     */
    fun volumesUnitaire(contexte: Contexte, essence: String, classe: Int, hauteurTexte: String?): VolumesEmerge {
        val tarif = tarifDe(contexte, essence).tarif
        if (tarif == TarifCubage.NEMETON) return volumesNemeton(contexte, essence, classe, hauteurTexte)
        val tige = volumeUnitaireTige(contexte, essence, classe, hauteurTexte)
        if (tarif != TarifCubage.EMERGE) {
            val p = if (tarif == TarifCubage.AUCUN) 0.0 else partHouppier(contexte, essence)
            val houppier = if (p > 0.0) tige * p / (1.0 - p) else 0.0
            return VolumesEmerge(tige, houppier, tige + houppier)
        }
        val h = HauteurParser.parse(hauteurTexte ?: "").hauteurTotale ?: return VolumesEmerge(0.0, 0.0, 0.0)
        val k = coefEmerge(essence) ?: return VolumesEmerge(tige, 0.0, tige) // repli coefficient de forme : pas de houppier
        val centre = classe + contexte.axe.pas / 2.0
        val cCm = if (contexte.mode == ModeMesure.CIRCONFERENCE) centre else centre * PI
        return emergeVolumes(k, cCm, h)
    }

    /**
     * Sorties NEMETON d'une tige (mission 283) : le paquet est appelé avec le code Marculus de l'essence
     * ([codeEssence]), D = centre de la classe en diamètre (jamais une circonférence de test) et H lue de la
     * saisie. Une hauteur absente est rendue au paquet comme « H non fini » : son texte de refus est repris tel quel.
     * Une essence que ni le code ni le nom ne résolvent donne un refus, jamais un volume approché.
     */
    fun sortiesNemeton(contexte: Contexte, essence: String, classe: Int, hauteurTexte: String?): SortiesNemeton {
        val centre = classe + contexte.axe.pas / 2.0
        val dCm = if (contexte.mode == ModeMesure.CIRCONFERENCE) centre / PI else centre
        val h = HauteurParser.parse(hauteurTexte ?: "").hauteurTotale ?: Double.NaN
        val t = NemetonEmbarque.tarif
        val entree = codeEssence(essence)?.takeIf { t.resoudre(it) != null } ?: essence.trim().takeIf { t.resoudre(it) != null }
        return (entree?.let { t.sorties(it, dCm, h) })
            ?: SortiesNemeton(
                emptyMap(), null, NemetonEmbarque.TEXTE_ESSENCE_INCONNUE.format(essence), null, "", "", t.version,
            )
    }

    /**
     * Texte de l'avertissement à dire à la saisie d'une tige NEMETON : refus, sinon alerte « hors domaine », plus l'incohérence
     * déclarée par le paquet, tels quels. `null` si l'essence n'est pas en NEMETON, si la hauteur manque, ou s'il n'y a rien à dire.
     *
     * **Hauteur estimée par le MNH : aucun avertissement** (décision de Pascal, 2026-12-19, mission 284). L'estimation MNH
     * est écrite sur la tige APRÈS l'insertion (`SessionMartelage.hauteurEstimee`) : cette fonction n'est appelée qu'avec la
     * hauteur dictée ou saisie, jamais avec l'estimation, donc une tige sans hauteur saisie reste silencieuse même si le MNH
     * lui en donne une ensuite. Garde : `NemetonEcranTest`.
     */
    fun avertissementNemeton(contexte: Contexte, essence: String, classe: Int, hauteurTexte: String?): String? {
        if (tarifDe(contexte, essence).tarif != TarifCubage.NEMETON || !hauteurSaisie(hauteurTexte)) return null
        val n = sortiesNemeton(contexte, essence, classe, hauteurTexte)
        return listOfNotNull(n.refus ?: n.alerte, n.incoherence).joinToString(" ; ").ifEmpty { null }
    }

    /**
     * Motifs de l'avertissement NEMETON à DIRE à voix haute en session vocale (décision de Pascal, 2026-12-19, mission 284) :
     * une phrase courte de Marculus par motif, pas le texte du paquet lu en entier. Même règle que [avertissementNemeton]
     * (rien hors NEMETON, rien tant que la hauteur manque, rien dans le domaine). Une hauteur estimée par le MNH n'avertit
     * pas non plus : elle n'est jamais passée ici (voir [avertissementNemeton]).
     */
    fun motifsVocauxNemeton(contexte: Contexte, essence: String, classe: Int, hauteurTexte: String?): List<MotifVocalNemeton> {
        if (tarifDe(contexte, essence).tarif != TarifCubage.NEMETON || !hauteurSaisie(hauteurTexte)) return emptyList()
        val n = sortiesNemeton(contexte, essence, classe, hauteurTexte)
        return listOfNotNull(
            n.refus?.let {
                when {
                    it == TarifNemeton.TEXTE_REFUS || it == TarifNemeton.TEXTE_REFUS_H_NON_FINI -> MotifVocalNemeton.REFUS_HAUTEUR
                    it == TarifNemeton.TEXTE_REFUS_D -> MotifVocalNemeton.REFUS_DIAMETRE
                    else -> MotifVocalNemeton.REFUS_ESSENCE
                }
            } ?: if (n.alerte != null) MotifVocalNemeton.HORS_DOMAINE else null,
            if (n.incoherence != null) MotifVocalNemeton.INCOHERENCE else null,
        )
    }

    /** Une hauteur totale est saisie (sinon la tige NEMETON attend sa hauteur : « hauteur à saisir », sans refus). */
    fun hauteurSaisie(hauteurTexte: String?): Boolean = HauteurParser.parse(hauteurTexte ?: "").hauteurTotale != null

    /**
     * Volumes NEMETON : tige = bois fort tige ; houppier = bois fort total − bois fort tige ; menu bois non compté.
     * Une sortie absente n'est jamais reconstruite : sans bois fort total (incohérence déclarée par le paquet), le
     * houppier et le bois fort total valent 0 ici et sont VIDES dans les exports et à l'écran ([VolumesMartelage.CubageTige]).
     */
    private fun volumesNemeton(contexte: Contexte, essence: String, classe: Int, hauteurTexte: String?): VolumesEmerge {
        val v = sortiesNemeton(contexte, essence, classe, hauteurTexte).valeurs
        val tige = v[TarifNemeton.V_BOIS_FORT_TIGE]
        val total = v[TarifNemeton.V_BOIS_FORT_TOTAL]
        val houppier = if (tige != null && total != null) (total - tige).coerceAtLeast(0.0) else 0.0
        return VolumesEmerge(tige ?: 0.0, houppier, total ?: 0.0, v[TarifNemeton.V_AERIEN] ?: 0.0)
    }

    /** Repli coefficient de forme : V = f·(π/4)·D²·H. */
    fun volumeForme(dCm: Double, hM: Double, f: Double = COEFFICIENT_FORME): Double {
        if (hM <= 0.0 || dCm <= 0.0) return 0.0
        val dM = dCm / 100.0
        return f * (PI / 4.0) * dM * dM * hM
    }

    /** Volume (m³) d'une tige individuelle selon le tarif de son essence, sa classe et sa hauteur saisie. */
    fun volumeUnitaireTige(contexte: Contexte, essence: String, classe: Int, hauteurTexte: String?): Double {
        val t = tarifDe(contexte, essence)
        if (t.tarif == TarifCubage.AUCUN) return 0.0
        val centre = classe + contexte.axe.pas / 2.0
        val circ = contexte.mode == ModeMesure.CIRCONFERENCE
        val dCm = if (circ) centre / PI else centre
        val cCm = if (circ) centre else centre * PI
        return when (t.tarif) {
            TarifCubage.SCHAEFFER_RAPIDE, TarifCubage.SCHAEFFER_INTERMEDIAIRE,
            TarifCubage.SCHAEFFER_LENT, TarifCubage.SCHAEFFER_TRES_LENT ->
                volume(t.tarif, t.numero, dCm)
            TarifCubage.EMERGE -> {
                val h = HauteurParser.parse(hauteurTexte ?: "").hauteurTotale
                when {
                    h == null -> 0.0
                    coefEmerge(essence) != null -> volumeEmergeTige(essence, cCm, h)
                    else -> volumeForme(dCm, h, contexte.coefficientForme)
                }
            }
            TarifCubage.NEMETON -> volumesNemeton(contexte, essence, classe, hauteurTexte).tige
            TarifCubage.AUCUN -> 0.0
        }
    }

    /** Volume d'une tige sur sa classe seule (tarifs une entrée), pour compatibilité. */
    fun volumeUnitaire(contexte: Contexte, classe: Int): Double =
        volumeUnitaireTige(contexte, "", classe, null)

    /** Surface terrière (m²) d'une tige : g = π/4·D² (D = diamètre 1,30 m au centre de classe). */
    fun surfaceTerriereUnitaire(contexte: Contexte, classe: Int): Double {
        val centre = classe + contexte.axe.pas / 2.0
        val dCm = if (contexte.mode == ModeMesure.CIRCONFERENCE) centre / PI else centre
        val dM = dCm / 100.0
        return PI / 4.0 * dM * dM
    }
}

/** Motif parlé d'un avertissement NEMETON (mission 284) ; la phrase est dans les ressources de l'application, par langue. */
enum class MotifVocalNemeton { REFUS_HAUTEUR, REFUS_DIAMETRE, REFUS_ESSENCE, HORS_DOMAINE, INCOHERENCE }
