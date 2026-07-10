package com.distasilucas.cryptobalancetracker.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.*

@Entity
@Table(name = "platforms")
class PlatformEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(name = "name", nullable = false, unique = true, length = 64)
    var name: String
) {

    init {
        this.name = name.uppercase()
    }

    constructor(name: String) : this(null, name) {
        require(name.isNotBlank()) { "name cannot be blank" }
    }

    override fun toString() = "PlatformEntity(id=$id, name='$name')"
}
