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
import fr.marculus.core.nemeton.SortiesNemeton
import fr.marculus.core.nemeton.TarifNemeton
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Mission 284 : format 11 (sorties par arbre), classe hors grille, hauteur MNH muette, motifs parlés, part de houppier ignorée. */
class NemetonSuitesTest {
    private val ctx = Contexte(
        id = "c1", nom = "N", mode = ModeMesure.DIAMETRE, axe = AxeClasses(20, 90, 5),
        essences = listOf(EssenceColonne("Hêtre", 0, 0), EssenceColonne("Chêne", 0, 0)),
        tarifsEssence = mapOf("Hêtre" to TarifEssence(TarifCubage.NEMETON), "Chêne" to TarifEssence(TarifCubage.EMERGE)),
    )

    private fun plus(u: String, essence: String, h: String?) = Tige(u, "c1", essence, 40, ActionTige.PLUS, horodatage = 1, hauteurTexte = h)

    private fun journal(csv: String): List<List<String>> {
        val l = csv.split("\n"); val i = l.indexOf("JOURNAL")
        return l.drop(i + 1).filter { it.isNotBlank() }.map { it.split(";") }
    }

    @Test
    fun `CSV format 11 - trois colonnes en fin de ligne, valeurs du paquet, vides sinon`() {
        val csv = ExportCsv.contexteCsv(ctx, listOf(plus("a", "Hêtre", "25"), plus("b", "Hêtre", "1"), plus("c", "Hêtre", null), plus("d", "Chêne", "25")))
        val (entete, a, b, c, d) = journal(csv).let { listOf(it[0], it[1], it[2], it[3], it[4]) }
        assertEquals(listOf("MenuBoisM3", "BiomasseAerienneT", "CarboneAerienT"), entete.takeLast(3))
        assertEquals(31, entete.size)
        val ref = NemetonEmbarque.tarif.sorties("HET", 42.5, 25.0)!!.valeurs
        assertEquals("%.6f".format(java.util.Locale.ROOT, ref.getValue(TarifNemeton.V_MENU_BOIS)), a[28])
        assertEquals("%.6f".format(java.util.Locale.ROOT, ref.getValue(TarifNemeton.BIOMASSE)), a[29])
        assertEquals("%.6f".format(java.util.Locale.ROOT, ref.getValue(TarifNemeton.CARBONE)), a[30])
        for (ligne in listOf(b, c, d)) assertEquals(listOf("", "", ""), ligne.takeLast(3)) // refus, sans hauteur, hors NEMETON
        // un lecteur du format 10 lit les 28 premières colonnes : elles gardent leur place
        assertEquals("VersionNemeton", entete[23])
        assertEquals("AlerteNemeton", entete[27])
    }

    @Test
    fun `sortie absente du paquet - vide, jamais 0`() {
        val sansBio = VolumesMartelage.CubageTige(1.0, 0.0, 1.0, 1.0, 0.1, "NEMETON", SortiesNemeton(mapOf(TarifNemeton.V_MENU_BOIS to 0.2), null, null, null, "x", "essence", "v"))
        assertEquals(0.2, sansBio.menuBoisM3)
        assertNull(sansBio.biomasseAerienneT)
        assertNull(sansBio.carboneAerienT)
        assertNull(VolumesMartelage.CubageTige(0.0, 0.0, 0.0, 0.0, 0.0, "NEMETON", null, sansHauteur = true).menuBoisM3)
    }

    @Test
    fun `classe hors grille - detectee pour l'avertissement, bornes comprises`() {
        val axe = AxeClasses(20, 90, 5)
        assertTrue(axe.horsGrille(401))
        assertTrue(axe.horsGrille(15))
        assertFalse(axe.horsGrille(20))
        assertFalse(axe.horsGrille(90))
        assertFalse(axe.horsGrille(45))
    }

    @Test
    fun `hauteur estimee par le MNH - aucun avertissement, ni ecrit ni parle, tant qu'aucune hauteur n'est saisie`() {
        assertNull(Cubage.avertissementNemeton(ctx, "Hêtre", 40, null))
        assertTrue(Cubage.motifsVocauxNemeton(ctx, "Hêtre", 40, null).isEmpty())
    }

    @Test
    fun `motifs parles - refus de hauteur, hors domaine, rien dans le domaine ni hors NEMETON`() {
        assertEquals(listOf(MotifVocalNemeton.REFUS_HAUTEUR), Cubage.motifsVocauxNemeton(ctx, "Hêtre", 40, "1"))
        assertEquals(listOf(MotifVocalNemeton.HORS_DOMAINE), Cubage.motifsVocauxNemeton(ctx, "Hêtre", 40, "4"))
        assertTrue(Cubage.motifsVocauxNemeton(ctx, "Hêtre", 40, "25").isEmpty())
        assertTrue(Cubage.motifsVocauxNemeton(ctx, "Chêne", 40, "1").isEmpty())
    }

    @Test
    fun `part de houppier saisie puis NEMETON - gardee en base mais sans effet sur les volumes`() {
        val avec = ctx.copy(partHouppier = mapOf("Hêtre" to 0.4))
        assertEquals(Cubage.volumesUnitaire(ctx, "Hêtre", 40, "25"), Cubage.volumesUnitaire(avec, "Hêtre", 40, "25"))
        assertEquals(0.4, avec.partHouppier["Hêtre"])
    }
}
