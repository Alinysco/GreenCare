package com.greencare

import android.app.Application
import com.greencare.data.local.DemoDataSeeder
import com.greencare.data.local.room.GreenCareDatabase
import com.greencare.data.local.sqlite.LegacyObservationDbHelper
import com.greencare.data.remote.ApiConfigManager
import com.greencare.data.remote.NetworkClient
import com.greencare.data.repository.BotanicalRepository
import com.greencare.data.repository.PersonalPlantRepository
import com.greencare.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GreenCareApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var roomDatabase: GreenCareDatabase
        private set

    lateinit var legacyObservationDbHelper: LegacyObservationDbHelper
        private set

    lateinit var apiConfigManager: ApiConfigManager
        private set

    lateinit var personalRepository: PersonalPlantRepository
        private set

    lateinit var botanicalRepository: BotanicalRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)

        roomDatabase = GreenCareDatabase.getInstance(this)
        legacyObservationDbHelper = LegacyObservationDbHelper(this)
        apiConfigManager = ApiConfigManager(this)

        personalRepository = PersonalPlantRepository(
            plantDao = roomDatabase.plantDao(),
            careScheduleDao = roomDatabase.careScheduleDao(),
            observationDao = roomDatabase.observationDao(),
            plantProblemDao = roomDatabase.plantProblemDao(),
            legacyDbHelper = legacyObservationDbHelper
        )

        botanicalRepository = BotanicalRepository(
            iNaturalistApi = NetworkClient.createINaturalistService(),
            perenualApi = NetworkClient.createPerenualService(),
            plantNetApi = NetworkClient.createPlantNetService(),
            apiConfigManager = apiConfigManager
        )

        appScope.launch {
            DemoDataSeeder.seedIfEmpty(
                context = this@GreenCareApplication,
                roomDb = roomDatabase,
                legacyDbHelper = legacyObservationDbHelper
            )
            personalRepository.refreshLegacyObservations()
        }
    }
}
