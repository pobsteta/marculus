package io.github.pobsteta.marculus.ui.parametres

import io.github.pobsteta.marculus.ExportFichier
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.marculus.core.model.ChoixTheme
import fr.marculus.core.model.Reglages
import io.github.pobsteta.marculus.Appareil
import io.github.pobsteta.marculus.ui.BandeauCompact
import io.github.pobsteta.marculus.Langue
import io.github.pobsteta.marculus.R
import io.github.pobsteta.marculus.data.LotRepository
import io.github.pobsteta.marculus.data.ReglagesRepository
import io.github.pobsteta.marculus.ui.lot.DialogueResultatLot
import io.github.pobsteta.marculus.ui.lot.rememberImportLot
import io.github.pobsteta.marculus.data.SauvegardeRepository
import io.github.pobsteta.marculus.voice.ModeleVosk
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.Locale
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val ENTREE_ZIP = "marculus.json"
private val FORMAT_HORODATAGE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParametresScreen(
    reglagesRepository: ReglagesRepository,
    sauvegardeRepository: SauvegardeRepository,
    lotRepository: LotRepository,
    onRetour: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val reglages by reglagesRepository.reglages.collectAsStateWithLifecycle(Reglages())
    fun maj(nouveau: Reglages) = scope.launch { reglagesRepository.enregistrer(nouveau) }

    var message by remember { mutableStateOf<String?>(null) }
    var restaurationUri by remember { mutableStateOf<Uri?>(null) }
    var choixLangue by remember { mutableStateOf(false) }
    var choixVoix by remember { mutableStateOf(false) }
    var ttsPret by remember { mutableStateOf(false) }
    val ttsParam = remember {
        lateinit var moteur: TextToSpeech
        moteur = TextToSpeech(context.applicationContext) { statut -> if (statut == TextToSpeech.SUCCESS) ttsPret = true }
        moteur
    }
    DisposableEffect(Unit) { onDispose { ttsParam.stop(); ttsParam.shutdown() } }
    val phraseTestVoix = stringResource(R.string.param_voix_test)

    val msgSauvegarde = stringResource(R.string.param_msg_sauvegarde)
    val msgRestauration = stringResource(R.string.param_msg_restauration)
    val msgIllisible = stringResource(R.string.param_msg_illisible)
    val msgFusion = stringResource(R.string.sync_msg_fusion)
    // Import d'un lot de chantiers : même composant que la liste des contextes.
    val importLot = rememberImportLot(lotRepository)

    // Sauvegarde directe dans Téléchargements/Marculus/ (visible en USB avec sa vraie taille).
    fun sauvegarder() {
        scope.launch {
            val json = sauvegardeRepository.exporterJson()
            val nom = "marculus-sauvegarde-${LocalDateTime.now().format(FORMAT_HORODATAGE)}.zip"
            val emplacement = ExportFichier.enregistrer(context, nom, "application/zip") { os ->
                ZipOutputStream(os).use { zos ->
                    zos.putNextEntry(ZipEntry(ENTREE_ZIP))
                    zos.write(json.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }
            ExportFichier.annoncer(context, emplacement)
            if (emplacement != null) message = msgSauvegarde
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) restaurationUri = uri }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* accordée ou non : si refusée, la position ne sera simplement pas capturée */ }

    // Fusion (synchro multi-opérateurs) : union par UUID, atomique.
    val fusionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val texte = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                message = if (!texte.isNullOrBlank()) {
                    runCatching { sauvegardeRepository.fusionnerJson(texte) }.fold({ msgFusion }, { msgIllisible })
                } else {
                    msgIllisible
                }
            }
        }
    }


    Scaffold(
        topBar = {
            BandeauCompact(
                titre = stringResource(R.string.param_titre),
                navigationIcon = {
                    IconButton(onClick = onRetour) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.param_retour))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChoixThemeReglage(reglages.theme) { maj(reglages.copy(theme = it)) }
            LigneReglage(stringResource(R.string.param_veille_titre), stringResource(R.string.param_veille_desc), reglages.antiVeille) {
                maj(reglages.copy(antiVeille = it))
            }
            LigneReglage(stringResource(R.string.param_plein_titre), stringResource(R.string.param_plein_desc), reglages.pleinEcran) {
                maj(reglages.copy(pleinEcran = it))
            }
            LigneReglage(stringResource(R.string.param_vibration_titre), stringResource(R.string.param_vibration_desc), reglages.vibration) {
                maj(reglages.copy(vibration = it))
            }
            LigneReglage(stringResource(R.string.param_son_titre), stringResource(R.string.param_son_desc), reglages.sonClic) {
                maj(reglages.copy(sonClic = it))
            }
            LigneReglage(
                stringResource(R.string.param_gnss_titre),
                stringResource(R.string.param_gnss_desc),
                reglages.capturePosition,
            ) { active ->
                maj(reglages.copy(capturePosition = active))
                if (active &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            }
            LigneReglage(stringResource(R.string.param_gnss_ponctuel_titre), stringResource(R.string.param_gnss_ponctuel_desc), reglages.gnssPonctuel) {
                maj(reglages.copy(gnssPonctuel = it))
            }
            LigneReglage(stringResource(R.string.param_mnh_titre), stringResource(R.string.param_mnh_desc), reglages.estimerHauteurMnh) {
                maj(reglages.copy(estimerHauteurMnh = it))
            }
            LigneReglage(stringResource(R.string.param_annonce_nombre_titre), stringResource(R.string.param_annonce_nombre_desc), reglages.annonceNombre) {
                maj(reglages.copy(annonceNombre = it))
            }
            LigneReglage(stringResource(R.string.param_annonce_etiquette_titre), stringResource(R.string.param_annonce_etiquette_desc), reglages.annonceEtiquette) {
                maj(reglages.copy(annonceEtiquette = it))
            }
            LigneReglage(stringResource(R.string.param_annonce_avis_moins_titre), stringResource(R.string.param_annonce_avis_moins_desc), reglages.annonceAvisMoins) {
                maj(reglages.copy(annonceAvisMoins = it))
            }
            LigneReglage(stringResource(R.string.param_annonce_avis_plus_titre), stringResource(R.string.param_annonce_avis_plus_desc), reglages.annonceAvisPlus) {
                maj(reglages.copy(annonceAvisPlus = it))
            }
            LigneReglage(stringResource(R.string.param_volume_titre), stringResource(R.string.param_volume_desc), reglages.boutonsVolume) {
                maj(reglages.copy(boutonsVolume = it))
            }
            LigneReglage(stringResource(R.string.param_rouvrir_titre), stringResource(R.string.param_rouvrir_desc), reglages.rouvrirDernier) {
                maj(reglages.copy(rouvrirDernier = it))
            }
            LigneReglage(stringResource(R.string.param_code_essence_titre), stringResource(R.string.param_code_essence_desc), reglages.afficherCodeEssence) {
                maj(reglages.copy(afficherCodeEssence = it))
            }
            LigneReglage(stringResource(R.string.param_kanban_titre), stringResource(R.string.param_kanban_desc), reglages.vueKanban) {
                maj(reglages.copy(vueKanban = it))
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionDictee(reglages) { maj(it) }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            // Langue de l'application.
            val codeLangue = Langue.code(context)
            val libelleLangue = when (codeLangue) {
                "fr" -> stringResource(R.string.param_langue_fr)
                "en" -> stringResource(R.string.param_langue_en)
                else -> stringResource(R.string.param_langue_systeme)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.param_langue_titre), style = MaterialTheme.typography.titleMedium)
                    Text(libelleLangue, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { choixLangue = true }) { Text(stringResource(R.string.param_langue_changer)) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.param_voix_titre), style = MaterialTheme.typography.titleMedium)
                    Text(reglages.voixTts ?: stringResource(R.string.param_voix_defaut), style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { choixVoix = true }) { Text(stringResource(R.string.param_langue_changer)) }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(stringResource(R.string.param_sauvegarde_section), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.param_sauvegarde_desc), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { sauvegarder() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.param_sauvegarder))
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.param_restaurer)) }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(stringResource(R.string.sync_section), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.sync_desc), style = MaterialTheme.typography.bodySmall)
            // État local : évite que le curseur saute (l'aller-retour par DataStore est asynchrone).
            // On resynchronise depuis les réglages seulement quand le champ n'est pas en édition.
            var operateurTexte by remember { mutableStateOf(reglages.operateur ?: "") }
            var operateurEnEdition by remember { mutableStateOf(false) }
            LaunchedEffect(reglages.operateur, operateurEnEdition) {
                if (!operateurEnEdition) operateurTexte = reglages.operateur ?: ""
            }
            OutlinedTextField(
                value = operateurTexte,
                onValueChange = {
                    operateurTexte = it
                    maj(reglages.copy(operateur = it))
                },
                label = { Text(stringResource(R.string.sync_operateur)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { operateurEnEdition = it.isFocused },
            )
            Text(
                stringResource(R.string.sync_operateur_desc, Appareil.id(context).take(8)),
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = { fusionLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.sync_fusionner))
            }

            Text(stringResource(R.string.lot_desc), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = { importLot.lancer() },
                enabled = !importLot.enCours,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (importLot.enCours) R.string.lot_en_cours else R.string.lot_importer))
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionRtk(reglages) { maj(it) }
        }
    }

    if (choixLangue) {
        fun definirLangue(code: String) {
            choixLangue = false
            Langue.definir(context, code)
            (context as? Activity)?.recreate()
        }
        AlertDialog(
            onDismissRequest = { choixLangue = false },
            title = { Text(stringResource(R.string.param_langue_titre)) },
            text = {
                Column {
                    TextButton(onClick = { definirLangue("system") }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.param_langue_systeme), style = MaterialTheme.typography.bodyLarge)
                    }
                    TextButton(onClick = { definirLangue("fr") }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.param_langue_fr), style = MaterialTheme.typography.bodyLarge)
                    }
                    TextButton(onClick = { definirLangue("en") }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.param_langue_en), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choixLangue = false }) { Text(stringResource(R.string.param_annuler)) } },
        )
    }

    if (choixVoix) {
        // Langue active de l'application (fr/en ; « système » → locale de l'appareil, sinon fr) :
        // la liste des voix et la voix « par défaut » s'y conforment.
        val langueApp = when (Langue.code(context)) {
            "fr" -> "fr"
            "en" -> "en"
            else -> Locale.getDefault().language.takeIf { it == "fr" || it == "en" } ?: "fr"
        }
        val voixDispo = remember(ttsPret, langueApp) {
            ttsParam.voices
                ?.filter { it.locale.language == langueApp }
                ?.sortedBy { it.locale.toString() + it.name }
                ?: emptyList()
        }
        fun choisir(v: Voice?) {
            maj(reglages.copy(voixTts = v?.name))
            if (v != null) ttsParam.voice = v else ttsParam.language = Locale(langueApp)
            ttsParam.speak(phraseTestVoix, TextToSpeech.QUEUE_FLUSH, null, "test")
        }
        AlertDialog(
            onDismissRequest = { choixVoix = false },
            title = { Text(stringResource(R.string.param_voix_titre)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton(onClick = { choisir(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.param_voix_defaut), modifier = Modifier.fillMaxWidth())
                    }
                    voixDispo.forEach { v ->
                        TextButton(onClick = { choisir(v) }, modifier = Modifier.fillMaxWidth()) {
                            Text("${v.locale.displayLanguage} – ${v.name}", modifier = Modifier.fillMaxWidth())
                        }
                    }
                    if (voixDispo.isEmpty()) {
                        Text(stringResource(R.string.param_voix_aucune), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choixVoix = false }) { Text(stringResource(R.string.param_fermer)) } },
        )
    }

    restaurationUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { restaurationUri = null },
            title = { Text(stringResource(R.string.param_restaurer_titre)) },
            text = { Text(stringResource(R.string.param_restaurer_texte)) },
            confirmButton = {
                TextButton(onClick = {
                    restaurationUri = null
                    scope.launch {
                        val json = lireJsonDepuisZip(context, uri)
                        message = if (!json.isNullOrBlank()) {
                            sauvegardeRepository.importerJson(json)
                            msgRestauration
                        } else {
                            msgIllisible
                        }
                    }
                }) { Text(stringResource(R.string.param_restaurer)) }
            },
            dismissButton = { TextButton(onClick = { restaurationUri = null }) { Text(stringResource(R.string.param_annuler)) } },
        )
    }

    DialogueResultatLot(importLot)

    message?.let { texte ->
        AlertDialog(
            onDismissRequest = { message = null },
            confirmButton = { TextButton(onClick = { message = null }) { Text(stringResource(R.string.param_ok)) } },
            text = { Text(texte) },
        )
    }
}

private fun lireJsonDepuisZip(context: android.content.Context, uri: Uri): String? =
    context.contentResolver.openInputStream(uri)?.use { ins ->
        ZipInputStream(ins).use { zis ->
            var entree = zis.nextEntry
            var contenu: String? = null
            while (entree != null) {
                if (entree.name == ENTREE_ZIP) contenu = zis.readBytes().decodeToString()
                entree = zis.nextEntry
            }
            contenu
        }
    }

@Composable
private fun ChoixThemeReglage(valeur: ChoixTheme, onChange: (ChoixTheme) -> Unit) {
    var ouvert by remember { mutableStateOf(false) }
    @Composable
    fun libelle(choix: ChoixTheme) = stringResource(
        when (choix) {
            ChoixTheme.SYSTEME -> R.string.param_theme_systeme
            ChoixTheme.CLAIR -> R.string.param_theme_clair
            ChoixTheme.SOMBRE -> R.string.param_theme_sombre
        },
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(stringResource(R.string.param_theme_titre), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.param_theme_desc), style = MaterialTheme.typography.bodySmall)
        Box {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(role = Role.DropdownList) { ouvert = true },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(libelle(valeur), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = ouvert, onDismissRequest = { ouvert = false }) {
                for (choix in ChoixTheme.entries) {
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = { Text(libelle(choix)) },
                        trailingIcon = {
                            if (choix == valeur) {
                                Icon(Icons.Default.Check, contentDescription = stringResource(R.string.param_theme_choix_actuel))
                            }
                        },
                        onClick = {
                            ouvert = false
                            onChange(choix)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LigneReglage(titre: String, description: String, valeur: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = valeur, onCheckedChange = onChange)
    }
}

/**
 * Réglages de la dictée vocale : les déclencheurs push-to-talk (indépendants) et le modèle
 * acoustique. Le modèle est téléchargé à la demande — l'APK reste léger et la reconnaissance,
 * une fois le modèle installé, ne dépend plus du réseau.
 */
@Composable
private fun SectionDictee(reglages: Reglages, maj: (Reglages) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var installe by remember { mutableStateOf(ModeleVosk.estInstalle(context)) }
    var progression by remember { mutableStateOf<Float?>(null) }
    var erreur by remember { mutableStateOf<String?>(null) }

    val permissionMicro = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun demanderMicro() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionMicro.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Text(stringResource(R.string.voix_section), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.voix_section_desc), style = MaterialTheme.typography.bodySmall)
    LigneReglage(
        stringResource(R.string.param_ptt_ecran_titre),
        stringResource(R.string.param_ptt_ecran_desc),
        reglages.pttEcran,
    ) { actif ->
        maj(reglages.copy(pttEcran = actif))
        if (actif) demanderMicro()
    }
    LigneReglage(
        stringResource(R.string.param_ptt_volume_titre),
        stringResource(R.string.param_ptt_volume_desc),
        reglages.pttVolumeLong,
    ) { actif ->
        maj(reglages.copy(pttVolumeLong = actif))
        if (actif) demanderMicro()
    }

    Text(stringResource(R.string.voix_modele_titre), style = MaterialTheme.typography.titleSmall)
    Text(
        stringResource(if (installe) R.string.voix_modele_present else R.string.voix_modele_absent),
        style = MaterialTheme.typography.bodySmall,
    )
    val enCours = progression
    when {
        enCours != null -> {
            val pourcent = if (enCours < 0f) 0 else (enCours * 100).toInt()
            Text(stringResource(R.string.voix_modele_en_cours, pourcent), style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(
                progress = { enCours.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        installe -> OutlinedButton(
            onClick = {
                scope.launch {
                    ModeleVosk.supprimer(context)
                    installe = false
                }
            },
        ) { Text(stringResource(R.string.voix_modele_supprimer)) }

        else -> {
            Text(stringResource(R.string.voix_modele_conseil), style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                erreur = null
                progression = 0f
                scope.launch {
                    val resultat = ModeleVosk.telecharger(context) { progression = it }
                    progression = null
                    installe = ModeleVosk.estInstalle(context)
                    erreur = resultat.exceptionOrNull()?.let { ModeleVosk.messageErreur(context, it) }
                }
            }) { Text(stringResource(R.string.voix_modele_telecharger, ModeleVosk.TAILLE_MO)) }
        }
    }
    erreur?.let { Text(stringResource(R.string.voix_modele_erreur, it), style = MaterialTheme.typography.bodySmall) }
}
