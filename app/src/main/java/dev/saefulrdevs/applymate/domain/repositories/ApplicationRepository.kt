package dev.saefulrdevs.applymate.domain.repositories

import dev.saefulrdevs.applymate.domain.entities.ApplyMateSnapshot

interface ApplicationRepository {
    fun load(): ApplyMateSnapshot?
    fun save(snapshot: ApplyMateSnapshot): Boolean
}
