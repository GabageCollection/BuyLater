package com.buylater.data.repository

import com.buylater.data.local.FestivalDateStore
import com.buylater.domain.model.CustomFestivalEntry
import com.buylater.domain.model.ShoppingFestival
import com.buylater.domain.model.getUpcomingPresetFestivals
import com.buylater.domain.repository.FestivalRepository
import javax.inject.Inject
import javax.inject.Singleton

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class FestivalRepositoryImpl @Inject constructor(
    private val festivalDateStore: FestivalDateStore,
) : FestivalRepository {

    private val festivalsFlow = MutableStateFlow(loadPresetFestivals())

    override fun loadPresetFestivals(): List<ShoppingFestival> {
        val deletedIds = festivalDateStore.getDeletedPresetIds()
        val builtIn = getUpcomingPresetFestivals()
            .filter { it.id !in deletedIds }
            .map { it.withCustomDate() }
        val custom = festivalDateStore.getCustomFestivals().map { it.withCustomDate() }
        return builtIn + custom
    }

    override fun loadPresetFestivalsFlow(): Flow<List<ShoppingFestival>> = festivalsFlow.asStateFlow()

    override fun addCustomFestival(entry: CustomFestivalEntry) {
        festivalDateStore.addCustomFestival(entry)
        festivalsFlow.value = loadPresetFestivals()
    }

    override fun updateFestivalDate(festivalId: String, date: String) {
        if (festivalId.startsWith(CUSTOM_ID_PREFIX)) {
            festivalDateStore.updateCustomFestivalDate(festivalId, date)
        } else {
            festivalDateStore.setCustomDate(festivalId, date)
        }
        festivalsFlow.value = loadPresetFestivals()
    }

    override fun deleteFestival(festivalId: String) {
        if (festivalId.startsWith(CUSTOM_ID_PREFIX)) {
            festivalDateStore.removeCustomFestival(festivalId)
        } else {
            festivalDateStore.markPresetDeleted(festivalId)
        }
        festivalsFlow.value = loadPresetFestivals()
    }

    private fun ShoppingFestival.withCustomDate(): ShoppingFestival =
        festivalDateStore.getCustomDate(id)?.let { copy(date = it) } ?: this

    companion object {
        private const val CUSTOM_ID_PREFIX = "custom_"
    }
}
