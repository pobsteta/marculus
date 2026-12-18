package fr.marculus.core.nemeton

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PaquetNemetonTest {

    // ---- le paquet embarqué est le paquet livré, octet pour octet ----

    @Test
    fun `les six fichiers embarques ont l'empreinte du manifeste`() {
        assertEquals(PaquetDeTest.hashDuManifeste("constantes.csv"), PaquetDeTest.sha256(PaquetDeTest.constantesOctets))
        assertEquals(PaquetDeTest.hashDuManifeste("jeu_controle.csv"), PaquetDeTest.sha256(PaquetDeTest.jeuOctets))
        assertEquals(PaquetDeTest.hashDuManifeste("ifn_vers_tarif.csv"), PaquetDeTest.sha256(PaquetDeTest.ifnOctets))
        assertEquals(PaquetDeTest.hashDuManifeste("correspondance_marculus_ifn.csv"), PaquetDeTest.sha256(PaquetDeTest.marculusOctets))
        assertEquals(PaquetDeTest.hashDuManifeste("resolution_controle.csv"), PaquetDeTest.sha256(PaquetDeTest.resolutionOctets))
    }

    @Test
    fun `empreintes du paquet v0_5_1 provisoire`() {
        // SHA-256 du brief de tarif-nemeton du 2026-11-28 (§ en-tête), relus sur origin/main 1faaf49 le 2026-12-18.
        assertEquals("a6a28b238e913fa45363976518a9c4b2df08ec8ca852483838e6709927ace189", PaquetDeTest.sha256(PaquetDeTest.constantesOctets))
        assertEquals("6d33ea7d003683eff4a0418c45df91107077d76a8091276cc0a2d376ac35335a", PaquetDeTest.sha256(PaquetDeTest.jeuOctets))
        assertEquals("13328bf447d35052c98e8e7c6031b66a71ff01fd2ae293d12d6e13a18014e338", PaquetDeTest.sha256(PaquetDeTest.manifesteOctets))
        assertEquals("525e04522df4fb4b4aca1d4519aa9b3443460678dbc9110f4a9b71dbc5b9f174", PaquetDeTest.sha256(PaquetDeTest.ifnOctets))
        assertEquals("96a0cd28d2b528d4e5a207b7aee5004f037d051993dd91469f54616dbae9335c", PaquetDeTest.sha256(PaquetDeTest.marculusOctets))
        assertEquals("7b0377b44404a87788703cf4f3818f81ab88d10ba60151db8220cbc82ada5656", PaquetDeTest.sha256(PaquetDeTest.resolutionOctets))
    }

    @Test
    fun `le jeu de controle compte 3612 lignes dont 42 refus`() {
        assertEquals(3612, PaquetDeTest.jeu.size)
        assertEquals(3612, PaquetDeTest.jeu.map { listOf(it.code, it.d, it.h, it.sortie) }.toSet().size, "doublon dans le jeu")
        assertEquals(42, PaquetDeTest.jeu.count { it.refus }) // 14 à H = 1,2 m et 28 de refus de D (brief § 3, point 4)
    }

    // ---- chargement : empreinte ----

    @Test
    fun `le paquet intact se charge et porte la version du manifeste`() {
        assertEquals("0.5.1-provisoire", PaquetDeTest.charger().version)
    }

    @Test
    fun `un octet change dans constantes refuse le chargement`() {
        val altere = PaquetDeTest.constantes.replaceFirst("-0.5308", "-0.5309")
        assertTrue(altere != PaquetDeTest.constantes)
        assertEquals(PaquetDeTest.constantes.length, altere.length)
        assertFails { PaquetNemeton.charger(altere, PaquetDeTest.manifeste, PaquetDeTest.ifn, PaquetDeTest.marculus) }
    }

    @Test
    fun `un octet ajoute en fin de constantes refuse le chargement`() {
        assertFails { PaquetNemeton.charger(PaquetDeTest.constantes + "\n", PaquetDeTest.manifeste, PaquetDeTest.ifn, PaquetDeTest.marculus) }
    }

    @Test
    fun `une ligne retiree de constantes refuse le chargement`() {
        val sansDerniere = PaquetDeTest.constantes.trimEnd('\n').substringBeforeLast('\n') + "\n"
        assertFails { PaquetNemeton.charger(sansDerniere, PaquetDeTest.manifeste, PaquetDeTest.ifn, PaquetDeTest.marculus) }
    }

    @Test
    fun `constantes vide refuse le chargement`() {
        assertFails { PaquetNemeton.charger("", PaquetDeTest.manifeste, PaquetDeTest.ifn, PaquetDeTest.marculus) }
    }

    @Test
    fun `une empreinte fausse dans le manifeste refuse le chargement`() {
        val vrai = PaquetDeTest.hashDuManifeste("constantes.csv")
        val faux = PaquetDeTest.manifeste.replace(vrai, "0".repeat(64))
        assertTrue(faux != PaquetDeTest.manifeste)
        assertFails { PaquetNemeton.charger(PaquetDeTest.constantes, faux, PaquetDeTest.ifn, PaquetDeTest.marculus) }
    }

    @Test
    fun `la version est celle du manifeste`() {
        val m = PaquetDeTest.manifeste.replace("\"version\": \"0.5.1-provisoire\"", "\"version\": \"9.9.9-essai\"")
        assertTrue(m != PaquetDeTest.manifeste)
        val tarif = PaquetNemeton.charger(PaquetDeTest.constantes, m, PaquetDeTest.ifn, PaquetDeTest.marculus)
        assertEquals("9.9.9-essai", tarif.version)
        assertEquals("9.9.9-essai", assertNotNull(tarif.sorties("9", 30.0, 25.0)).version)
    }

    // ---- essences non couvertes : refus du paquet (et non plus null) ; entrée inconnue : null ----

    @Test
    fun `les codes 68 et 75 sont refuses comme essence non couverte`() {
        val t = PaquetDeTest.charger()
        for (code in listOf("68", "75")) {
            val s = assertNotNull(t.sorties(code, 30.0, 25.0), code)
            assertEquals("refus : essence non couverte (Autres_coniferes), aucun calcul", s.refus)
            assertEquals("Autres_coniferes", s.essence)
            assertEquals("classe", s.niveauRepli)
            assertTrue(s.valeurs.isEmpty())
        }
    }

    @Test
    fun `RDV est refuse sans essence`() {
        val s = assertNotNull(PaquetDeTest.charger().sorties("RDV", 30.0, 25.0))
        assertEquals("refus : essence non couverte (RDV sans essence), aucun calcul", s.refus)
        assertEquals("", s.essence)
    }

    @Test
    fun `une entree inconnue ou vide est nulle`() {
        val t = PaquetDeTest.charger()
        for (code in listOf("999", "", "hetre", "het")) assertNull(t.sorties(code, 30.0, 25.0), "code '$code'")
    }

    // ---- hors domaine : calcul et alerte, pas de refus ----
    // (les domaines ci-dessous sont ceux du paquet 0.5.1 ; la lecture exacte est contrôlée contre le jeu de contrôle)
    // Domaines (constantes.csv) : feuillu = [0,9 x D_min_calage ; 1,1 x D_max_calage] et [H_min_calage - 2 ; H_max_calage + 2]
    // (hêtre : D 8-76, H 8-37) ; résineux = H/D de 40 à 160 (H en m, D en m : D 30 cm, H 12 m à 48 m).

    @Test
    fun `hetre dans le domaine n'est pas hors domaine`() {
        val s = assertNotNull(PaquetDeTest.charger().sorties("9", 40.0, 25.0))
        assertFalse(s.horsDomaine)
    }

    @Test
    fun `hetre trop gros est hors domaine mais cube`() {
        val s = assertNotNull(PaquetDeTest.charger().sorties("9", 120.0, 25.0))
        assertTrue(s.horsDomaine)
        assertCalcule(s)
    }

    @Test
    fun `hetre trop haut est hors domaine mais cube`() {
        val s = assertNotNull(PaquetDeTest.charger().sorties("9", 40.0, 60.0))
        assertTrue(s.horsDomaine)
        assertCalcule(s)
    }

    @Test
    fun `hetre trop bas est hors domaine mais cube`() {
        val s = assertNotNull(PaquetDeTest.charger().sorties("9", 40.0, 2.0))
        assertTrue(s.horsDomaine)
        assertCalcule(s)
    }

    @Test
    fun `chene trop fin est hors domaine mais cube`() {
        // D_min_calage 12 : 0,9 x 12 = 10,8 cm ; D = 7,5 est en dessous.
        val s = assertNotNull(PaquetDeTest.charger().sorties("2", 7.5, 14.0))
        assertTrue(s.horsDomaine)
        assertCalcule(s)
    }

    @Test
    fun `epicea dans le domaine n'est pas hors domaine`() {
        // H/D = 25 m / 0,30 m = 83
        assertFalse(assertNotNull(PaquetDeTest.charger().sorties("62", 30.0, 25.0)).horsDomaine)
    }

    @Test
    fun `epicea trop elance est hors domaine mais cube`() {
        // H/D = 30 m / 0,10 m = 300 > 160
        val s = assertNotNull(PaquetDeTest.charger().sorties("62", 10.0, 30.0))
        assertTrue(s.horsDomaine)
        assertCalcule(s)
    }

    @Test
    fun `epicea trop trapu est hors domaine mais cube`() {
        // H/D = 5 m / 0,40 m = 12,5 < 40
        val s = assertNotNull(PaquetDeTest.charger().sorties("62", 40.0, 5.0))
        assertTrue(s.horsDomaine)
        assertCalcule(s)
    }

    @Test
    fun `autres feuillus hors enveloppe est hors domaine mais cube`() {
        for (code in listOf("29", "49")) {
            val s = assertNotNull(PaquetDeTest.charger().sorties(code, 150.0, 25.0), code)
            assertTrue(s.horsDomaine, code)
            assertCalcule(s)
        }
    }

    @Test
    fun `le hors domaine garde la meme liste de sorties que dans le domaine`() {
        val t = PaquetDeTest.charger()
        assertEquals(t.sorties("9", 40.0, 25.0)!!.valeurs.keys, t.sorties("9", 120.0, 25.0)!!.valeurs.keys)
        assertEquals(t.sorties("62", 30.0, 25.0)!!.valeurs.keys, t.sorties("62", 10.0, 30.0)!!.valeurs.keys)
    }

    private fun assertCalcule(s: SortiesNemeton) {
        assertTrue(s.valeurs.isNotEmpty())
        for ((k, v) in s.valeurs) assertTrue(v.isFinite() && v > 0.0, "$k = $v")
    }

    // ---- traçabilité : essence réellement utilisée, version ----

    @Test
    fun `l'essence est le libelle de la ligne utilisee, un code par ligne`() {
        val t = PaquetDeTest.charger()
        val attendu = mapOf(
            "2" to "Quercus_spec", "3" to "Quercus_spec", "9" to "Fagus_sylvatica", "11" to "Carpinus_betulus",
            "12" to "Betula_spec", "15" to "Acer_pseudoplatanus", "17" to "Fraxinus_excelsior",
            "29" to "Autres_feuillus", "49" to "Autres_feuillus", "52" to "Pinus_sylvestris",
            "61" to "Abies_alba", "62" to "Picea_abies", "63" to "Larix_decidua", "64" to "Pseudotsuga_menziesii",
        )
        for ((code, essence) in attendu) {
            val s = assertNotNull(t.sorties(code, 30.0, 25.0), code)
            assertEquals(essence, s.essence, code)
            assertEquals("0.5.1-provisoire", s.version, code)
        }
    }

    @Test
    fun `les deux codes de chene donnent les memes valeurs`() {
        val t = PaquetDeTest.charger()
        assertEquals(t.sorties("2", 40.0, 25.0)!!.valeurs, t.sorties("3", 40.0, 25.0)!!.valeurs)
    }

    @Test
    fun `une sortie absente n'est jamais zero`() {
        val t = PaquetDeTest.charger()
        // autres feuillus : ni biomasse ni carbone (ni souterrain), mais le bois fort par le repli de classe.
        assertTrue("V_bois_fort_tige_m3" in t.sorties("9", 40.0, 25.0)!!.valeurs) // 0.4.0 : tige des feuillus
        assertTrue("V_bois_fort_total_m3" in t.sorties("62", 30.0, 25.0)!!.valeurs) // 0.4.0 : total des résineux
        val af = t.sorties("29", 40.0, 25.0)!!.valeurs
        assertEquals(setOf("V_aerien_total_m3", "V_bois_fort_total_m3", "V_bois_fort_tige_m3", "V_menu_bois_m3"), af.keys)
    }
}
