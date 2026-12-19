package io.github.pobsteta.marculus.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import fr.marculus.core.export.ExportCsv
import fr.marculus.core.nemeton.NemetonEmbarque
import fr.marculus.core.nemeton.TarifNemeton
import io.github.pobsteta.marculus.data.db.ContexteEntity
import io.github.pobsteta.marculus.data.db.MarculusDatabase
import io.github.pobsteta.marculus.data.db.TigeEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Mission 283 : le `.marsync` d'un contexte NEMETON : version du paquet, motif, et VIDE (clé absente) jamais 0. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MarsyncNemetonTest {
    private lateinit var db: MarculusDatabase
    private lateinit var repo: SauvegardeRepository

    @Before
    fun ouvrir() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, MarculusDatabase::class.java).allowMainThreadQueries().build()
        repo = SauvegardeRepository(db.contexteDao(), db.tigeDao(), db.compteurConfigDao(), db.mergeDao(), ReferentielsRepository(ctx))
    }

    @After
    fun fermer() = db.close()

    private fun tige(uuid: String, h: String?) = TigeEntity(
        uuid = uuid, contexteId = "c1", essence = "Hêtre", classe = 40, action = "PLUS", horodatage = 1000L,
        quantite = 1, hauteurTexte = h, qualiteArbre = null, latitude = null, longitude = null, operateur = null, lot = 1,
    )

    private fun exporter(): JSONObject = runBlocking {
        db.contexteDao().inserer(
            ContexteEntity(
                id = "c1", nom = "N", mode = "DIAMETRE", classeMin = 20, classeMax = 80, classePas = 5,
                essences = "", commentaire = null, increment = 1, exporte = false, dateCreation = 0,
                operateur = null, tarif = "NEMETON", tarifNumero = 0, coefficientForme = 0.5, modifie = 1,
                affouage = true, volumeMaxLotM3 = 50.0,
            ),
        )
        listOf(tige("ok", "25"), tige("refus", "1"), tige("sans", null)).forEach { db.tigeDao().inserer(it) }
        JSONObject(repo.exporterJson())
    }

    private fun parUuid(j: JSONObject, u: String): JSONObject =
        (0 until j.getJSONArray("tiges").length()).map { j.getJSONArray("tiges").getJSONObject(it) }.first { it.getString("uuid") == u }

    @Test
    fun `tige cubee - version du paquet, essence utilisee, volumes et lot`() {
        val t = parUuid(exporter(), "ok")
        assertEquals(NemetonEmbarque.version, t.getString("versionNemeton"))
        assertEquals("Fagus_sylvatica", t.getString("essenceNemeton"))
        assertTrue(t.has("volumeTigeM3") && t.has("volumeBoisFortTotalM3") && t.has("affouageLotM3"))
    }

    @Test
    fun `refus - volumes et lot ABSENTS (jamais 0), motif du paquet`() {
        val t = parUuid(exporter(), "refus")
        for (k in listOf("volumeTigeM3", "volumeHouppierM3", "volumeBoisFortTotalM3", "volumeAerienTotalM3", "affouageLotM3")) {
            assertFalse(t.has(k), k)
        }
        assertEquals(TarifNemeton.TEXTE_REFUS, t.getString("motif"))
    }

    @Test
    fun `sans hauteur - aucun volume, aucun motif`() {
        val t = parUuid(exporter(), "sans")
        assertFalse(t.has("volumeTigeM3") || t.has("affouageLotM3") || t.has("motif"))
    }

    @Test
    fun `le contexte porte la version du paquet et le CSV est au format 11`() {
        val j = exporter()
        assertEquals(11, ExportCsv.FORMAT)
        assertTrue(j.getJSONArray("contextes").getJSONObject(0).getString("versionNemeton").isNotEmpty())
    }

    // Mission 284 (format 11) : menu bois, biomasse et carbone aériens par tige ; clés ABSENTES sinon, jamais 0.
    @Test
    fun `format 11 - trois sorties par arbre, cles absentes pour refus et sans hauteur`() {
        val j = exporter()
        val ok = parUuid(j, "ok")
        val ref = NemetonEmbarque.tarif.sorties("HET", 42.5, 25.0)!!.valeurs
        assertEquals(ref.getValue(TarifNemeton.V_MENU_BOIS), ok.getDouble("menuBoisM3"), 1e-9)
        assertEquals(ref.getValue(TarifNemeton.BIOMASSE), ok.getDouble("biomasseAerienneT"), 1e-9)
        assertEquals(ref.getValue(TarifNemeton.CARBONE), ok.getDouble("carboneAerienT"), 1e-9)
        for (u in listOf("refus", "sans")) {
            val t = parUuid(j, u)
            for (k in listOf("menuBoisM3", "biomasseAerienneT", "carboneAerienT")) assertFalse(t.has(k), "$u $k")
        }
    }
}
