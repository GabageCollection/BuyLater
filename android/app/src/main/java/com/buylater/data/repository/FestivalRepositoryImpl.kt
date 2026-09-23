package com.buylater.data.repository

import com.buylater.data.local.FestivalDateStore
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

    private fun ShoppingFestival.withCustomDate(): ShoppingFestival =
        festivalDateStore.getCustomDate(id)?.let { copy(date = it) } ?: this
}
