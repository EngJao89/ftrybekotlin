package br.com.ftrybe.data.model

import br.com.ftrybe.domain.model.UserProfile

data class UserProfileDto(
    val name: String,
    val email: String,
    val bio: String,
)

fun UserProfileDto.toDomain(): UserProfile = UserProfile(name = name, email = email, bio = bio)
