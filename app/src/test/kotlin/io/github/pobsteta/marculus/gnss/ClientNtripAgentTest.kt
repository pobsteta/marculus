package io.github.pobsteta.marculus.gnss

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertTrue

/** La requête réellement envoyée au caster porte le nom de Marculus (mission 369). */
class ClientNtripAgentTest {

    /** Faux caster : lit les en-têtes de la requête, répond [reponse], ferme. */
    private fun requeteRecue(reponse: String, client: suspend (hote: String, port: Int) -> Unit): List<String> {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { serveur ->
            serveur.soTimeout = 10_000
            val lignes = mutableListOf<String>()
            val caster = thread {
                serveur.accept().use { s ->
                    s.soTimeout = 10_000
                    val entree = s.getInputStream().bufferedReader(Charsets.US_ASCII)
                    while (true) {
                        val ligne = entree.readLine() ?: break
                        if (ligne.isEmpty()) break
                        lignes += ligne
                    }
                    s.getOutputStream().apply { write(reponse.toByteArray(Charsets.US_ASCII)); flush() }
                }
            }
            runBlocking { client(serveur.inetAddress.hostAddress!!, serveur.localPort) }
            caster.join(10_000)
            assertTrue(lignes.isNotEmpty(), "aucune requête reçue")
            return lignes
        }
    }

    @Test
    fun `les corrections sont demandees sous le nom Marculus`() {
        val lignes = requeteRecue("ICY 200 OK\r\n") { hote, port ->
            ClientNtrip(hote, port, "MONTAGE", "u", "m").corrections().toList()
        }
        assertContains(lignes, "GET /MONTAGE HTTP/1.1")
        assertContains(lignes, "User-Agent: NTRIP Marculus")
    }

    @Test
    fun `la sourcetable est demandee sous le nom Marculus`() {
        val lignes = requeteRecue("SOURCETABLE 200 OK\r\n\r\nENDSOURCETABLE\r\n") { hote, port ->
            ClientNtrip.chargerMountpoints(hote, port)
        }
        assertContains(lignes, "GET / HTTP/1.1")
        assertContains(lignes, "User-Agent: NTRIP Marculus")
    }
}
