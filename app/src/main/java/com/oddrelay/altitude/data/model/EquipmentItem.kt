package com.oddrelay.altitude.data.model

import androidx.annotation.DrawableRes

data class EquipmentItem(
    val id: String,
    val title: String,
    val requirementTitle: String,
    val unlockCondition: String,
    val description: String,
    @param:DrawableRes val iconResId: Int,
    val isUnlocked: Boolean,
    val progress: Float,
    val progressLabel: String,
    val unlockedDate: String? = null
)

