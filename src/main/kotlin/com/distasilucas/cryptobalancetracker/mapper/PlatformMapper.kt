package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest

fun PlatformRequest.toCommand() = PlatformCommand(
    name = requireNotNull(name),
    type = type,
)
