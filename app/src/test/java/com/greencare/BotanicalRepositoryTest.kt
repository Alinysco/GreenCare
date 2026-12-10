package com.greencare

import com.greencare.data.remote.ApiKeyProvider
import com.greencare.data.remote.NetworkClient
import com.greencare.data.repository.BotanicalRepository
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class BotanicalRepositoryTest {

    private lateinit var mockServer: MockWebServer

    @Before
    fun setUp() {
        mockServer = MockWebServer()
        mockServer.start()
    }

    @After
    fun tearDown() {
        mockServer.shutdown()
    }

    @Test
    fun searchSpeciesUsesINaturalistAutomaticallyWithoutApiKey() = runTest {
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "results": [
                        {
                          "id": 122521,
                          "name": "Monstera deliciosa",
                          "preferred_common_name": "Faux philodendron",
                          "wikipedia_summary": "<p>Plante tropicale grimpante.</p>",
                          "default_photo": {
                            "medium_url": "https://static.inaturalist.org/photos/10534833/medium.jpeg"
                          }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val repo = createRepo(perenual = "", plantNet = "")
        val result = repo.searchSpecies("Monstera")

        assertEquals("Base botanique en ligne", result.dataSource)
        assertTrue(result.items.any { it.scientificName.contains("Monstera deliciosa") })
        assertTrue(
            result.items.any {
                it.imageUrl == "https://static.inaturalist.org/photos/10534833/medium.jpeg"
            }
        )
    }

    @Test
    fun searchSpeciesUsesPerenualApiWhenKeyConfigured() = runTest {
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "data": [
                        {
                          "id": 42,
                          "common_name": "Swiss Cheese Plant",
                          "scientific_name": ["Monstera deliciosa"],
                          "cycle": "Perennial",
                          "watering": "Average",
                          "sunlight": ["part shade"]
                        }
                      ],
                      "total": 1
                    }
                    """.trimIndent()
                )
        )

        val repo = createRepo(perenual = "test-key", plantNet = "")
        val result = repo.searchSpecies("Monstera")

        assertEquals("Base botanique en ligne", result.dataSource)
        assertTrue(result.items.any { it.scientificName.contains("Monstera deliciosa") })
    }

    @Test
    fun searchSpeciesFallsBackToLocalCatalogWhenApisFail() = runTest {
        mockServer.enqueue(MockResponse().setResponseCode(429).setBody("Rate limit"))
        mockServer.enqueue(MockResponse().setResponseCode(500).setBody("Server error"))

        val repo = createRepo(perenual = "test-key", plantNet = "")
        val result = repo.searchSpecies("Lavande")

        assertEquals("Encyclopédie hors-ligne", result.dataSource)
        assertTrue(result.items.any { it.commonName.contains("Lavande", ignoreCase = true) })
    }

    @Test
    fun identifyPlantUsesPlantNetMultipartResponse() = runTest {
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "results": [
                        {
                          "score": 0.91,
                          "species": {
                            "scientificNameWithoutAuthor": "Lavandula angustifolia",
                            "commonNames": ["Lavande vraie"],
                            "family": { "scientificNameWithoutAuthor": "Lamiaceae" }
                          }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val tempImg = File.createTempFile("sample_plant", ".jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
            deleteOnExit()
        }

        val repo = createRepo(perenual = "", plantNet = "pn-key")
        val idResult = repo.identifyPlantFromPhoto(tempImg, "Fleur")

        assertEquals("Reconnaissance botanique en ligne", idResult.dataSource)
        assertEquals(1, idResult.candidates.size)
        assertEquals(91, idResult.candidates.first().scorePercent)
        assertEquals("Lavandula angustifolia", idResult.candidates.first().scientificName)
    }

    private fun createRepo(perenual: String, plantNet: String): BotanicalRepository {
        val baseUrl = mockServer.url("/").toString()
        val client = OkHttpClient.Builder().build()
        return BotanicalRepository(
            iNaturalistApi = NetworkClient.createINaturalistService(baseUrl, client),
            perenualApi = NetworkClient.createPerenualService(baseUrl, client),
            plantNetApi = NetworkClient.createPlantNetService(baseUrl, client),
            apiConfigManager = FakeKeyProvider(perenual = perenual, plantNet = plantNet)
        )
    }

    private class FakeKeyProvider(
        private val perenual: String,
        private val plantNet: String
    ) : ApiKeyProvider {
        override fun getPerenualApiKey(): String = perenual
        override fun getPlantNetApiKey(): String = plantNet
    }
}
