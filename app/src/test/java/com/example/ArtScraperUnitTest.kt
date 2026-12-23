package com.example

import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.data.remote.LibretroScraper
import com.example.util.TitleNormalizer
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.lang.reflect.Proxy
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class ArtScraperUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val validPngBytes = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    )

    private val validJpegBytes = byteArrayOf(
        0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
        0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
    )

    private val validWebpBytes = "RIFF\u0020\u0000\u0000\u0000WEBPVP8 ".toByteArray(Charsets.ISO_8859_1)
    private val validGifBytes = "GIF89a\u0001\u0000\u0001\u0000".toByteArray(Charsets.ISO_8859_1)

    private data class FakeDaoState(
        val games: MutableMap<String, GameEntity> = mutableMapOf(),
        val updates: MutableList<Triple<String, String?, String?>> = mutableListOf()
    )

    private fun createFakeDao(state: FakeDaoState): KoreDao {
        return Proxy.newProxyInstance(
            KoreDao::class.java.classLoader,
            arrayOf(KoreDao::class.java)
        ) { proxy, method, args ->
            when (method.name) {
                "updateArtwork" -> {
                    val gameId = args[0] as String
                    val box = args[1] as String?
                    val title = args[2] as String?
                    state.updates += Triple(gameId, box, title)
                    state.games[gameId]?.let { existing ->
                        state.games[gameId] = existing.copy(
                            boxartUrl = box,
                            titleScreenUrl = title,
                            scrapeAttempted = true
                        )
                    }
                    Unit
                }
                "getGameById" -> {
                    val gameId = args[0] as String
                    state.games[gameId]
                }
                "toString" -> "FakeKoreDao"
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.firstOrNull()
                else -> error("Unexpected KoreDao call in ArtScraperUnitTest: ${method.name}")
            }
        } as KoreDao
    }

    private fun buildClient(handler: (okhttp3.Request) -> Response): OkHttpClient {
        val interceptor = Interceptor { chain -> handler(chain.request()) }
        return OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()
    }

    private fun okResponse(
        request: okhttp3.Request,
        bodyBytes: ByteArray,
        contentType: String
    ): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_2)
        .code(200)
        .message("OK")
        .body(bodyBytes.toResponseBody(contentType.toMediaType()))
        .build()

    private fun errorResponse(request: okhttp3.Request, code: Int, message: String = "Error"): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_2)
            .code(code)
            .message(message)
            .body("error $code".toResponseBody("text/plain".toMediaType()))
            .build()

    private fun sampleGame(
        id: String,
        consoleSlug: String,
        title: String,
        fileName: String,
        filePath: String = "/roms/$consoleSlug/$fileName",
        boxartUrl: String? = null,
        titleScreenUrl: String? = null
    ) = GameEntity(
        id = id,
        consoleSlug = consoleSlug,
        title = title,
        cleanSearchTitle = TitleNormalizer.normalizeForMatch(title),
        filePath = filePath,
        fileName = fileName,
        fileSizeBytes = 1024L,
        boxartUrl = boxartUrl,
        titleScreenUrl = titleScreenUrl
    )

    // ── TitleNormalizer Tests ───────────────────────────────────────────────

    @Test
    fun titleNormalizer_handlesDiacriticsApostrophesArticlesAndRomanNumerals() {
        val index = TitleNormalizer.buildArtIndex(
            listOf(
                "Pokemon - HeartGold Version (USA).png",
                "Okami (USA).png",
                "Legend of Zelda, The - Link's Awakening (USA).png",
                "Final Fantasy VII (USA) (Disc 1).png",
                "Super Mario Bros. III (USA).png",
                "Super Mario Bros. 3 (USA).png"
            )
        )

        assertEquals(
            "Pokemon - HeartGold Version (USA).png",
            TitleNormalizer.bestMatchFromIndex("Pokémon HeartGold Version", index = index)?.fileName
        )
        assertEquals(
            "Okami (USA).png",
            TitleNormalizer.bestMatchFromIndex("Ōkami", index = index)?.fileName
        )
        assertEquals(
            "Legend of Zelda, The - Link's Awakening (USA).png",
            TitleNormalizer.bestMatchFromIndex("The Legend of Zelda - Link's Awakening", index = index)?.fileName
        )
        assertEquals(
            "Final Fantasy VII (USA) (Disc 1).png",
            TitleNormalizer.bestMatchFromIndex("Final Fantasy 7", index = index)?.fileName
        )
        assertEquals(
            "Super Mario Bros. 3 (USA).png",
            TitleNormalizer.bestMatchFromIndex("Super Mario Bros 3", index = index)?.fileName
        )
    }

    @Test
    fun titleNormalizer_preservesMidTitleDotsAndPreventsSequelMismatch() {
        assertEquals("new super mario bros", TitleNormalizer.normalizeForMatch("New Super Mario Bros."))
        assertEquals("dr mario", TitleNormalizer.normalizeForMatch("Dr. Mario.nes"))
        assertEquals("celeste", TitleNormalizer.normalizeForMatch("celeste.p8.png"))

        val index = TitleNormalizer.buildArtIndex(listOf("Super Mario Bros. 3 (USA).png"))
        assertNull(TitleNormalizer.bestMatchFromIndex("Super Mario Bros 2", index = index))
    }

    @Test
    fun titleNormalizer_ranksRetailUsaAboveDemoKioskAndEurope() {
        val index = TitleNormalizer.buildArtIndex(
            listOf(
                "New Super Mario Bros. (Europe) (En,Fr,De,Es,It).png",
                "New Super Mario Bros. (USA) (Demo) (Kiosk).png",
                "New Super Mario Bros. (USA, Australia).png"
            )
        )
        val matched = TitleNormalizer.bestMatchFromIndex("New Super Mario Bros.", index = index)
        assertEquals("New Super Mario Bros. (USA, Australia).png", matched?.fileName)
    }

    @Test
    fun titleNormalizer_encodesUrlSegmentsAndUnescapesHtmlEntities() {
        assertEquals(
            "New%20Super%20Mario%20Bros.%20%28USA%2C%20Australia%29.png",
            TitleNormalizer.encodeUrlPathSegment("New Super Mario Bros. (USA, Australia).png")
        )
        assertEquals(
            "Mega%20Man%20%2B%20Bass.png",
            TitleNormalizer.encodeUrlPathSegment("Mega Man + Bass.png")
        )
        assertEquals(
            "Tom & Jerry's \"Trap\" <1> & 2",
            TitleNormalizer.htmlUnescape("Tom &amp; Jerry&#39;s &quot;Trap&quot; &lt;1&gt; &amp; 2")
        )
    }

    // ── KoreWorkspaceManager Helper Tests ───────────────────────────────────

    @Test
    fun magicByteDetector_acceptsValidImagesAndRejectsHtmlOrText() {
        assertEquals("png", KoreWorkspaceManager.detectImageExtensionFromMagicBytes(validPngBytes))
        assertEquals("jpg", KoreWorkspaceManager.detectImageExtensionFromMagicBytes(validJpegBytes))
        assertEquals("webp", KoreWorkspaceManager.detectImageExtensionFromMagicBytes(validWebpBytes))
        assertEquals("gif", KoreWorkspaceManager.detectImageExtensionFromMagicBytes(validGifBytes))
        assertNull(KoreWorkspaceManager.detectImageExtensionFromMagicBytes("<html>404 Not Found</html>".toByteArray()))
        assertNull(KoreWorkspaceManager.detectImageExtensionFromMagicBytes("3 in 1 Supergun (Asia).png".toByteArray()))
    }

    @Test
    fun symlinkResolver_resolvesRelativePathsAndBlocksTraversal() {
        val current = "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Nintendo_DS/HEAD/Named_Boxarts/Alias.png"
        assertEquals(
            "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Nintendo_DS/HEAD/Named_Boxarts/Target%20Game%20%28USA%29.png",
            KoreWorkspaceManager.resolveGitHubRawSymlinkTarget(current, "Target Game (USA).png".toByteArray())
        )
        assertEquals(
            "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Nintendo_DS/HEAD/Named_Titles/Other.png",
            KoreWorkspaceManager.resolveGitHubRawSymlinkTarget(current, "../Named_Titles/Other.png".toByteArray())
        )
        assertNull(
            KoreWorkspaceManager.resolveGitHubRawSymlinkTarget(current, "../../../../etc/passwd.png".toByteArray())
        )
        assertNull(
            KoreWorkspaceManager.resolveGitHubRawSymlinkTarget(
                "https://example.com/Alias.png",
                "Target.png".toByteArray()
            )
        )
        assertNull(
            KoreWorkspaceManager.resolveGitHubRawSymlinkTarget(current, "<html>oops.png</html>".toByteArray())
        )
    }

    // ── LibretroScraper Integration Tests (Mocked HTTP) ─────────────────────

    @Test
    fun scraper_usesGitHubTreeAndRawDownloadWhenThumbnailsHostReturns404() = runBlocking {
        val mediaRoot = tempFolder.newFolder("media")
        val game = sampleGame(
            id = "nds_1",
            consoleSlug = "nds",
            title = "New Super Mario Bros.",
            fileName = "New Super Mario Bros. (USA).nds"
        )
        val daoState = FakeDaoState(games = mutableMapOf(game.id to game))
        val client = buildClient { req ->
            val url = req.url.toString()
            when {
                url.contains("thumbnails.libretro.com") -> errorResponse(req, 404, "Not Found")
                url.contains("/git/trees/HEAD?recursive=1") -> okResponse(
                    req,
                    """
                    {
                      "truncated": false,
                      "tree": [
                        {"path": "Named_Boxarts/New Super Mario Bros. (USA) (Demo) (Kiosk).png", "mode": "100644", "type": "blob", "sha": "a1"},
                        {"path": "Named_Boxarts/New Super Mario Bros. (USA, Australia).png", "mode": "100644", "type": "blob", "sha": "a2"},
                        {"path": "Named_Titles/New Super Mario Bros. (USA, Australia).png", "mode": "100644", "type": "blob", "sha": "a3"}
                      ]
                    }
                    """.trimIndent().toByteArray(),
                    "application/json"
                )
                url.contains("raw.githubusercontent.com") && url.contains("USA%2C%20Australia") ->
                    okResponse(req, validPngBytes, "image/png")
                else -> errorResponse(req, 404)
            }
        }

        val scraper = LibretroScraper(createFakeDao(daoState), httpClient = client)
        val hit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath)

        assertTrue(hit)
        val expectedCover = File(mediaRoot, "nds/covers/New Super Mario Bros. (USA).png")
        val expectedTitle = File(mediaRoot, "nds/titlescreens/New Super Mario Bros. (USA).png")
        assertTrue(expectedCover.exists())
        assertTrue(expectedTitle.exists())
        assertTrue(expectedCover.readBytes().contentEquals(validPngBytes))
        assertEquals(expectedCover.absolutePath, daoState.games[game.id]?.boxartUrl)
    }

    @Test
    fun scraper_followsGitRawSymlinkAndSavesActualPngBytes() = runBlocking {
        val mediaRoot = tempFolder.newFolder("media_sym")
        val game = sampleGame(
            id = "nes_1",
            consoleSlug = "nes",
            title = "Supergun 3 in 1",
            fileName = "3 in 1 Supergun.nes"
        )
        val daoState = FakeDaoState(games = mutableMapOf(game.id to game))
        val client = buildClient { req ->
            val url = req.url.toString()
            when {
                url.contains("/git/trees/HEAD?recursive=1") -> okResponse(
                    req,
                    """
                    {
                      "truncated": false,
                      "tree": [
                        {"path": "Named_Boxarts/3 in 1 Supergun (Asia) (En) (Unl).png", "mode": "120000", "type": "blob", "sha": "s1"}
                      ]
                    }
                    """.trimIndent().toByteArray(),
                    "application/json"
                )
                url.endsWith("Named_Boxarts/3%20in%201%20Supergun%20%28Asia%29%20%28En%29%20%28Unl%29.png") ->
                    okResponse(req, "3 in 1 Supergun (Asia) (Unl).png\n".toByteArray(), "text/plain")
                url.endsWith("Named_Boxarts/3%20in%201%20Supergun%20%28Asia%29%20%28Unl%29.png") ->
                    okResponse(req, validPngBytes, "image/png")
                else -> errorResponse(req, 404)
            }
        }

        val scraper = LibretroScraper(createFakeDao(daoState), httpClient = client)
        val hit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath)

        assertTrue(hit)
        val saved = File(mediaRoot, "nes/covers/3 in 1 Supergun.png")
        assertTrue(saved.exists())
        assertTrue(saved.readBytes().contentEquals(validPngBytes))
    }

    @Test
    fun scraper_doesNotCacheEmptyIndexOnFailureAndSucceedsOnRetry() = runBlocking {
        val mediaRoot = tempFolder.newFolder("media_retry")
        val game = sampleGame(
            id = "gba_1",
            consoleSlug = "gba",
            title = "Golden Sun",
            fileName = "Golden Sun.gba"
        )
        val daoState = FakeDaoState(games = mutableMapOf(game.id to game))
        val shouldSucceed = AtomicBoolean(false)
        val apiCalls = AtomicInteger(0)

        val client = buildClient { req ->
            val url = req.url.toString()
            when {
                url.contains("/git/trees/HEAD?recursive=1") -> {
                    apiCalls.incrementAndGet()
                    if (!shouldSucceed.get()) {
                        errorResponse(req, 503, "Service Unavailable")
                    } else {
                        okResponse(
                            req,
                            """
                            {
                              "truncated": false,
                              "tree": [
                                {"path": "Named_Boxarts/Golden Sun (USA).png", "mode": "100644", "type": "blob", "sha": "g1"}
                              ]
                            }
                            """.trimIndent().toByteArray(),
                            "application/json"
                        )
                    }
                }
                url.contains("raw.githubusercontent.com") && shouldSucceed.get() && url.contains("Golden%20Sun%20%28USA%29.png") ->
                    okResponse(req, validPngBytes, "image/png")
                else -> errorResponse(req, 404)
            }
        }

        val scraper = LibretroScraper(createFakeDao(daoState), httpClient = client)

        val firstHit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath)
        assertFalse(firstHit)
        assertNotNull(scraper.progress.value.lastError)

        shouldSucceed.set(true)
        val secondHit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath)
        assertTrue(secondHit)
        assertTrue(apiCalls.get() >= 2)
        assertTrue(File(mediaRoot, "gba/covers/Golden Sun.png").exists())
    }

    @Test
    fun scraper_fallsBackToHtmlIndexWithAmpUnescapingWhenGitHubApiRateLimited() = runBlocking {
        val mediaRoot = tempFolder.newFolder("media_html")
        val game = sampleGame(
            id = "snes_1",
            consoleSlug = "snes",
            title = "Tom & Jerry",
            fileName = "Tom & Jerry.sfc"
        )
        val daoState = FakeDaoState(games = mutableMapOf(game.id to game))
        val client = buildClient { req ->
            val url = req.url.toString()
            when {
                url.contains("api.github.com") -> errorResponse(req, 403, "rate limit exceeded")
                url.startsWith("https://thumbnails.libretro.com/") && url.endsWith("/Named_Boxarts/") ->
                    okResponse(
                        req,
                        """<html><body><a href="Tom%20&amp;%20Jerry%20(USA).png">Tom &amp; Jerry (USA).png</a></body></html>""".toByteArray(),
                        "text/html"
                    )
                url.contains("raw.githubusercontent.com") && url.contains("Tom%20%26%20Jerry%20%28USA%29.png") ->
                    okResponse(req, validPngBytes, "image/png")
                else -> errorResponse(req, 404)
            }
        }

        val scraper = LibretroScraper(createFakeDao(daoState), httpClient = client)
        val hit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath)

        assertTrue(hit)
        assertTrue(File(mediaRoot, "snes/covers/Tom & Jerry.png").exists())
    }

    @Test
    fun scraper_fetchesSwitchJpegByTitleIdFromFilename() = runBlocking {
        val mediaRoot = tempFolder.newFolder("media_switch")
        val game = sampleGame(
            id = "switch_1",
            consoleSlug = "switch",
            title = "Breath of the Wild",
            fileName = "Breath of the Wild [01007EF00011E000].nsp"
        )
        val daoState = FakeDaoState(games = mutableMapOf(game.id to game))
        val client = buildClient { req ->
            if (req.url.toString() == "https://tinfoil.media/ti/01007EF00011E000/512/512") {
                okResponse(req, validJpegBytes, "image/jpeg")
            } else {
                errorResponse(req, 404)
            }
        }

        val scraper = LibretroScraper(createFakeDao(daoState), httpClient = client)
        val hit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath)

        assertTrue(hit)
        val saved = File(mediaRoot, "switch/covers/Breath of the Wild [01007EF00011E000].jpg")
        assertTrue(saved.exists())
        assertTrue(saved.readBytes().contentEquals(validJpegBytes))
    }

    @Test
    fun scraper_usesLocalPico8CartridgePngWithoutNetworkCalls() = runBlocking {
        val mediaRoot = tempFolder.newFolder("media_pico")
        val cartFile = tempFolder.newFile("celeste.p8.png").apply { writeBytes(validPngBytes) }
        val game = sampleGame(
            id = "pico_1",
            consoleSlug = "pico8",
            title = "Celeste",
            fileName = "celeste.p8.png",
            filePath = cartFile.absolutePath
        )
        val daoState = FakeDaoState(games = mutableMapOf(game.id to game))
        val networkCalls = AtomicInteger(0)
        val client = buildClient { req ->
            networkCalls.incrementAndGet()
            errorResponse(req, 500)
        }

        val scraper = LibretroScraper(createFakeDao(daoState), httpClient = client)
        val hit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath)

        assertTrue(hit)
        assertEquals(0, networkCalls.get())
        assertNotNull(daoState.games[game.id]?.boxartUrl)
        assertTrue(File(daoState.games[game.id]!!.boxartUrl!!).exists())
    }

    @Test
    fun scraper_failedRescrapePreservesExistingBoxartUrl() = runBlocking {
        val mediaRoot = tempFolder.newFolder("media_keep")
        val existingCover = "/existing/cover.png"
        val game = sampleGame(
            id = "nds_keep",
            consoleSlug = "nds",
            title = "Rare Homebrew",
            fileName = "Rare Homebrew.nds",
            boxartUrl = existingCover
        )
        val daoState = FakeDaoState(games = mutableMapOf(game.id to game))
        val client = buildClient { req -> errorResponse(req, 404) }

        val scraper = LibretroScraper(createFakeDao(daoState), httpClient = client)
        val hit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot.absolutePath, overwriteLocal = true)

        assertFalse(hit)
        assertEquals(existingCover, daoState.games[game.id]?.boxartUrl)
    }
}
