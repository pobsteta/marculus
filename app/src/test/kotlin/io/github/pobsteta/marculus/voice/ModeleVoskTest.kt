package io.github.pobsteta.marculus.voice

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import fr.nemeton.terrain.voix.ArchiveIllisible
import fr.nemeton.terrain.voix.EspaceInsuffisant
import fr.nemeton.terrain.voix.SansGrammaireDynamique
import fr.nemeton.terrain.voix.StructureInvalide
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

    /** Verrou impossible à ouvrir (ici un dossier à sa place) : `reprendre()` échoue vraiment. */
    private fun bloquerReprise() = assertTrue(File(context.filesDir, "vosk-model-fr.verrou").mkdirs())

    @Test
    fun `un modele a temoin se charge meme si la reprise echoue`() {
        val dossier = poserModele("vosk-model-fr")
        bloquerReprise()
        assertTrue(ModeleVosk.reprendre(context).isFailure)

        assertEquals(dossier, ModeleVosk.preparerChargement(context))
    }

    @Test
    fun `sans temoin dans le dossier, l'echec de la reprise bloque le chargement`() {
        poserModele("vosk-model-fr.ancien")
        bloquerReprise()

        assertFailsWith<IOException> { ModeleVosk.preparerChargement(context) }
    }

    private fun poserAncienneArchive() =
        File(context.cacheDir, "modele-vosk.zip").apply { writeText("x") }

    @Test
    fun `supprimer efface l'archive laissee dans le cache par une ancienne version`() = runBlocking {
        val archive = poserAncienneArchive()

        ModeleVosk.supprimer(context)

        assertFalse(archive.exists())
    }

    @Test
    fun `telecharger efface l'archive laissee dans le cache par une ancienne version`() = runBlocking {
        val archive = poserAncienneArchive()
        bloquerReprise() // échoue avant tout accès au réseau

        assertTrue(ModeleVosk.telecharger(context) {}.isFailure)

        assertFalse(archive.exists())
    }

    private val erreurs = listOf(
        EspaceInsuffisant(12_300_000),
        StructureInvalide("graph/Gr.fst"),
        SansGrammaireDynamique(),
        ArchiveIllisible("réseau : Unable to resolve host"),
        ArchiveIllisible("zip tronqué"),
        IOException("détail système"),
    )

    private fun messages() = erreurs.map { ModeleVosk.messageErreur(context, it) }

    @Test
    @Config(qualifiers = "fr")
    fun `les erreurs d'installation sont dites en francais`() {
        assertEquals(
            listOf(
                "espace insuffisant, il manque 13 Mo",
                "modèle incomplet (fichier manquant : graph/Gr.fst)",
                "ce modèle ne convient pas à la dictée",
                "problème de réseau, vérifiez la connexion",
                "archive du modèle illisible",
                "erreur inattendue pendant l’installation du modèle",
            ),
            messages(),
        )
    }

    @Test
    @Config(qualifiers = "en")
    fun `les erreurs d'installation sont dites en anglais`() {
        assertEquals(
            listOf(
                "not enough space, 13 MB missing",
                "incomplete model (missing file: graph/Gr.fst)",
                "this model does not work with dictation",
                "network problem, check the connection",
                "unreadable model archive",
                "unexpected error while installing the model",
            ),
            messages(),
        )
    }
}
