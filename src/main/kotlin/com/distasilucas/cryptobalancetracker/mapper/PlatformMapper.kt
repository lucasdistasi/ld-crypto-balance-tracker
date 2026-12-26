package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.Platform
import com.distasilucas.cryptobalancetracker.model.PlatformManagement
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.model.response.PlatformResponse

fun PlatformRequest.toCommand() = PlatformCommand.create(
    name = name,
    type = type,
)

fun PlatformEntity.toModel() = Platform(
    id = requireNotNull(id) { "Persisted platform must have an ID" },
    name = name,
    type = PlatformType.valueOf(type),
)

fun PlatformManagement.toResponse() = PlatformResponse(
    id = platform.id,
    name = platform.name,
    type = platform.type.name,
    canEdit = canEdit,
    canDelete = canDelete,
)
