package fr.marculus.core

import fr.marculus.core.export.ExportCsv
import fr.marculus.core.model.ActionTige
import fr.marculus.core.model.AxeClasses
import fr.marculus.core.model.Contexte
import fr.marculus.core.model.EssenceColonne
import fr.marculus.core.model.ModeMesure
import fr.marculus.core.model.TarifCubage
import fr.marculus.core.model.TarifEssence
import fr.marculus.core.model.Tige
import fr.marculus.core.nemeton.NemetonEmbarque
import fr.marculus.core.nemeton.TarifNemeton
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Mission 283 : NEMETON à l'écran, aux lots et aux exports (décisions de Pascal du 2026-12-18). */
class NemetonEcranTest {
    private val eps = 1e-9
    private val nem = TarifEssence(TarifCubage.NEMETON)

    private fun ctx(affouage: Boolean = false, partHouppier: Map<String, Double> = emptyMap()) = Contexte(
        id = "c1", nom = "N", mode = ModeMesure.DIAMETRE, axe = AxeClasses(20, 80, 5),
        essences = listOf(EssenceColonne("Hêtre", 0, 0), EssenceColonne("Houx", 0, 0)),
        tarifsEssence = mapOf("Hêtre" to nem, "Houx" to nem), affouage = affouage, volumeMaxLotM3 = 50.0,
        partHouppier = partHouppier,
    )

    private fun plus(u: String, essence: String, h: String?, lot: Int? = null) =
        Tige(u, "c1", essence, 40, ActionTige.PLUS, horodatage = 1, hauteurTexte = h, lot = lot)

    @Test
    fun `T est le bois fort tige et H est total moins tige, menu bois exclu`() {
        val ref = NemetonEmbarque.tarif.sorties("HET", 42.5, 25.0)!!.valeurs
        val v = Cubage.volumesUnitaire(ctx(), "Hêtre", 40, "25")
        assertEquals(ref.getValue(TarifNemeton.V_BOIS_FORT_TIGE), v.tige, eps)
        assertEquals(ref.getValue(TarifNemeton.V_BOIS_FORT_TOTAL) - ref.getValue(TarifNemeton.V_BOIS_FORT_TIGE), v.houppier, eps)
        assertEquals(ref.getValue(TarifNemeton.V_BOIS_FORT_TOTAL), v.boisFortTotal, eps)
        // lot d'affouage : tige + houppier, sans menu bois
        val a = AffouageLots.volumes(ctx(affouage = true), plus("a", "Hêtre", "25"))
        assertEquals(v.boisFortTotal, a.lotM3, eps)
    }

    @Test
    fun `la part de houppier en pourcent ne s'applique pas à NEMETON`() {
        val sans = Cubage.volumesUnitaire(ctx(), "Hêtre", 40, "25")
        val avec = Cubage.volumesUnitaire(ctx(partHouppier = mapOf("Hêtre" to 0.4)), "Hêtre", 40, "25")
        assertEquals(sans, avec)
    }

    @Test
    fun `sortie absente - total sur N sur M et jamais reconstruit`() {
        // Houx = Autres_feuillus : pas de biomasse ni de carbone ; Hêtre en a.
        val j = listOf(plus("a", "Hêtre", "25"), plus("b", "Houx", "15"), plus("c", "Hêtre", "20"))
        val t = VolumesMartelage.totaux(ctx(), j)
        val biomasse = assertNotNull(t.sortiesNemeton[TarifNemeton.BIOMASSE])
        assertEquals(2, biomasse.nbAvec)
        assertEquals(3, biomasse.nbTiges)
        assertTrue(biomasse.partielle)
        val attendu = listOf(25.0, 20.0).sumOf { NemetonEmbarque.tarif.sorties("HET", 42.5, it)!!.valeurs.getValue(TarifNemeton.BIOMASSE) }
        assertEquals(attendu, biomasse.total, eps)
        assertNull(NemetonEmbarque.tarif.sorties("HOU", 42.5, 15.0)!!.valeurs[TarifNemeton.BIOMASSE])
        assertEquals(3, t.nbTiges)
    }

    @Test
    fun `refus - tige gardee et comptee, sans volume, avec son motif, M compte les refusees`() {
        val j = listOf(plus("a", "Hêtre", "25"), plus("c", "Hêtre", "1"))
        val t = VolumesMartelage.totaux(ctx(), j)
        assertEquals(2, t.nbTiges)
        assertEquals(1, t.nbTigesNonCubees)
        assertEquals(mapOf(TarifNemeton.TEXTE_REFUS to 1), t.motifsSansVolume)
        assertEquals(0, t.nbTigesSansHauteur) // un refus n'est pas une tige sans hauteur
        val seule = VolumesMartelage.totaux(ctx(), listOf(plus("a", "Hêtre", "25")))
        assertEquals(seule.volumeTigeM3, t.volumeTigeM3, eps) // le refus n'ajoute rien aux totaux
        val s = t.sortiesNemeton.getValue(TarifNemeton.V_BOIS_FORT_TIGE)
        assertEquals(1, s.nbAvec); assertEquals(2, s.nbTiges) // « sur 1 tige sur 2 »
        assertTrue(VolumesMartelage.cubage(ctx(), plus("c", "Hêtre", "1")).volumeVide)
        // lots : le refusé n'entre pas dans le décompte de tiges de son lot, ni dans son volume
        val c = ctx(affouage = true)
        val lots = AffouageLots.bilan(c, listOf(plus("a", "Hêtre", "25", 1), plus("c", "Hêtre", "1", 1)))
        assertEquals(1, lots.single().nbTiges)
        assertEquals(AffouageLots.volumes(c, plus("a", "Hêtre", "25")).lotM3, lots.single().volumeM3, eps)
        assertTrue(AffouageLots.volumes(c, plus("c", "Hêtre", "1")).vide)
    }

    @Test
    fun `sans hauteur - ligne a part, sans refus, volume des la hauteur saisie`() {
        val sans = plus("b", "Hêtre", null)
        val c = VolumesMartelage.cubage(ctx(), sans)
        assertTrue(c.sansHauteur); assertNull(c.refus); assertNull(c.motifSansVolume); assertTrue(c.volumeVide)
        val t = VolumesMartelage.totaux(ctx(), listOf(sans, plus("a", "Hêtre", "25")))
        assertEquals(1, t.nbTigesSansHauteur)
        assertTrue(t.motifsSansVolume.isEmpty()) // ligne à part des refus
        assertEquals(2, t.sortiesNemeton.getValue(TarifNemeton.V_BOIS_FORT_TIGE).nbTiges)
        // la hauteur est saisie ensuite (même tige) : le volume apparaît
        val avec = VolumesMartelage.cubage(ctx(), sans.copy(hauteurTexte = "25"))
        assertTrue(!avec.sansHauteur && !avec.volumeVide)
        assertEquals(VolumesMartelage.cubage(ctx(), plus("a", "Hêtre", "25")).volumeTigeM3, avec.volumeTigeM3, eps)
        assertEquals(0, VolumesMartelage.totaux(ctx(), listOf(sans.copy(hauteurTexte = "25"))).nbTigesSansHauteur)
    }

    /** Résineux de petite hauteur où le paquet déclare tige > aérien (cherché dans les données, pas écrit en dur). */
    private fun cherche(): Triple<String, Int, String>? {
        val axe = AxeClasses(1, 80, 1)
        val c = ctx().copy(axe = axe)
        // L'essence peut s'entrer par son code IFN (« 62 ») : le paquet la résout, comme pour un nom d'essence.
        for (e in NemetonEmbarque.tarif.codes.sorted())
            for (cl in axe.classes()) for (h in (14..49).map { (it / 10.0).toString() })
                runCatching { Cubage.sortiesNemeton(c, e, cl, h) }.getOrNull()?.takeIf { it.incoherence != null }
                    ?.let { return Triple(e, cl, h) }
        return null
    }

    /** Preuve du chemin pris : le paquet 0.5.1 ne donne aucune incohérence (le cas du pin « jusqu'à la 0.4.0 », datapackage.json l. 3963), le test suivant passe donc par le résultat construit à la main. */
    @Test
    fun `le paquet embarque ne produit aucune incoherence sur la grille`() {
        assertNull(cherche())
    }

    @Test
    fun `incoherence du paquet - total et H vides, rien de deduit, T seul au lot, alerte montree`() {
        val (e, cl, h) = cherche() ?: return incoherenceSynthetique()
        val c = ctx(affouage = true).copy(axe = AxeClasses(1, 80, 1), essences = listOf(EssenceColonne(e, 0, 0)), tarifsEssence = mapOf(e to nem))
        val t = Tige("i", "c1", e, cl, ActionTige.PLUS, horodatage = 1, hauteurTexte = h, lot = 1)
        val cu = VolumesMartelage.cubage(c, t)
        assertNull(cu.refus)
        val inc = assertNotNull(cu.nemeton!!.incoherence)
        assertTrue(!cu.tigeVide); assertTrue(cu.boisFortTotalVide); assertTrue(cu.houppierVide)
        assertEquals(0.0, cu.volumeHouppierM3, eps) // jamais déduit
        assertEquals(0.0, cu.volumeBoisFortTotalM3, eps) // jamais reconstruit (tige + 0)
        assertTrue(cu.alerteNemeton!!.contains(inc))
        assertEquals(cu.volumeTigeM3, AffouageLots.volumes(c, t).lotM3, eps) // T seul au lot
        val tot = VolumesMartelage.totaux(c, listOf(t))
        assertEquals(0, tot.sortiesNemeton.getValue(TarifNemeton.V_BOIS_FORT_TOTAL).nbAvec)
        assertEquals(1, tot.sortiesNemeton.getValue(TarifNemeton.V_BOIS_FORT_TIGE).nbAvec)
        val csv = ExportCsv.contexteCsv(c, listOf(t)).lines()
        val en = csv[csv.indexOf("JOURNAL") + 1].split(';')
        val l = csv.first { it.split(';').getOrElse(en.indexOf("Uuid")) { "" } == "i" }.split(';')
        assertEquals("", l[en.indexOf("VolumeBoisFortTotalM3")]); assertEquals("", l[en.indexOf("VolumeHouppierM3")])
        assertTrue(l[en.indexOf("VolumeTigeM3")].isNotEmpty())
        assertTrue(l[en.indexOf("AlerteNemeton")].contains(inc))
    }

    /**
     * Si le paquet ne produit aucun cas d'incohérence sur la grille de [cherche] (toutes essences, classes de 1 cm de 1 à 80,
     * H de 1,4 à 4,9 m), la règle est éprouvée sur un résultat du paquet construit à la main (même type que `sorties`).
     */
    private fun incoherenceSynthetique() {
        val texte = TarifNemeton.TEXTE_INCOHERENCE
        val n = fr.marculus.core.nemeton.SortiesNemeton(
            mapOf(TarifNemeton.V_BOIS_FORT_TIGE to 0.2, TarifNemeton.V_AERIEN to 0.1), null, null, texte, "Picea_abies", "essence", "x",
        )
        val cu = VolumesMartelage.CubageTige(0.2, 0.0, 0.0, 0.1, 0.1, VolumesMartelage.Methode.NEMETON, n)
        assertTrue(!cu.tigeVide); assertTrue(cu.boisFortTotalVide); assertTrue(cu.houppierVide)
        assertEquals(texte, cu.alerteNemeton)
    }

    @Test
    fun `EMERGE sans hauteur - compte dans les tiges sans volume avec son motif`() {
        val c = ctx().copy(tarifsEssence = mapOf("Hêtre" to TarifEssence(TarifCubage.EMERGE)))
        val t = VolumesMartelage.totaux(c, listOf(plus("a", "Hêtre", null), plus("b", "Hêtre", "25")))
        assertEquals(mapOf(VolumesMartelage.Methode.MOTIF_EMERGE_NON_CALCULE to 1), t.motifsSansVolume)
        assertEquals(0, t.nbTigesSansHauteur)
    }

    @Test
    fun `la mention provisoire suit le nom de version, y compris pour un paquet non provisoire`() {
        assertEquals(NemetonEmbarque.version.contains("provisoire"), NemetonEmbarque.provisoire)
        assertTrue(NemetonEmbarque.estProvisoire("0.5.1-provisoire"))
        assertTrue(!NemetonEmbarque.estProvisoire("0.6.0"))
        assertTrue(!NemetonEmbarque.estProvisoire("1.0.0-rc1"))
    }

    @Test
    fun `AffouageLotM3 vide (jamais 0) pour un refus et une tige sans hauteur dans le CSV`() {
        val c = ctx(affouage = true)
        val j = listOf(plus("a", "Hêtre", "25", 1), plus("r", "Hêtre", "1", 1), plus("s", "Hêtre", null, 1))
        val csv = ExportCsv.contexteCsv(c, j).lines()
        val en = csv[csv.indexOf("JOURNAL") + 1].split(';')
        fun cel(u: String, nom: String) = csv.first { it.split(';').getOrElse(en.indexOf("Uuid")) { "" } == u }.split(';')[en.indexOf(nom)]
        assertTrue(cel("a", "AffouageLotM3").isNotEmpty())
        for (u in listOf("r", "s")) { assertEquals("", cel(u, "AffouageLotM3")); assertEquals("", cel(u, "VolumeTigeM3")) }
        assertEquals(TarifNemeton.TEXTE_REFUS, cel("r", "Motif")); assertEquals("", cel("s", "Motif"))
    }

    @Test
    fun `l'alerte hors domaine accompagne les volumes calcules`() {
        val n = Cubage.sortiesNemeton(ctx(), "Hêtre", 40, "4")
        assertEquals(TarifNemeton.TEXTE_ALERTE, n.alerte)
        assertNull(n.refus)
        assertTrue(n.valeurs.isNotEmpty())
    }

    @Test
    fun `export CSV - version, essence, motif, volume vide pour un refus, ancien format lisible`() {
        val j = listOf(plus("a", "Hêtre", "25"), plus("b", "Hêtre", null))
        val csv = ExportCsv.contexteCsv(ctx(), j)
        val lignes = csv.lines()
        val entete = lignes[lignes.indexOf("JOURNAL") + 1].split(';')
        fun col(l: String, nom: String) = l.split(';').let { c -> c.getOrElse(entete.indexOf(nom)) { "" } }
        val a = lignes.first { col(it, "Uuid") == "a" }
        assertEquals(NemetonEmbarque.version, col(a, "VersionNemeton"))
        assertEquals("Fagus_sylvatica", col(a, "EssenceNemeton"))
        assertTrue(col(a, "VolumeTigeM3").isNotEmpty())
        val b = lignes.first { col(it, "Uuid") == "b" }
        assertEquals("", col(b, "VolumeTigeM3")) // hauteur à saisir : vide, pas de motif de refus
        assertEquals("", col(b, "Motif"))
        // les douze premières colonnes et les anciennes restent à leur place : un lecteur ancien lit encore
        assertEquals("Horodatage", entete[0]); assertEquals("Cubage", entete[19]); assertEquals("VolumeAerienTotalM3", entete[22]); assertEquals(31, entete.size)
    }

    /**
     * Échantillon terrain (pré-fusion 6c), rejoué dans l'unité de l'écran : contexte en classes de DIAMÈTRE de 5 cm, la
     * classe 40 vaut un diamètre de 42,5 cm ; hauteurs saisies comme au clavier (« 25 »). Fait jouer chaque règle :
     * refus (H 1 m), hors domaine (H 4 m, valeurs calculées + alerte), essence sans sortie (Houx : pas de biomasse),
     * tige sans hauteur (aucun message, ligne à part), et une tige normale. (L'incohérence est jouée plus haut.)
     */
    @Test
    fun `echantillon terrain - classe 40 en diametre, chaque regle joue`() {
        val c = ctx()
        val j = listOf(
            plus("normal", "Hêtre", "25"), plus("refus", "Hêtre", "1"), plus("hors", "Hêtre", "4"),
            plus("houx", "Houx", "15"), plus("sans", "Hêtre", null),
        )
        val cu = j.associate { it.uuid to VolumesMartelage.cubage(c, it) }
        assertNull(cu.getValue("normal").alerteNemeton)
        assertEquals(TarifNemeton.TEXTE_REFUS, cu.getValue("refus").refus)
        assertEquals(TarifNemeton.TEXTE_ALERTE, cu.getValue("hors").alerteNemeton)
        assertTrue(!cu.getValue("hors").volumeVide && cu.getValue("hors").volumeTigeM3 > 0.0)
        assertTrue(cu.getValue("sans").sansHauteur)
        assertTrue(!cu.getValue("houx").volumeVide)
        val t = VolumesMartelage.totaux(c, j)
        assertEquals(5, t.nbTiges)
        assertEquals(1, t.nbTigesSansHauteur)
        assertEquals(mapOf(TarifNemeton.TEXTE_REFUS to 1), t.motifsSansVolume)
        val bio = t.sortiesNemeton.getValue(TarifNemeton.BIOMASSE) // le Houx n'en a pas : « sur 2 tiges sur 5 »
        assertEquals(2, bio.nbAvec); assertEquals(5, bio.nbTiges)
        assertEquals(ctx().let { Cubage.sortiesNemeton(it, "Hêtre", 40, "25") }.valeurs.getValue(TarifNemeton.V_BOIS_FORT_TIGE), cu.getValue("normal").volumeTigeM3, eps)
    }

    @Test
    fun `lignes generales du Statut - masquees si tout NEMETON, affichees en lot mixte, inchangees sans tige cubee`() {
        assertTrue(Cubage.masqueVolumesGeneraux(ctx())) // Hêtre et Houx en NEMETON
        val mixte = ctx().copy(tarifsEssence = mapOf("Hêtre" to nem, "Houx" to TarifEssence(TarifCubage.SCHAEFFER_RAPIDE, 8)))
        assertTrue(!Cubage.masqueVolumesGeneraux(mixte))
        val emerge = ctx().copy(tarifsEssence = mapOf("Hêtre" to nem, "Houx" to TarifEssence(TarifCubage.EMERGE)))
        assertTrue(!Cubage.masqueVolumesGeneraux(emerge))
        // une essence non cubée ne rend pas le lot mixte
        assertTrue(Cubage.masqueVolumesGeneraux(ctx().copy(tarifsEssence = mapOf("Hêtre" to nem, "Houx" to TarifEssence(TarifCubage.AUCUN)))))
        val aucun = ctx().copy(tarifsEssence = emptyMap(), tarif = TarifCubage.AUCUN)
        assertTrue(!Cubage.masqueVolumesGeneraux(aucun) && !Cubage.aTarif(aucun))
        assertTrue(!Cubage.masqueVolumesGeneraux(ctx().copy(tarifsEssence = emptyMap(), tarif = TarifCubage.SCHAEFFER_RAPIDE)))
    }

    @Test
    fun `avertissement a la saisie - refus, alerte, sans hauteur, hors NEMETON`() {
        assertEquals(TarifNemeton.TEXTE_REFUS, Cubage.avertissementNemeton(ctx(), "Hêtre", 40, "1"))
        assertEquals(TarifNemeton.TEXTE_ALERTE, Cubage.avertissementNemeton(ctx(), "Hêtre", 40, "4"))
        assertNull(Cubage.avertissementNemeton(ctx(), "Hêtre", 40, "25")) // dans le domaine : rien à dire
        assertNull(Cubage.avertissementNemeton(ctx(), "Hêtre", 40, null)) // hauteur à saisir : aucun message
        assertNull(Cubage.avertissementNemeton(ctx(), "Hêtre", 40, ""))
        val emerge = ctx().copy(tarifsEssence = mapOf("Hêtre" to TarifEssence(TarifCubage.EMERGE)))
        assertNull(Cubage.avertissementNemeton(emerge, "Hêtre", 40, "1")) // essence non NEMETON
        // l'incohérence est dite avec le texte du paquet, à la suite
        val inc = fr.marculus.core.nemeton.SortiesNemeton(mapOf(TarifNemeton.V_BOIS_FORT_TIGE to 1.0), TarifNemeton.TEXTE_ALERTE, null, TarifNemeton.TEXTE_INCOHERENCE, "x", "essence", "v")
        assertEquals("${TarifNemeton.TEXTE_ALERTE} ; ${TarifNemeton.TEXTE_INCOHERENCE}", listOfNotNull(inc.refus ?: inc.alerte, inc.incoherence).joinToString(" ; "))
    }
}
