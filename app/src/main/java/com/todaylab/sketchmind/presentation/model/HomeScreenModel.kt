package com.todaylab.sketchmind.presentation.model

import com.todaylab.sketchmind.core.DataResource

/**
 * HomeViewModel state model
 */
data class HomeScreenModel(
    val weather: DataResource<WeatherModel> = DataResource.Companion.loading(),
    val birthDate: DataResource<BirthDateModel> = DataResource.Companion.loading()
)