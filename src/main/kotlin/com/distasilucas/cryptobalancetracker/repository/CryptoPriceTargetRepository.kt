package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CryptoPriceTargetRepository : JpaRepository<CryptoPriceTargetEntity, UUID>
