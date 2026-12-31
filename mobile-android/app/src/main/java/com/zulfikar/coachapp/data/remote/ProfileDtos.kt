package com.zulfikar.coachapp.data.remote

import com.google.gson.annotations.SerializedName

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String,
    @SerializedName("device_name") val deviceName: String = "android-app"
)

data class AthleteProfileDto(
    val sex: String? = null,
    @SerializedName("birth_date") val birthDate: String? = null,
    val age: Int? = null,
    @SerializedName("height_cm") val heightCm: Int? = null,
    @SerializedName("weight_kg") val weightKg: Double? = null,
    @SerializedName("max_hr") val maxHr: Int? = null,
    @SerializedName("resting_hr_baseline") val restingHrBaseline: Int? = null,
    @SerializedName("z2_hr_max") val z2HrMax: Int? = null,
    @SerializedName("weekly_days_available") val weeklyDaysAvailable: Int = 5,
    @SerializedName("experience_level") val experienceLevel: String = "intermediate",
    @SerializedName("injury_history") val injuryHistory: String? = null,
    @SerializedName("dietary_prefs") val dietaryPrefs: String? = null,
    @SerializedName("equipment_access") val equipmentAccess: String? = null,
    @SerializedName("coach_notes") val coachNotes: String? = null,
    @SerializedName("bmr_kcal") val bmrKcal: Int? = null,
    @SerializedName("protein_min_g") val proteinMinG: Int? = null,
    @SerializedName("protein_max_g") val proteinMaxG: Int? = null,
    @SerializedName("is_complete") val isComplete: Boolean = false
)

data class AthleteProfileUpdateRequest(
    val name: String? = null,
    val sex: String? = null,
    @SerializedName("birth_date") val birthDate: String? = null,
    @SerializedName("height_cm") val heightCm: Int? = null,
    @SerializedName("weight_kg") val weightKg: Double? = null,
    @SerializedName("max_hr") val maxHr: Int? = null,
    @SerializedName("resting_hr_baseline") val restingHrBaseline: Int? = null,
    @SerializedName("z2_hr_max") val z2HrMax: Int? = null,
    @SerializedName("weekly_days_available") val weeklyDaysAvailable: Int? = null,
    @SerializedName("experience_level") val experienceLevel: String? = null,
    @SerializedName("injury_history") val injuryHistory: String? = null,
    @SerializedName("dietary_prefs") val dietaryPrefs: String? = null,
    @SerializedName("equipment_access") val equipmentAccess: String? = null,
    @SerializedName("coach_notes") val coachNotes: String? = null
)

data class AthleteProfileResponse(
    val message: String? = null,
    val profile: AthleteProfileDto
)
