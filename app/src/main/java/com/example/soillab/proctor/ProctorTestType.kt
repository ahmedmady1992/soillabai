package com.example.soillab.proctor

import com.example.soillab.R // Need to import R for string resource
import kotlinx.serialization.Serializable

@Serializable
enum class ProctorTestType(val displayNameResId: Int) {
    STANDARD(R.string.proctor_standard),
    MODIFIED(R.string.proctor_modified)
}
