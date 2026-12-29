package io.github.pobsteta.marculus.voice

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import fr.nemeton.terrain.voix.ArchiveIllisible
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Branchement de Marculus sur l'installation du modèle de `terrain-voix` (mission 369). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ModeleVoskTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Un modèle tel que `terrain` v0.5.0 le laissait : des fichiers et le témoin `.installe`. */
    private fun poserModele(nom: String): File {
        val dossier = File(context.filesDir, nom)
        File(dossier, "am").mkdirs()
        File(dossier, "am/final.mdl").writeText("x")
        File(dossier, ".installe").writeText(ModeleVosk.URL_MODELE)
        return dossier
    }

    @Test
    fun `un modele deja installe reste installe apres la montee`() {
        val dossier = poserModele("vosk-model-fr")

        assertTrue(ModeleVosk.estInstalle(context))
        assertTrue(ModeleVosk.reprendre(context).isSuccess)
        assertEquals(dossier, ModeleVosk.dossier(context))
        assertTrue(File(dossier, "am/final.mdl").isFile)
    }

    @Test
    fun `une bascule interrompue est reprise avant le chargement`() {
        poserModele("vosk-model-fr.ancien")

        assertTrue(ModeleVosk.reprendre(context).isSuccess)

        assertTrue(File(ModeleVosk.dossier(context), "am/final.mdl").isFile)
    }

    @Test
    fun `supprimer efface le modele`() = runBlocking {
        val dossier = poserModele("vosk-model-fr")

        ModeleVosk.supprimer(context)

        assertFalse(dossier.exists())
        assertFalse(ModeleVosk.estInstalle(context))
    }

    @Test
    fun `une erreur reseau s'affiche comme avant, sans prefixe de la bibliotheque`() {
        val message = ModeleVosk.messageErreur(ArchiveIllisible("réseau : Unable to resolve host"))

        assertEquals("Unable to resolve host", message)
    }
}
