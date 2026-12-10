package com.greencare.data.repository

import com.greencare.data.model.BotanicalSpecies
import com.greencare.data.model.IdentificationCandidate
import com.greencare.data.model.IdentificationResult
import com.greencare.data.model.SpeciesSearchResult
import com.greencare.data.remote.ApiKeyProvider
import com.greencare.data.remote.api.INaturalistApiService
import com.greencare.data.remote.api.PerenualApiService
import com.greencare.data.remote.api.PlantNetApiService
import com.greencare.data.remote.catalog.LocalBotanicalCatalog
import com.greencare.data.remote.catalog.LocalPlantIdentifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import kotlin.math.roundToInt

/**
 * Référentiel dédié aux fiches botaniques et à l'identification des espèces.
 */
class BotanicalRepository(
    private val iNaturalistApi: INaturalistApiService,
    private val perenualApi: PerenualApiService,
    private val plantNetApi: PlantNetApiService,
    private val apiConfigManager: ApiKeyProvider
) {

    suspend fun searchSpecies(query: String, category: String = "Toutes"): SpeciesSearchResult =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            val localMatches = LocalBotanicalCatalog.searchLocal(trimmed, category)
            if (trimmed.isBlank()) {
                return@withContext SpeciesSearchResult(
                    items = localMatches,
                    dataSource = "Encyclopédie botanique",
                    apiNote = null
                )
            }

            val perenualKey = apiConfigManager.getPerenualApiKey()
            if (perenualKey.isNotBlank()) {
                try {
                    val response = perenualApi.searchSpecies(apiKey = perenualKey, query = trimmed)
                    val remoteList = response.data.orEmpty().map { dto ->
                        val sci = dto.scientificName?.firstOrNull().orEmpty().ifBlank { dto.commonName ?: "Espèce botanique" }
                        val common = dto.commonName?.replaceFirstChar { it.uppercase() } ?: sci
                        val enrichment = LocalBotanicalCatalog.findBestMatchByName(sci)
                            ?: LocalBotanicalCatalog.findBestMatchByName(common)
                        val wateringLabel = mapPerenualWatering(dto.watering)
                        val sunlightLabel = dto.sunlight?.joinToString(", ")?.takeIf { it.isNotBlank() }
                            ?: enrichment?.lightNeed ?: "Lumière indirecte"

                        BotanicalSpecies(
                            id = "perenual-${dto.id}",
                            commonName = enrichment?.commonName ?: common,
                            scientificName = sci,
                            family = enrichment?.family ?: "Base botanique",
                            category = enrichment?.category ?: "Botanique",
                            description = enrichment?.description
                                ?: "Espèce botanique ($sci). Cycle : ${dto.cycle ?: "non précisé"}.",
                            characteristics = listOfNotNull(
                                dto.cycle?.let { "Cycle : $it" },
                                dto.watering?.let { "Arrosage : $it" },
                                enrichment?.characteristics?.firstOrNull()
                            ).ifEmpty { listOf("Fiche botanique détaillée") },
                            lightNeed = sunlightLabel,
                            waterNeed = wateringLabel,
                            wateringFrequencyDays = enrichment?.wateringFrequencyDays ?: estimateWateringDays(dto.watering),
                            temperatureRange = enrichment?.temperatureRange ?: "16 °C – 26 °C",
                            humidityLevel = enrichment?.humidityLevel ?: "Modérée",
                            soilType = enrichment?.soilType ?: "Terreau drainant adapté",
                            maintenanceGuide = enrichment?.maintenanceGuide
                                ?: "Respectez l'exposition ($sunlightLabel) et adaptez l'arrosage ($wateringLabel).",
                            toxicityInfo = enrichment?.toxicityInfo ?: "Vérifier selon l'espèce exacte.",
                            imageUrl = dto.defaultImage?.mediumUrl ?: dto.defaultImage?.thumbnail,
                            sourceLabel = "Base botanique en ligne"
                        )
                    }

                    val merged = (remoteList + localMatches).distinctBy { it.scientificName.lowercase() }
                    return@withContext SpeciesSearchResult(
                        items = merged,
                        dataSource = "Base botanique en ligne",
                        apiNote = null
                    )
                } catch (_: Exception) {
                    // Continuer automatiquement vers iNaturalist sans clé
                }
            }

            return@withContext try {
                val response = iNaturalistApi.searchPlants(query = trimmed)
                val remoteList = response.results.orEmpty()
                    .filter { !it.name.isNullOrBlank() }
                    .map { taxon ->
                        val sci = taxon.name!!.trim()
                        val common = taxon.preferredCommonName?.trim()
                            ?.takeIf { it.isNotBlank() }
                            ?.replaceFirstChar { it.uppercase() }
                            ?: sci
                        val enrichment = LocalBotanicalCatalog.findBestMatchByName(sci)
                            ?: LocalBotanicalCatalog.findBestMatchByName(common)
                        val cleanSummary = taxon.wikipediaSummary
                            ?.replace(Regex("<[^>]*>"), "")
                            ?.trim()
                            ?.takeIf { it.isNotBlank() }

                        BotanicalSpecies(
                            id = "inat-${taxon.id}",
                            commonName = enrichment?.commonName ?: common,
                            scientificName = sci,
                            family = enrichment?.family ?: "Plante répertoriée",
                            category = enrichment?.category ?: "Botanique",
                            description = enrichment?.description
                                ?: cleanSummary
                                ?: "$common ($sci) est une espèce végétale référencée dans l'atlas botanique mondial.",
                            characteristics = enrichment?.characteristics
                                ?: listOf("Nom scientifique : $sci", "Espèce identifiée en ligne"),
                            lightNeed = enrichment?.lightNeed ?: "Lumière indirecte à ensoleillée selon climat",
                            waterNeed = enrichment?.waterNeed ?: "Arrosage modéré, sol drainant",
                            wateringFrequencyDays = enrichment?.wateringFrequencyDays ?: 7,
                            temperatureRange = enrichment?.temperatureRange ?: "15 °C – 26 °C",
                            humidityLevel = enrichment?.humidityLevel ?: "Modérée",
                            soilType = enrichment?.soilType ?: "Terreau horticole bien drainé",
                            maintenanceGuide = enrichment?.maintenanceGuide
                                ?: "Installez la plante à une exposition lumineuse adaptée et surveillez l'humidité du substrat entre deux arrosages.",
                            toxicityInfo = enrichment?.toxicityInfo ?: "Vérifier avant ingestion.",
                            imageUrl = taxon.defaultPhoto?.mediumUrl ?: taxon.defaultPhoto?.squareUrl ?: enrichment?.imageUrl,
                            sourceLabel = "Base botanique en ligne"
                        )
                    }

                val merged = (remoteList + localMatches).distinctBy { it.scientificName.lowercase() }
                SpeciesSearchResult(
                    items = merged,
                    dataSource = "Base botanique en ligne",
                    apiNote = null
                )
            } catch (_: Exception) {
                SpeciesSearchResult(
                    items = localMatches,
                    dataSource = "Encyclopédie hors-ligne",
                    apiNote = null
                )
            }
        }

    suspend fun enrichSpeciesDetails(species: BotanicalSpecies): BotanicalSpecies =
        withContext(Dispatchers.IO) {
            if (!species.id.startsWith("perenual-")) return@withContext species
            val numericId = species.id.removePrefix("perenual-").toIntOrNull() ?: return@withContext species
            val key = apiConfigManager.getPerenualApiKey()
            if (key.isBlank()) return@withContext species

            return@withContext try {
                val detail = perenualApi.getSpeciesDetails(speciesId = numericId, apiKey = key)
                val toxicity = when {
                    detail.poisonousToPets == 1 || detail.poisonousToHumans == 1 ->
                        "Attention : potentiellement toxique (humains/animaux)."
                    detail.poisonousToPets == 0 && detail.poisonousToHumans == 0 ->
                        "Non toxique signalée."
                    else -> species.toxicityInfo
                }
                species.copy(
                    family = detail.family?.takeIf { it.isNotBlank() } ?: species.family,
                    description = detail.description?.takeIf { it.isNotBlank() } ?: species.description,
                    lightNeed = detail.sunlight?.joinToString(", ")?.takeIf { it.isNotBlank() } ?: species.lightNeed,
                    waterNeed = mapPerenualWatering(detail.watering),
                    toxicityInfo = toxicity,
                    characteristics = listOfNotNull(
                        detail.type?.let { "Type : $it" },
                        detail.cycle?.let { "Cycle : $it" },
                        detail.careLevel?.let { "Niveau d'entretien : $it" },
                        if (detail.indoor == true) "Adaptée à l'intérieur" else null
                    ).ifEmpty { species.characteristics },
                    imageUrl = detail.defaultImage?.originalUrl ?: detail.defaultImage?.mediumUrl ?: species.imageUrl
                )
            } catch (_: Exception) {
                species
            }
        }

    suspend fun identifyPlantFromPhoto(photoFile: File, organ: String): IdentificationResult =
        withContext(Dispatchers.IO) {
            val plantNetKey = apiConfigManager.getPlantNetApiKey()
            if (plantNetKey.isNotBlank() && photoFile.exists()) {
                try {
                    val reqFile = photoFile.asRequestBody("image/*".toMediaType())
                    val imagePart = MultipartBody.Part.createFormData("images", photoFile.name, reqFile)
                    val organApiCode = mapOrganToApiCode(organ)
                    val organBody = organApiCode.toRequestBody("text/plain".toMediaType())

                    val response = plantNetApi.identifyPlant(
                        apiKey = plantNetKey,
                        lang = "fr",
                        image = imagePart,
                        organs = organBody
                    )

                    val candidates = response.results.orEmpty().take(5).map { res ->
                        val sciName = res.species?.scientificNameWithoutAuthor
                            ?: res.species?.scientificName
                            ?: "Espèce non nommée"
                        val common = res.species?.commonNames?.firstOrNull() ?: sciName
                        val family = res.species?.family?.scientificNameWithoutAuthor ?: "Famille botanique"
                        val catalogMatch = LocalBotanicalCatalog.findBestMatchByName(sciName)
                            ?: LocalBotanicalCatalog.findBestMatchByName(common)
                            ?: BotanicalSpecies(
                                id = "identified-${sciName.lowercase().replace(' ', '-')}",
                                commonName = common,
                                scientificName = sciName,
                                family = family,
                                category = "Plante identifiée",
                                description = "Espèce identifiée ($sciName, famille $family).",
                                characteristics = listOf("Organe analysé : $organ", "Indice de confiance : ${(res.score * 100).roundToInt()} %"),
                                lightNeed = "Lumière indirecte adaptée",
                                waterNeed = "Arrosage modéré après contrôle du substrat",
                                wateringFrequencyDays = 7,
                                temperatureRange = "15 °C – 26 °C",
                                humidityLevel = "Modérée",
                                soilType = "Terreau horticole drainant",
                                maintenanceGuide = "Adaptez l'exposition progressive et surveillez l'humidité du substrat durant la première semaine.",
                                toxicityInfo = "Consulter une fiche toxicologique avant ingestion.",
                                sourceLabel = "Reconnaissance botanique en ligne"
                            )
                        IdentificationCandidate(
                            commonName = common,
                            scientificName = sciName,
                            family = family,
                            scorePercent = (res.score * 100.0).roundToInt().coerceIn(1, 99),
                            matchedOrgan = organ,
                            speciesProfile = catalogMatch
                        )
                    }

                    if (candidates.isNotEmpty()) {
                        return@withContext IdentificationResult(
                            photoPath = photoFile.absolutePath,
                            organ = organ,
                            candidates = candidates,
                            dataSource = "Reconnaissance botanique en ligne",
                            diagnosticNote = null
                        )
                    }
                } catch (_: Exception) {
                    val localCandidates = LocalPlantIdentifier.identify(photoFile, organ)
                    return@withContext IdentificationResult(
                        photoPath = photoFile.absolutePath,
                        organ = organ,
                        candidates = localCandidates,
                        dataSource = "Analyse botanique intégrée",
                        diagnosticNote = null
                    )
                }
            }

            val localCandidates = LocalPlantIdentifier.identify(photoFile, organ)
            IdentificationResult(
                photoPath = photoFile.absolutePath,
                organ = organ,
                candidates = localCandidates,
                dataSource = "Analyse botanique intégrée",
                diagnosticNote = null
            )
        }

    private fun mapOrganToApiCode(frenchOrgan: String): String = when (frenchOrgan) {
        "Feuille" -> "leaf"
        "Fleur" -> "flower"
        "Fruit" -> "fruit"
        else -> "auto"
    }

    private fun mapPerenualWatering(raw: String?): String = when (raw?.lowercase()) {
        "frequent" -> "Arrosage fréquent (sol gardé frais)"
        "average" -> "Arrosage modéré (laisser sécher en surface)"
        "minimum" -> "Arrosage faible (espacé, supporte le sec)"
        "none" -> "Quasi nul (plante très xérophile)"
        else -> "Arrosage modéré"
    }

    private fun estimateWateringDays(raw: String?): Int = when (raw?.lowercase()) {
        "frequent" -> 3
        "average" -> 7
        "minimum" -> 14
        else -> 7
    }
}
