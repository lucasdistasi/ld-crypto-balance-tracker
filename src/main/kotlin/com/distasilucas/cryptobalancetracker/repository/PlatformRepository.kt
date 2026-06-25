package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PlatformRepository : JpaRepository<PlatformEntity, UUID> {
    fun findByNameIgnoreCase(name: String): PlatformEntity?
}
