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
    fun `refus - tige gardee et comptee, sans volume, avec son motif`() {
        val j = listOf(plus("a", "Hêtre", "25"), plus("b", "Hêtre", null), plus("c", "Hêtre", "1"))
        val t = VolumesMartelage.totaux(ctx(), j)
        assertEquals(3, t.nbTiges)
        assertEquals(2, t.nbTigesNonCubees)
        assertEquals(mapOf(TarifNemeton.TEXTE_REFUS_H_NON_FINI to 1, TarifNemeton.TEXTE_REFUS to 1), t.motifsSansVolume)
        val seule = VolumesMartelage.totaux(ctx(), listOf(plus("a", "Hêtre", "25")))
        assertEquals(seule.volumeTigeM3, t.volumeTigeM3, eps) // les refus n'ajoutent rien aux totaux
        assertEquals(1, t.sortiesNemeton.getValue(TarifNemeton.V_BOIS_FORT_TIGE).nbTiges)
        // ni dans les lots
        val lots = AffouageLots.bilan(ctx(affouage = true), listOf(plus("a", "Hêtre", "25", 1), plus("b", "Hêtre", null, 1)))
        assertEquals(2, lots.single().nbTiges)
        assertEquals(AffouageLots.volumes(ctx(affouage = true), plus("a", "Hêtre", "25")).lotM3, lots.single().volumeM3, eps)
    }

    @Test
    fun `la mention provisoire suit le nom de version du paquet`() {
        val v = NemetonEmbarque.version
        assertEquals(v.contains("provisoire"), NemetonEmbarque.provisoire)
        assertEquals("Tarif NEMETON $v : valeurs non validées sur le terrain", NemetonEmbarque.mentionProvisoire)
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
        assertEquals("", col(b, "VolumeTigeM3"))
        assertEquals(TarifNemeton.TEXTE_REFUS_H_NON_FINI, col(b, "Motif"))
        // les douze premières colonnes et les anciennes restent à leur place : un lecteur ancien lit encore
        assertEquals("Horodatage", entete[0]); assertEquals("Cubage", entete[19]); assertEquals("VolumeAerienTotalM3", entete[22]); assertEquals(28, entete.size)
    }
}
