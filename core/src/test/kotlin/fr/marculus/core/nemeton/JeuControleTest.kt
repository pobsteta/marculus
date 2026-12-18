package fr.marculus.core.nemeton

import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Un cas nommé par ligne du jeu de contrôle du paquet 0.5.1 (3 612 lignes) : le moteur doit redonner la valeur
 * (tolérance : PaquetDeTest.tolerance), sous le bon nom de sortie, avec le libellé d'essence de la ligne et la
 * version du paquet. Une valeur vide est un refus (H ≤ 1,30 m ou D ≤ 0) : aucune valeur, un texte de refus.
 */
@RunWith(Parameterized::class)
class JeuControleTest(
    @Suppress("unused") private val nom: String,
    private val ligne: PaquetDeTest.Ligne,
) {
    companion object {
        private val tarif: TarifNemeton by lazy { PaquetDeTest.charger() }

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cas(): Collection<Array<Any>> = PaquetDeTest.jeu.map { arrayOf<Any>(it.nom, it) }
    }

    @Test
    fun `la sortie est recalculee`() {
        val s = assertNotNull(tarif.sorties(ligne.code, ligne.d, ligne.h), "code ${ligne.code} couvert")
        assertEquals(ligne.essence, s.essence)
        assertEquals(PaquetDeTest.VERSION, s.version)
        if (ligne.refus) {
            assertNotNull(s.refus, "refus attendu (valeur vide)")
            assertTrue(s.valeurs.isEmpty(), "un refus ne rend aucune valeur")
            return
        }
        assertNull(s.refus)
        val obtenu = s.valeurs[ligne.sortie]
        assertNotNull(obtenu, "sortie ${ligne.sortie} absente de valeurs ${s.valeurs.keys}")
        val att = ligne.valeur
        val tol = PaquetDeTest.tolerance(att)
        assertTrue(kotlin.math.abs(obtenu - att) <= tol, "attendu $att, obtenu $obtenu, tolérance $tol")
    }
}
