package fr.marculus.core.nemeton

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Repli D5 (mission 281) rejoué contre `resolution_controle.csv` du paquet 0.5.1, et textes d'alerte du paquet. */
class RepliEtAlerteNemetonTest {
    private val tarif by lazy { PaquetDeTest.charger() }

    private val resolution: List<List<String>> by lazy {
        LectureCsvNemeton.lire(PaquetDeTest.resolutionOctets.toString(Charsets.UTF_8)).also {
            assertEquals(listOf("code_entree", "essence_utilisee", "niveau_repli"), it[0])
        }.drop(1).filter { it.isNotEmpty() && it[0].isNotEmpty() }
    }

    @Test
    fun `resolution_controle compte 236 entrees, toutes retrouvees par le moteur`() {
        assertEquals(236, resolution.size)
        for ((code, essence, niveau) in resolution) {
            assertEquals(Repli(essence, niveau), tarif.resoudre(code), "entrée $code")
        }
    }

    @Test
    fun `chaque code Marculus de la table du paquet se resout, RDV sans essence`() {
        val lignes = LectureCsvNemeton.lire(PaquetDeTest.marculus).drop(1).filter { it.isNotEmpty() }
        assertEquals(169, lignes.size)
        for (l in lignes) assertNotNull(tarif.resoudre(l[0]), "code Marculus ${l[0]}")
        assertEquals(Repli("", ""), tarif.resoudre("RDV"))
    }

    @Test
    fun `D5 - pins et chene rouge replies au genre, essence utilisee rendue avec le resultat`() {
        // Brief du 2026-11-28 § 1b : codes 51, 53, 54, 57, 58 -> Pinus_sylvestris, code 4 -> Quercus_spec, niveau genre.
        for (code in listOf("51", "53", "54", "57", "58", "PEX", "P.M", "PCA")) {
            val s = assertNotNull(tarif.sorties(code, 20.0, 15.0), code)
            assertEquals("Pinus_sylvestris", s.essence, code)
            assertEquals("genre", s.niveauRepli, code)
            assertEquals(tarif.sorties("52", 20.0, 15.0)!!.valeurs, s.valeurs, code) // 0,2717 m³ aérien comme le code 52
        }
        for (code in listOf("4", "CHR")) {
            val s = assertNotNull(tarif.sorties(code, 20.0, 15.0), code)
            assertEquals("Quercus_spec", s.essence, code)
            assertEquals("genre", s.niveauRepli, code)
            assertTrue(abs(s.valeurs.getValue("V_aerien_total_m3") - 0.30972) < 5e-5, "0,30972 m³ (brief § 1b)")
        }
    }

    @Test
    fun `entree par nom du paquet, code zero-padde et code IFN entier`() {
        assertEquals(Repli("Fagus_sylvatica", "essence"), tarif.resoudre("Fagus_sylvatica"))
        assertEquals(tarif.resoudre("9"), tarif.resoudre("09"))
        assertNull(tarif.resoudre("Fagus"))
        assertNull(tarif.resoudre("0"))
    }

    @Test
    fun `alerte du hetre D hors calage, texte du paquet et motifs separes par point-virgule`() {
        // hêtre : D de 7,2 à 83,6 cm (8 x 0,9 ; 76 x 1,1), H de 6 à 39 m.
        val s = assertNotNull(tarif.sorties("9", 3.0, 10.0))
        assertEquals("hors domaine : D hors du domaine de calage de l'essence (7,2 à 83,6 cm), volume extrapolé", s.alerte)
        val deux = assertNotNull(tarif.sorties("9", 3.0, 2.0)).alerte
        assertEquals(
            "hors domaine : H < 5 m, volume extrapolé ; hors domaine : D hors du domaine de calage de l'essence (7,2 à 83,6 cm), volume extrapolé",
            deux,
        )
        assertEquals(
            "hors domaine : H hors du domaine de calage de l'essence (6 à 39 m), volume extrapolé",
            assertNotNull(tarif.sorties("9", 40.0, 41.0)).alerte,
        )
    }

    @Test
    fun `alerte du resineux H sur D, aucun motif de D pour un resineux`() {
        assertEquals(
            "hors domaine : H/D = 300 hors de 40 à 160, volume extrapolé",
            assertNotNull(tarif.sorties("62", 10.0, 30.0)).alerte,
        )
        assertNull(assertNotNull(tarif.sorties("62", 200.0, 100.0)).alerte) // D très grand, H/D = 50 : aucun motif de D
    }

    @Test
    fun `dans le domaine, pas d'alerte ni de refus`() {
        val s = assertNotNull(tarif.sorties("9", 40.0, 25.0))
        assertNull(s.alerte); assertNull(s.refus); assertNull(s.incoherence)
    }

    @Test
    fun `refus d'essence non couverte rendu avec l'entree d'origine pour RDV`() {
        assertTrue(assertNotNull(tarif.sorties("CAZ", 30.0, 25.0)).refus!!.contains("Autres_coniferes"))
    }
}
