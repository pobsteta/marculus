package fr.marculus.core.export

import fr.marculus.core.VolumesMartelage
import fr.marculus.core.model.ActionTige
import fr.marculus.core.model.AxeClasses
import fr.marculus.core.model.Contexte
import fr.marculus.core.model.EssenceColonne
import fr.marculus.core.model.EtatKanban
import fr.marculus.core.model.ModeMesure
import fr.marculus.core.model.PartsLot
import fr.nemeton.terrain.geo.Position
import fr.nemeton.terrain.gnss.QualiteFix
import fr.marculus.core.model.TarifCubage
import fr.marculus.core.model.TarifEssence
import fr.marculus.core.model.Tige
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExportCsvTest {

    private val contexte = Contexte(
        id = "c1",
        nom = "Parcelle 12",
        mode = ModeMesure.DIAMETRE,
        axe = AxeClasses(20, 30, 5),
        essences = listOf(EssenceColonne("Chêne", 0, 0), EssenceColonne("Hêtre", 0, 0)),
        increment = 1,
    )

    private fun tige(essence: String, classe: Int, action: ActionTige, t: Long) =
        Tige("u$t", "c1", essence, classe, action, horodatage = t, quantite = 1)

    @Test
    fun `le csv contient les sections totaux et journal`() {
        val journal = listOf(
            tige("Chêne", 20, ActionTige.PLUS, 1000L),
            tige("Chêne", 20, ActionTige.PLUS, 2000L),
            tige("Hêtre", 25, ActionTige.PLUS, 3000L),
        )
        val csv = ExportCsv.contexteCsv(contexte, journal)
        assertTrue(csv.contains("TOTAUX"))
        assertTrue(csv.contains("JOURNAL"))
        assertTrue(csv.contains("Chêne;20;2")) // total dérivé
        assertTrue(csv.contains("Parcelle 12"))
    }

    @Test
    fun `le journal exporte la qualite de fix et la precision`() {
        val tige = Tige(
            uuid = "u1", contexteId = "c1", essence = "Chêne", classe = 20,
            action = ActionTige.PLUS, horodatage = 1000L,
            position = Position(47.0, 8.0), qualiteFix = QualiteFix.RTK_FIXE, precisionM = 0.02,
        )
        val csv = ExportCsv.contexteCsv(contexte, listOf(tige))
        assertTrue(csv.contains("QualiteFix${";"}Precision_m"))
        assertTrue(csv.contains("RTK fixe"))
        assertTrue(csv.contains("0.02"))
    }

    @Test
    fun `un champ contenant le separateur est entoure de guillemets`() {
        val ctx = contexte.copy(nom = "Bois; du Roi")
        val csv = ExportCsv.contexteCsv(ctx, emptyList())
        assertTrue(csv.contains("\"Bois; du Roi\""))
    }

    // --- Format 2 : réimportable par Nemeton (brief nemetonshiny 2026-09-25) ---

    private val colonnesFormat1 = listOf(
        "Horodatage", "Essence", "Classe", "Action", "Quantite", "Hauteur", "QualiteArbre",
        "Latitude", "Longitude", "Operateur", "QualiteFix", "Precision_m",
    )

    /** Découpe une ligne CSV `;` en respectant les guillemets (échappement de `champ()`). */
    private fun cellules(ligne: String): List<String> {
        val res = mutableListOf<String>()
        val cour = StringBuilder()
        var entre = false
        var i = 0
        while (i < ligne.length) {
            val c = ligne[i]
            when {
                entre && c == '"' && ligne.getOrNull(i + 1) == '"' -> { cour.append('"'); i++ }
                c == '"' -> entre = !entre
                c == ';' && !entre -> { res.add(cour.toString()); cour.clear() }
                else -> cour.append(c)
            }
            i++
        }
        res.add(cour.toString())
        return res
    }

    private fun lignesJournal(csv: String): List<List<String>> {
        val lignes = csv.split("\n")
        val debut = lignes.indexOf("JOURNAL") + 2
        return lignes.drop(debut).filter { it.isNotEmpty() }.map(::cellules)
    }

    @Test
    fun `l en-tete du format 4 suit la ligne Contexte, dans l ordre`() {
        val ctx = contexte.copy(
            id = "act_20260923155141_xyz123",
            statut = EtatKanban.REALISEE,
            dateMartelage = 1_823_558_400_000L, // 2027-10-15T00:00:00Z
            modifie = 1_790_000_000_000L,
        )
        val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
        assertEquals(
            listOf(
                "Contexte;Parcelle 12",
                "FormatCsv;11",
                "ContexteId;act_20260923155141_xyz123",
                "Statut;REALISEE",
                "DateMartelage;2027-10-15",
                "Modifie;1790000000000",
                "Tarif;AUCUN",
                "TarifNumero;0",
                "CoefficientForme;0.5",
                "VolumeTigeTotalM3;0.0000",
                "VolumeBoisFortTotalM3;0.0000",
                "SurfaceTerriereTotaleM2;0.0000",
                "NbTigesNonCubees;0",
                "Mode;DIAMETRE",
                "Increment;1",
            ),
            lignes.take(15),
        )
    }

    @Test
    fun `format 6 - tarif par essence et steres par m3 en en-tete`() {
        val ctx = contexte.copy(
            tarif = TarifCubage.SCHAEFFER_RAPIDE, tarifNumero = 9,
            tarifsEssence = mapOf("Hêtre" to TarifEssence(TarifCubage.SCHAEFFER_LENT, 11)),
            steresParM3 = 1.4,
        )
        val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
        val noms = ctx.essencesNoms.joinToString("|") { e ->
            if (e == "Hêtre") "Hêtre=SCHAEFFER_LENT:11" else "$e=SCHAEFFER_RAPIDE:9"
        }
        assertTrue("TarifsEssence;$noms" in lignes, lignes.joinToString("\n"))
        assertTrue("SteresParM3;1.4" in lignes)
        assertTrue(lignes.indexOf("SteresParM3;1.4") < lignes.indexOf("Journal;COMPLET"))
    }

    @Test
    fun `format 8 - un reglage d'essence hors contexte est liste apres les essences, trie`() {
        val ctx = contexte.copy(
            partsLot = mapOf("Zzz" to PartsLot(tige = false, houppier = true), "Aaa" to PartsLot(tige = true, houppier = false)),
        )
        val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
        val attendu = ctx.essencesNoms.joinToString("|") { "$it=tige:1,houppier:1" } +
            "|Aaa=tige:1,houppier:0|Zzz=tige:0,houppier:1"
        assertTrue("PartsLot;$attendu" in lignes, lignes.joinToString("\n"))
    }

    @Test
    fun `format 7 - commune SER et millesime en en-tete, vides par defaut`() {
        val vide = ExportCsv.contexteCsv(contexte, emptyList()).split("\n")
        assertTrue("CommuneInsee;" in vide && "Ser;" in vide && "MillesimeTarifs;" in vide)
        val ctx = contexte.copy(communeInsee = "21295", ser = "C20", millesimeTarifs = "IFN 2005-2025")
        val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
        assertTrue("CommuneInsee;21295" in lignes)
        assertTrue("Ser;C20" in lignes)
        assertTrue("MillesimeTarifs;IFN 2005-2025" in lignes)
        assertTrue(lignes.indexOf("MillesimeTarifs;IFN 2005-2025") < lignes.indexOf("Journal;COMPLET"))
    }

    @Test
    fun `date de martelage vide quand le contexte n en a pas`() {
        val lignes = ExportCsv.contexteCsv(contexte, emptyList()).split("\n")
        assertTrue("DateMartelage;" in lignes)
        assertTrue("Statut;PROPOSEE" in lignes)
    }

    @Test
    fun `le journal compte 31 colonnes dont les 15 du format 2 inchangees`() {
        val tige = Tige(
            uuid = "6f1c-uuid", contexteId = "c1", essence = "Chêne", classe = 20,
            action = ActionTige.PLUS, horodatage = 1000L, hauteurTexte = "27-6AB", qualiteArbre = "B",
            position = Position(47.912345, 1.905432), operateur = "PO",
            parcelle = "B 7", qualiteFix = QualiteFix.RTK_FIXE, precisionM = 0.02, modifie = 1_790_000_000_000L,
        )
        val csv = ExportCsv.contexteCsv(contexte, listOf(tige))
        val lignes = csv.split("\n")
        val entete = cellules(lignes[lignes.indexOf("JOURNAL") + 1])
        assertEquals(31, entete.size)
        assertEquals(colonnesFormat1, entete.take(12))
        assertEquals(listOf("Uuid", "Parcelle", "Modifie"), entete.subList(12, 15))
        assertEquals(
            listOf(
                "VolumeTigeM3", "VolumeHouppierM3", "VolumeBoisFortTotalM3", "SurfaceTerriereM2", "Cubage", "Lot",
                "AffouageLotM3", "VolumeAerienTotalM3",
                "VersionNemeton", "EssenceNemeton", "NiveauRepliNemeton", "Motif", "AlerteNemeton",
                "MenuBoisM3", "BiomasseAerienneT", "CarboneAerienT",
            ),
            entete.drop(15),
        )
        val ligne = lignesJournal(csv).single()
        assertEquals(31, ligne.size)
        assertEquals("", ligne[20]) // hors affouage, pas de lot
        assertEquals(
            listOf(
                "1970-01-01T00:00:01Z", "Chêne", "20", "PLUS", "1", "27-6AB", "B",
                "47.912345", "1.905432", "PO", "RTK fixe", "0.02",
                "6f1c-uuid", "B 7", "1790000000000",
            ),
            ligne.take(15),
        )
    }

    @Test
    fun `aller-retour - les tiges du csv sont exactement celles du journal`() {
        // Le .marsync sérialise ce même journal (tige par tige, même uuid) : le CSV doit en porter
        // exactement les mêmes tiges, annulations comprises.
        val journal = listOf(
            Tige("u-a", "c1", "Chêne", 20, ActionTige.PLUS, horodatage = 3000L, quantite = 1),
            Tige("u-b", "c1", "Hêtre", 25, ActionTige.PLUS, horodatage = 1000L, quantite = 2),
            Tige("u-c", "c1", "Chêne", 20, ActionTige.ANNULATION, horodatage = 2000L, quantite = 1),
        )
        val duCsv = lignesJournal(ExportCsv.contexteCsv(contexte, journal))
            .map { c -> listOf(c[12], c[1], c[2], c[3], c[4]) }
            .toSet()
        val duJournal = journal.map { listOf(it.uuid, it.essence, it.classe.toString(), it.action.name, it.quantite.toString()) }
            .toSet()
        assertEquals(duJournal, duCsv)
    }

    @Test
    fun `un nom de contexte avec separateur et guillemet reste lisible`() {
        val ctx = contexte.copy(nom = "Bois; du \"Roi\"")
        val premiere = ExportCsv.contexteCsv(ctx, emptyList()).split("\n").first()
        assertEquals(listOf("Contexte", "Bois; du \"Roi\""), cellules(premiere))
    }

    // --- Format 4 : affouage ---

    @Test
    fun `affouage - en-tete et lot fige de chaque tige`() {
        val ctx = contexte.copy(affouage = true, volumeMaxLotM3 = 12.5)
        val journal = listOf(
            Tige("u-a", "c1", "Chêne", 20, ActionTige.PLUS, horodatage = 1000L, lot = 1),
            Tige("u-b", "c1", "Chêne", 20, ActionTige.PLUS, horodatage = 2000L, lot = 2),
        )
        val csv = ExportCsv.contexteCsv(ctx, journal)
        val lignes = csv.split("\n")
        assertTrue("Affouage;true" in lignes)
        assertTrue("VolumeMaxLotM3;12.5" in lignes)
        assertEquals(listOf("1", "2"), lignesJournal(csv).map { it[20] })
    }

    // --- Format 5 : houppier ---

    @Test
    fun `houppier - parts en en-tete, volumes d'affouage par tige et totaux nets`() {
        val ctx = contexte.copy(
            tarif = TarifCubage.SCHAEFFER_RAPIDE, tarifNumero = 8, affouage = true, volumeMaxLotM3 = 50.0,
            partHouppier = mapOf("Chêne" to 0.3),
        )
        val journal = listOf(
            Tige("u-a", "c1", "Chêne", 40, ActionTige.PLUS, horodatage = 1000L, lot = 1),
            Tige("u-b", "c1", "Hêtre", 40, ActionTige.PLUS, horodatage = 2000L, lot = 1),
        )
        val csv = ExportCsv.contexteCsv(ctx, journal)
        val lignes = csv.split("\n")
        val vTige = VolumesMartelage.cubage(ctx, journal[0]).volumeTigeM3
        val h = vTige * 0.3 / 0.7
        assertTrue("PartHouppier;Chêne=0.3" in lignes)
        // Schaeffer : le houppier vient de la part de l'essence (Chêne seulement).
        assertTrue("VolumeHouppierTotalM3;${"%.4f".format(Locale.ROOT, h)}" in lignes)
        // Mission 026 : par défaut tige et houppier comptent (Chêne T + H, Hêtre T).
        assertTrue("AffouageLotTotalM3;${"%.4f".format(Locale.ROOT, h + 2 * vTige)}" in lignes)
        val j = lignesJournal(csv)
        assertEquals(31, j[0].size)
        assertEquals(vTige, j[0][15].toDouble(), 1e-6) // VolumeTigeM3
        assertEquals(h, j[0][16].toDouble(), 1e-6) // VolumeHouppierM3
        assertEquals(vTige + h, j[0][17].toDouble(), 1e-6) // VolumeBoisFortTotalM3
        assertEquals(vTige + h, j[0][21].toDouble(), 1e-6) // AffouageLotM3 : tige + houppier (mission 026)
        assertEquals(0.0, j[1][16].toDouble(), 1e-6)
        assertEquals(vTige, j[1][21].toDouble(), 1e-6) // Hêtre sans part : l'arbre entier
    }

    @Test
    fun `houppier - hors affouage le houppier est la, la colonne d'affouage vide`() {
        val ctx = contexte.copy(tarif = TarifCubage.SCHAEFFER_RAPIDE, tarifNumero = 8, partHouppier = mapOf("Chêne" to 0.3))
        val csv = ExportCsv.contexteCsv(ctx, listOf(Tige("u-a", "c1", "Chêne", 40, ActionTige.PLUS, horodatage = 1L)))
        val ligne = lignesJournal(csv).single()
        assert(ligne[16].toDouble() > 0.0)
        assertEquals("", ligne.last())
        assertTrue("PartHouppier;" in ExportCsv.contexteCsv(contexte, emptyList()).split("\n"))
    }

    @Test
    fun `export net - ni annulations ni tiges annulees, totaux inchanges`() {
        val journal = listOf(
            Tige("u-a", "c1", "Chêne", 20, ActionTige.PLUS, horodatage = 1000L),
            Tige("u-b", "c1", "Chêne", 20, ActionTige.PLUS, horodatage = 2000L),
            Tige("u-x", "c1", "Chêne", 20, ActionTige.ANNULATION, horodatage = 3000L),
        )
        val complet = ExportCsv.contexteCsv(contexte, journal)
        val net = ExportCsv.contexteCsv(contexte, journal, net = true)
        assertTrue("Journal;COMPLET" in complet.split("\n"))
        assertTrue("Journal;NET" in net.split("\n"))
        assertEquals(listOf("u-a"), lignesJournal(net).map { it[12] })
        assertEquals(3, lignesJournal(complet).size)
        assertEquals(complet.substringBefore("JOURNAL").replace("COMPLET", "NET"), net.substringBefore("JOURNAL"))
    }

    // --- Format 3 : volumes (brief nemetonshiny 2026-09-25) ---

    @Test
    fun `volumes du csv identiques au calcul partage avec le marsync et l ecran Statut`() {
        val ctx = contexte.copy(tarif = TarifCubage.EMERGE)
        val journal = listOf(
            Tige("u-a", "c1", "Hêtre", 25, ActionTige.PLUS, horodatage = 1000L, hauteurTexte = "22"),
            Tige("u-b", "c1", "Hêtre", 25, ActionTige.PLUS, horodatage = 2000L, hauteurTexte = "26"),
            Tige("u-c", "c1", "Chêne", 30, ActionTige.PLUS, horodatage = 3000L), // sans hauteur
            Tige("u-x", "c1", "Hêtre", 25, ActionTige.ANNULATION, horodatage = 4000L),
        )
        val csv = ExportCsv.contexteCsv(ctx, journal)
        val lignes = csv.split("\n")
        val attendu = VolumesMartelage.totaux(ctx, journal)
        assertTrue("VolumeTigeTotalM3;${"%.4f".format(Locale.ROOT, attendu.volumeTigeM3)}" in lignes)
        assertTrue("VolumeBoisFortTotalM3;${"%.4f".format(Locale.ROOT, attendu.volumeBoisFortTotalM3)}" in lignes)
        assertTrue("VolumeAerienTotalM3;${"%.4f".format(Locale.ROOT, attendu.volumeAerienTotalM3)}" in lignes)
        assertTrue("NbTigesNonCubees;1" in lignes)
        lignesJournal(csv).forEach { c ->
            val t = journal.single { it.uuid == c[12] }
            val v = VolumesMartelage.cubage(ctx, t)
            assertEquals(v.volumeTigeM3, c[15].toDouble(), 1e-6)
            assertEquals(v.volumeHouppierM3, c[16].toDouble(), 1e-6)
            assertEquals(v.volumeBoisFortTotalM3, c[17].toDouble(), 1e-6)
            assertEquals(v.surfaceTerriereM2, c[18].toDouble(), 1e-6)
            assertEquals(v.cubage, c[19])
            // Format 9 : aérien total unitaire en dernière colonne, seulement pour une tige cubée par EMERGE.
            if (v.cubage == VolumesMartelage.Methode.EMERGE) assertEquals(v.volumeAerienTotalM3, c[22].toDouble(), 1e-6) else assertEquals("", c[22])
        }
        assertEquals("NON_CUBABLE", lignesJournal(csv).single { it[12] == "u-c" }[19])
    }

    @Test
    fun `les decimaux des volumes restent a point meme en francais`() {
        val defaut = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            val ctx = contexte.copy(tarif = TarifCubage.SCHAEFFER_RAPIDE, tarifNumero = 8)
            val csv = ExportCsv.contexteCsv(ctx, listOf(Tige("u", "c1", "Chêne", 30, ActionTige.PLUS, horodatage = 1L)))
            val ligne = lignesJournal(csv).single()
            assertTrue(ligne[15].contains('.') && !ligne[15].contains(','))
            assertEquals("SCHAEFFER_RAPIDE:8", ligne[19])
        } finally {
            Locale.setDefault(defaut)
        }
    }

    // --- Mission 009 : numéro de tarif à 0 hors Schaeffer ---

    @Test
    fun `un tarif EMERGE par essence est exporte avec le numero 0`() {
        val ctx = contexte.copy(
            tarif = TarifCubage.SCHAEFFER_RAPIDE, tarifNumero = 9,
            tarifsEssence = mapOf("Hêtre" to TarifEssence(TarifCubage.EMERGE, 9)),
        )
        val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
        val noms = ctx.essencesNoms.joinToString("|") { e ->
            if (e == "Hêtre") "Hêtre=EMERGE:0" else "$e=SCHAEFFER_RAPIDE:9"
        }
        assertTrue("TarifsEssence;$noms" in lignes, lignes.joinToString("\n"))
    }

    @Test
    fun `un tarif AUCUN par essence est exporte avec le numero 0`() {
        val ctx = contexte.copy(
            tarif = TarifCubage.SCHAEFFER_RAPIDE, tarifNumero = 9,
            tarifsEssence = mapOf("Chêne" to TarifEssence(TarifCubage.AUCUN, 5)),
        )
        val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
        val ligne = lignes.first { it.startsWith("TarifsEssence;") }
        assertTrue("Chêne=AUCUN:0" in ligne, ligne)
        assertTrue("Hêtre=SCHAEFFER_RAPIDE:9" in ligne, ligne)
    }

    @Test
    fun `un contexte EMERGE ou AUCUN avec un ancien numero exporte TarifNumero 0`() {
        for (t in listOf(TarifCubage.EMERGE, TarifCubage.AUCUN)) {
            val ctx = contexte.copy(tarif = t, tarifNumero = 9)
            val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
            val i = lignes.indexOf("Tarif;${t.name}")
            assertTrue(i >= 0, lignes.joinToString("\n"))
            assertEquals("TarifNumero;0", lignes[i + 1], "tarif $t")
        }
    }

    @Test
    fun `un Schaeffer garde son numero dans TarifNumero`() {
        val ctx = contexte.copy(tarif = TarifCubage.SCHAEFFER_LENT, tarifNumero = 9)
        val lignes = ExportCsv.contexteCsv(ctx, emptyList()).split("\n")
        assertEquals("TarifNumero;9", lignes[lignes.indexOf("Tarif;SCHAEFFER_LENT") + 1])
    }

    @Test
    fun `aucun csv n'exporte EMERGE ou AUCUN suivi d'un numero non nul`() {
        val ctx = contexte.copy(
            tarif = TarifCubage.EMERGE, tarifNumero = 9,
            tarifsEssence = mapOf(
                "Chêne" to TarifEssence(TarifCubage.EMERGE, 12),
                "Hêtre" to TarifEssence(TarifCubage.AUCUN, 4),
            ),
        )
        val csv = ExportCsv.contexteCsv(ctx, emptyList())
        assertTrue(Regex("(EMERGE|AUCUN):[1-9]").find(csv) == null, csv)
    }
}
