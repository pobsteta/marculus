package io.github.pobsteta.marculus.ui.statut

import fr.marculus.core.VolumesMartelage
import fr.marculus.core.nemeton.TarifNemeton
import io.github.pobsteta.marculus.R
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Mission 283 : lignes de l'écran Statut pour NEMETON (« sur N sur M », « — » pour une sortie absente). */
class LignesNemetonTest {
    private fun totaux(s: Map<String, VolumesMartelage.SommeSortie>) =
        VolumesMartelage.Totaux(0.0, 0.0, 0.0, 0.0, 0.0, 0, sortiesNemeton = s)

    @Test
    fun `total partiel - sur 120 tiges sur 180`() {
        val l = lignesSortiesNemeton(totaux(mapOf(TarifNemeton.V_BOIS_FORT_TIGE to VolumesMartelage.SommeSortie(55.5, 120, 180))))
        val ligne = l.single()
        assertEquals(R.string.statut_nemeton_bois_fort_tige, ligne.libelle)
        assertTrue(ligne.partielle); assertEquals(120, ligne.nbAvec); assertEquals(180, ligne.nbTiges)
        assertEquals(55.5, ligne.total)
    }

    @Test
    fun `sortie absente - total null donc tiret, jamais 0`() {
        val l = lignesSortiesNemeton(totaux(mapOf(TarifNemeton.BIOMASSE to VolumesMartelage.SommeSortie(0.0, 0, 4))))
        assertNull(l.single().total)
        assertTrue(l.single().enTonnes)
    }

    @Test
    fun `sans tige NEMETON - aucune ligne`() {
        assertTrue(lignesSortiesNemeton(totaux(emptyMap())).isEmpty())
    }
}
