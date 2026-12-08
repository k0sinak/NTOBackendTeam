package ru.nto.team

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "pass_request")
class PassRequest(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    var host: Staff,

    @Column(name = "full_name", nullable = false)
    var fullName: String,

    @Column(name = "phone", nullable = false)
    var phone: String,

    @Column(name = "organization")
    var organization: String?,

    @Column(name = "purpose", nullable = false)
    var purpose: String,

    @Column(name = "valid_from", nullable = false)
    var validFrom: LocalDateTime,

    @Column(name = "valid_to", nullable = false)
    var validTo: LocalDateTime,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    var status: RequestStatus,

    @Column(name = "comment")
    var comment: String?,

    @Column(name = "created_at", nullable = false)
    var createdAt: LocalDateTime,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0
}