package fr.marculus.core.nemeton

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Tarif NEMETON chargé depuis le paquet (mission 281, paquet 0.5.1-provisoire) ; s'obtient par [PaquetNemeton.charger].
 *
 * Calcule les sorties d'un arbre à partir des seules constantes et des deux tables de repli du paquet, comme la
 * classe de référence `Tarif` de `~/dev/tarif-nemeton/code/paquet_livrable.py` (`sorties` l. 904-986). Le type d'une
 * essence se lit dans les données : feuillu si elle porte le modèle `volume_feuillu`, résineux si elle porte
 * `profil_tige_resineux`. Une sortie qui n'existe pas est absente de la map, jamais 0.
 *
 * Entrée : un nom du paquet (`Fagus_sylvatica`), un code IFN (`"9"`) ou un code Marculus (`"HET"`) ; le repli D5
 * (genre, puis classe « autres ») est lu dans `ifn_vers_tarif.csv` et `correspondance_marculus_ifn.csv`, et
 * l'essence utilisée et le niveau de repli sont rendus avec le résultat ([SortiesNemeton.essence],
 * [SortiesNemeton.niveauRepli]).
 *
 * Refus (aucune valeur, [SortiesNemeton.refus] porte le texte du paquet) : essence non couverte (Autres_coniferes,
 * RDV), D ≤ 0 ou non fini, H ≤ `H_refus` (1,30 m, toutes essences) ou non fini. Alerte ([SortiesNemeton.alerte],
 * valeurs calculées) : H < `H_min_domaine` (5 m), feuillus D et H hors du domaine de calage, résineux H/D hors de
 * `HD_min` à `HD_max` ; un texte par motif, séparés par « ; ».
 *
 * Formules (D en cm, H en m ; « k(x) » = constante du paquet) :
 * - feuillus, volume aérien total : `V = π/4·(D/100)²·H·exp(a + b·(ln D − ln D_ref) + c·(ln H − ln H_ref)
 *   + facteur_biais_sigma2·σ²)` ;
 * - feuillus, bois fort total : `V·min(f7/corr, 1)` (`f7 = fmax/(1 + exp(−(ln D − m)/s))`,
 *   `corr = (min(D, D_ref_pente)/D_ref_pente)^delta_pente`), ou, pour la classe « autres », la fraction commune
 *   `min(f7, 1)` du modèle `fraction_decoupe_repli_classe` ; bois fort tige = `(1 − g(D))·total`, `g` = part de
 *   grosses branches (`part_grosses_branches_bois_fort`) ;
 * - feuillus, niveau recalé sous `D_charniere_niveau` : toutes les sorties × `exp(c_niveau·ln(Dc/D))` ;
 * - résineux, tige : profil de l'éq. 5b intégré par trapèzes sur `n_points` hauteurs de 1,3 m à H − marge_sommet,
 *   plus le cylindre de 0 à 1,3 m ; bois fort tige = tige à la découpe `diametre_decoupe_cm` ;
 * - résineux, aérien : tige × `E(D)·exp(c_expansion·ln(D0/D))` (second facteur sous D0, pin) ;
 * - résineux, bois fort total : `min(tige/(1 − g(D)), V)` ; menu bois = `V − bois fort total` ;
 * - biomasse aérienne (t) : `V·ρ(D)/kg_par_t` ; carbone = biomasse × `fraction_carbone` ; souterrain =
 *   `(FER − 1)·aérien`, total = aérien + souterrain.
 */
class TarifNemeton internal constructor(
    /** Version du paquet (clé `version` du manifeste). */
    val version: String,
    valeurs: Map<Cle, Double>,
    /** code IFN → essence, tel que porté par `constantes.csv`. */
    essences: Map<String, String>,
    private val tableIfn: Map<String, Repli>,
    private val tableMarculus: Map<String, Repli>,
) {
    private val modeles: Map<String, Modele>
    private val c: Constantes = Constantes(valeurs)
    private val hMinDomaine: Double
    private val hRefus: Double

    init {
        modeles = essences.values.distinct().associateWith { Modele.lire(c, it) }
        hMinDomaine = c.g("tous", "domaine_hauteur", "H_min_domaine")
        hRefus = c.g("tous", "domaine_hauteur", "H_refus")
    }

    /** Codes IFN couverts par les constantes du paquet. */
    val codes: Set<String> = essences.keys

    /** Essences (noms du paquet) portant des constantes. */
    val essences: Set<String> get() = modeles.keys

    /**
     * Essence utilisée et niveau de repli pour [entree] (nom du paquet, code IFN ou code Marculus, comme
     * `Tarif.resoudre`) ; `null` si l'entrée est inconnue (jamais de nom approché). L'essence utilisée est vide pour
     * RDV et `Autres_coniferes` pour les conifères non couverts : le calcul les refuse.
     */
    fun resoudre(entree: String): Repli? {
        val e = entree.trim()
        if (e in modeles) return Repli(e, "essence")
        if (e == AUTRES_CONIFERES) return Repli(e, "classe")
        if (e.isNotEmpty() && e.all { it in '0'..'9' }) return tableIfn[e.trimStart('0').ifEmpty { "0" }]
        return tableMarculus[e]
    }

    /**
     * Sorties de l'arbre [entree] de diamètre [dCm] (cm, à 1,30 m) et de hauteur [hM] (m) ; `null` si [entree] est
     * inconnue. Un refus (essence non couverte, D, H) n'est pas une exception : voir [SortiesNemeton.refus].
     *
     * @throws IllegalStateException si, dans le domaine, la tige d'un résineux dépasse son aérien (paquet incohérent).
     */
    fun sorties(entree: String, dCm: Double, hM: Double): SortiesNemeton? {
        val r = resoudre(entree) ?: return null
        val m = modeles[r.essence]
            ?: return refus(r, TEXTE_NON_COUVERTE.format(r.essence.ifEmpty { "$entree sans essence" }))
        if (!dCm.isFinite() || dCm <= 0.0) return refus(r, TEXTE_REFUS_D)
        if (!hM.isFinite()) return refus(r, TEXTE_REFUS_H_NON_FINI)
        if (hM <= hRefus) return refus(r, TEXTE_REFUS)
        val res = m.valeurs(dCm, hM, hMinDomaine)
        val motifs = m.motifs(dCm, hM, hMinDomaine)
        return SortiesNemeton(
            res.valeurs, if (motifs.isEmpty()) null else motifs.joinToString(" ; "), null, res.incoherence,
            r.essence, r.niveau, version,
        )
    }

    private fun refus(r: Repli, texte: String) = SortiesNemeton(emptyMap(), null, texte, null, r.essence, r.niveau, version)

    /** Accès aux constantes avec message explicite si l'une manque (le paquet est alors refusé au chargement). */
    internal class Constantes(private val v: Map<Cle, Double>) {
        fun a(essence: String, modele: String, terme: String): Boolean = Cle(essence, modele, terme) in v
        fun k(essence: String, modele: String, terme: String): Double =
            v[Cle(essence, modele, terme)]
                ?: throw IllegalArgumentException("constante absente : ${essence.removePrefix(PaquetNemeton.GROUPE)} / $modele / $terme")
        fun g(groupe: String, modele: String, terme: String): Double = k(PaquetNemeton.GROUPE + groupe, modele, terme)
        /** Terme optionnel : [defaut] s'il est absent (recalage des petits arbres). */
        fun ou(essence: String, modele: String, terme: String, defaut: Double): Double = v[Cle(essence, modele, terme)] ?: defaut
    }

    /** Valeurs d'un arbre, plus l'incohérence éventuelle (tige > aérien d'un résineux hors domaine). */
    private class Resultat(val valeurs: Map<String, Double>, val incoherence: String? = null)

    private class Part(val gMax: Double, val gM: Double, val gS: Double, val dMin: Double, val dMax: Double) {
        /** g(D) = g_max·σ((ln D* − g_m)/g_s), D* borné à [D_min, D_max] (paquet_livrable.py `part_grosses_branches`). */
        fun g(d: Double): Double {
            val ds = min(max(d, dMin), dMax)
            return gMax * (1.0 / (1.0 + exp(-((ln(ds) - gM) / gS))))
        }

        companion object {
            fun lire(c: Constantes, e: String): Part? =
                if (!c.a(e, MODELE_PART, "g_max")) null
                else Part(
                    c.k(e, MODELE_PART, "g_max"), c.k(e, MODELE_PART, "g_m"), c.k(e, MODELE_PART, "g_s"),
                    c.k(e, MODELE_PART, "D_min"), c.k(e, MODELE_PART, "D_max"),
                )
        }
    }

    /** Facteur `exp(c·max(0, ln(Dc/D)))` du modèle `recalage_petits_arbres` ; 1,0 si un terme est absent ou nul. */
    private class Recalage(val c: Double, val dc: Double) {
        fun facteur(d: Double): Double {
            val h = if (dc > 0 && d > 0) max(0.0, ln(dc / d)) else 0.0
            return if (c == 0.0 || h == 0.0) 1.0 else exp(c * h)
        }

        companion object {
            fun lire(c: Constantes, e: String, terme: String, termeD: String) =
                Recalage(c.ou(e, MODELE_RECALAGE, terme, 0.0), c.ou(e, MODELE_RECALAGE, termeD, 0.0))
        }
    }

    private class Infradensite(
        val rhoMoyenne: Double, val rhoPente: Double, val facteur: Double,
        val dRef: Double, val pasD: Double, val kgParT: Double, val fractionCarbone: Double, val fer: Double?,
    ) {
        fun rho(d: Double): Double = (rhoMoyenne + rhoPente * (d - dRef) / pasD) * facteur

        fun ajouter(out: MutableMap<String, Double>, vAerien: Double, d: Double) {
            val b = finiPositif(vAerien * rho(d) / kgParT, BIOMASSE)
            val c = finiPositif(b * fractionCarbone, CARBONE)
            out[BIOMASSE] = b
            out[CARBONE] = c
            if (fer != null) { // (FER − 1) × aérien (ADR 0003 du paquet)
                val r = fer - 1.0
                out[BIOMASSE_SOUTERRAINE] = r * b
                out[CARBONE_SOUTERRAIN] = r * c
                out[BIOMASSE_TOTALE] = b + r * b
                out[CARBONE_TOTAL] = c + r * c
            }
        }

        private fun finiPositif(x: Double, quoi: String): Double {
            check(x.isFinite() && x >= 0) { "$quoi incohérent : $x (attendu : nombre fini >= 0)" }
            return x
        }

        companion object {
            fun lire(c: Constantes, e: String, groupe: String): Infradensite? =
                if (!c.a(e, "infradensite", "rho_moyenne")) null
                else Infradensite(
                    c.k(e, "infradensite", "rho_moyenne"), c.k(e, "infradensite", "rho_pente_10cm"),
                    c.k(e, "facteur_arbre_entier", "facteur"),
                    c.g("tous", "infradensite", "D_ref"), c.g("tous", "infradensite", "pas_D"),
                    c.g("tous", "conversion", "kg_par_t"), c.g(groupe, "carbone", "fraction_carbone"),
                    if (c.a(PaquetNemeton.GROUPE + groupe, "souterrain", "FER")) c.g(groupe, "souterrain", "FER") else null,
                )
        }
    }

    private sealed class Modele(val essence: String) {
        abstract fun valeurs(d: Double, h: Double, hMinDomaine: Double): Resultat

        /** Textes des motifs hors domaine (paquet_livrable.py `motifs_detail`), D et H finis, D > 0, H > H_refus. */
        abstract fun motifs(d: Double, h: Double, hMinDomaine: Double): List<String>

        companion object {
            fun lire(c: Constantes, essence: String): Modele {
                val feuillu = c.a(essence, "volume_feuillu", "a")
                val resineux = c.a(essence, "profil_tige_resineux", "k0")
                require(feuillu != resineux) {
                    "essence $essence : ni feuillu ni résineux, ou les deux (volume_feuillu / profil_tige_resineux)"
                }
                return if (feuillu) Feuillu.lire(c, essence) else Resineux.lire(c, essence)
            }
        }
    }

    private class Decoupe(val fmax: Double, val m: Double, val s: Double, val delta: Double, val dRefPente: Double) {
        fun fraction(d: Double): Double {
            val f7 = fmax / (1 + exp(-(ln(d) - m) / s))
            val corr = (min(d, dRefPente) / dRefPente).pow(delta)
            return min(f7 / corr, 1.0)
        }
    }

    /** Repli de classe (« autres feuillus ») : fraction commune sans correction de pente. */
    private class DecoupeClasse(val fmax: Double, val m: Double, val s: Double) {
        fun fraction(d: Double): Double = min(fmax / (1 + exp(-(ln(d) - m) / s)), 1.0)
    }

    private class Feuillu(
        essence: String,
        val a: Double, val b: Double, val c: Double, val sigma: Double,
        val dRef: Double, val hRef: Double, val facteurBiais: Double,
        val dMin: Double, val dMax: Double, val hMin: Double, val hMax: Double,
        val decoupe: Decoupe?, val classe: DecoupeClasse?, val part: Part?, val niveau: Recalage, val infra: Infradensite?,
    ) : Modele(essence) {
        override fun valeurs(d: Double, h: Double, hMinDomaine: Double): Resultat {
            val lf = a + b * (ln(d) - ln(dRef)) + c * (ln(h) - ln(hRef))
            val dm = d / 100
            val v = PI / 4 * (dm * dm) * h * exp(lf + facteurBiais * (sigma * sigma))
            val out = LinkedHashMap<String, Double>()
            val fraction = decoupe?.fraction(d) ?: classe?.fraction(d)
            val total = fraction?.let { v * it }
            if (total != null) out[V_BOIS_FORT_TOTAL] = total
            if (part != null && total != null) out[V_BOIS_FORT_TIGE] = (1.0 - part.g(d)) * total
            out[V_AERIEN] = v
            if (part != null && total != null) out[V_MENU_BOIS] = v - total
            infra?.ajouter(out, v, d)
            val f = niveau.facteur(d)
            val res = SORTIES.filter { it in out }.associateWith { if (f != 1.0) out.getValue(it) * f else out.getValue(it) }
            return Resultat(res)
        }

        override fun motifs(d: Double, h: Double, hMinDomaine: Double): List<String> {
            val mo = ArrayList<String>()
            val petit = h < hMinDomaine
            if (petit) mo += TEXTE_ALERTE
            if (d !in dMin..dMax) mo += TEXTE_ALERTE_D.format(virg(dMin), virg(dMax))
            if (!petit && h !in hMin..hMax) mo += TEXTE_ALERTE_H.format(virg(hMin), virg(hMax))
            return mo
        }

        companion object {
            fun lire(c: Constantes, e: String): Feuillu {
                val vf = "volume_feuillu"; val dom = "domaine_feuillu"
                val decoupe = if (!c.a(e, "fraction_decoupe", "f7_fmax")) null else Decoupe(
                    c.k(e, "fraction_decoupe", "f7_fmax"), c.k(e, "fraction_decoupe", "f7_m"),
                    c.k(e, "fraction_decoupe", "f7_s"), c.k(e, "correction_menu_bois", "delta_pente"),
                    c.g("feuillu", "correction_menu_bois", "D_ref_pente"),
                )
                val classe = if (decoupe != null || !c.a(e, MODELE_REPLI, "f7_fmax")) null else DecoupeClasse(
                    c.k(e, MODELE_REPLI, "f7_fmax"), c.k(e, MODELE_REPLI, "f7_m"), c.k(e, MODELE_REPLI, "f7_s"),
                )
                val marge = c.g("feuillu", dom, "marge_H")
                return Feuillu(
                    e,
                    c.k(e, vf, "a"), c.k(e, vf, "b_logD"), c.k(e, vf, "c_logH"), c.k(e, vf, "sigma_log"),
                    c.g("feuillu", vf, "D_ref"), c.g("feuillu", vf, "H_ref"), c.g("feuillu", vf, "facteur_biais_sigma2"),
                    c.k(e, dom, "D_min_calage") * c.g("feuillu", dom, "facteur_D_min"),
                    c.k(e, dom, "D_max_calage") * c.g("feuillu", dom, "facteur_D_max"),
                    c.k(e, dom, "H_min_calage") - marge,
                    c.k(e, dom, "H_max_calage") + marge,
                    decoupe, classe, Part.lire(c, e), Recalage.lire(c, e, "c_niveau", "D_charniere_niveau"),
                    Infradensite.lire(c, e, "feuillu"),
                )
            }
        }
    }

    private class Resineux(
        essence: String,
        val k0: Double, val k1: Double, val beta: Double, val lam: Double, val aK: Double, val x0: Double, val sx: Double,
        val h0: Double, val dRefProfil: Double, val nPoints: Int, val margeSommet: Double, val uMin: Double,
        val eA: Double, val eB: Double, val dPlafond: Double, val dRefExpansion: Double,
        val decoupeBoisFortM: Double, val hdMin: Double, val hdMax: Double,
        val part: Part?, val expansionRecalee: Recalage, val infra: Infradensite?,
    ) : Modele(essence) {
        override fun motifs(d: Double, h: Double, hMinDomaine: Double): List<String> {
            val mo = ArrayList<String>()
            if (h < hMinDomaine) mo += TEXTE_ALERTE
            val hd = h / (d / 100)
            if (hd !in hdMin..hdMax) mo += TEXTE_ALERTE_HD.format(virg(arrondi1(hd)), virg(hdMin), virg(hdMax))
            return mo
        }

        override fun valeurs(d: Double, h: Double, hMinDomaine: Double): Resultat {
            var e = expansion(d)
            val fr = expansionRecalee.facteur(d)
            if (fr != 1.0) e *= fr
            val v = tige(d, h, 0.0) * e
            val tige = tige(d, h, decoupeBoisFortM)
            val out = LinkedHashMap<String, Double>()
            out[V_BOIS_FORT_TIGE] = tige
            var incoherence: String? = null
            if (part != null) {
                if (tige > v) {
                    check(h < hMinDomaine) { "$essence D=$d H=$h : bois fort tige $tige > aérien $v dans le domaine" }
                    incoherence = TEXTE_INCOHERENCE
                } else {
                    out[V_BOIS_FORT_TOTAL] = min(tige / (1.0 - part.g(d)), v)
                }
            }
            out[V_AERIEN] = v
            if (part != null && V_BOIS_FORT_TOTAL in out) out[V_MENU_BOIS] = v - out.getValue(V_BOIS_FORT_TOTAL)
            infra?.ajouter(out, v, d)
            return Resultat(SORTIES.filter { it in out }.associateWith { out.getValue(it) }, incoherence)
        }

        fun expansion(d: Double): Double = exp(eA + eB * ln(min(d, dPlafond) / dRefExpansion))

        /** Volume de tige (m³) au-dessus du diamètre de découpe [dcutM] (m) : paquet_livrable.py `_tige`. */
        fun tige(d: Double, h: Double, dcutM: Double): Double {
            val dm = d / 100
            val termeA = aK * ln(d / dRefProfil)
            val longueur = h - h0 - margeSommet
            val pas = 1.0 / (nPoints - 1)
            var somme = 0.0
            var hPrec = 0.0
            var fPrec = 0.0
            for (i in 0 until nPoints) {
                val t = if (i == nPoints - 1) 1.0 else i * pas // np.linspace(0, 1, n) : dernier point exact
                val hg = h0 + t * longueur
                val x = ((hg - h0) / (h - h0)).coerceIn(0.0, 1.0)
                val u = max(1 - x, uMin)
                val kk = max(k0 + (k1 - k0) / (1 + exp(-(x - x0) / sx)) + termeA, 0.0)
                val dg = dm * exp(0.5 * kk * ln(u) + beta * (exp(-(hg - h0) / lam) - 1))
                val f = if (dg >= dcutM) PI * (dg * dg) / 4 else 0.0
                if (i > 0) somme += (hg - hPrec) * (f + fPrec) / 2.0 // np.trapezoid
                hPrec = hg
                fPrec = f
            }
            val cylindre = if (dm >= dcutM) h0 * PI * (dm * dm) / 4 else 0.0
            return somme + cylindre
        }

        companion object {
            fun lire(c: Constantes, e: String): Resineux {
                val p = "profil_tige_resineux"; val ex = "expansion_resineux"; val it = "integration_tige_resineux"
                val n = c.g("conifere", it, "n_points")
                require(n >= 2 && n == Math.rint(n)) { "n_points = $n : entier ≥ 2 attendu" }
                return Resineux(
                    e,
                    c.k(e, p, "k0"), c.k(e, p, "k1"), c.k(e, p, "beta"), c.k(e, p, "lam"),
                    c.k(e, p, "a"), c.k(e, p, "x0"), c.k(e, p, "sx"),
                    c.g("conifere", p, "h_ref"), c.g("conifere", p, "D_ref"), n.toInt(),
                    c.g("conifere", it, "marge_sommet"), c.g("conifere", it, "u_min"),
                    c.k(e, ex, "a"), c.k(e, ex, "b"), c.k(e, ex, "D_plafond"), c.g("conifere", ex, "D_ref"),
                    c.g("tous", "bois_fort", "diametre_decoupe_cm") / 100,
                    c.g("conifere", "domaine_resineux", "HD_min"), c.g("conifere", "domaine_resineux", "HD_max"),
                    Part.lire(c, e), Recalage.lire(c, e, "c_expansion", "D0_expansion"), Infradensite.lire(c, e, "conifere"),
                )
            }
        }
    }

    companion object {
        const val V_AERIEN = "V_aerien_total_m3"
        const val V_BOIS_FORT_TOTAL = "V_bois_fort_total_m3"
        const val V_BOIS_FORT_TIGE = "V_bois_fort_tige_m3"
        const val BIOMASSE = "biomasse_aerienne_t"
        const val CARBONE = "carbone_aerien_t"
        const val V_MENU_BOIS = "V_menu_bois_m3"
        const val BIOMASSE_SOUTERRAINE = "biomasse_souterraine_t"
        const val CARBONE_SOUTERRAIN = "carbone_souterrain_t"
        const val BIOMASSE_TOTALE = "biomasse_totale_t"
        const val CARBONE_TOTAL = "carbone_total_t"

        /** Les 10 sorties, dans l'ordre du paquet (`SORTIES` de paquet_livrable.py l. 82-84). */
        val SORTIES = listOf(
            V_AERIEN, V_BOIS_FORT_TOTAL, V_BOIS_FORT_TIGE, BIOMASSE, CARBONE, V_MENU_BOIS,
            BIOMASSE_SOUTERRAINE, CARBONE_SOUTERRAIN, BIOMASSE_TOTALE, CARBONE_TOTAL,
        )

        const val AUTRES_CONIFERES = "Autres_coniferes"
        internal const val MODELE_PART = "part_grosses_branches_bois_fort"
        internal const val MODELE_REPLI = "fraction_decoupe_repli_classe"
        internal const val MODELE_RECALAGE = "recalage_petits_arbres"

        // Textes du paquet 0.5.1, repris tels quels (paquet_livrable.py l. 109-122, 146-147).
        const val TEXTE_REFUS = "refus : H ≤ 1,30 m, aucun volume"
        const val TEXTE_REFUS_D = "refus : D ≤ 0 ou non fini, aucun volume"
        const val TEXTE_REFUS_H_NON_FINI = "refus : H non fini, aucun volume"
        const val TEXTE_NON_COUVERTE = "refus : essence non couverte (%s), aucun calcul"
        const val TEXTE_ALERTE = "hors domaine : H < 5 m, volume extrapolé"
        const val TEXTE_ALERTE_D = "hors domaine : D hors du domaine de calage de l'essence (%s à %s cm), volume extrapolé"
        const val TEXTE_ALERTE_H = "hors domaine : H hors du domaine de calage de l'essence (%s à %s m), volume extrapolé"
        const val TEXTE_ALERTE_HD = "hors domaine : H/D = %s hors de %s à %s, volume extrapolé"
        const val TEXTE_INCOHERENCE = "incohérence du paquet déclarée (ecarts_coherence) : tige > aérien, sorties IFN non calculées"

        /** `round(x, 1)` de Python : arrondi au pair de la valeur binaire exacte. */
        private fun arrondi1(x: Double): Double = java.math.BigDecimal(x).setScale(1, java.math.RoundingMode.HALF_EVEN).toDouble()

        /** Nombre au format des textes du paquet : virgule décimale, sans zéro inutile (7,2 ; 160 ; 83,6). */
        internal fun virg(x: Double): String =
            if (x == Math.rint(x)) x.toLong().toString()
            else arrondi1(x).toString().trimEnd('0').trimEnd('.').replace('.', ',')
    }
}

/** Essence utilisée et niveau de repli (`essence`, `genre`, `classe`) d'une entrée (repli D5). */
data class Repli(val essence: String, val niveau: String)
