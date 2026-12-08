package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AccountRole(val label: String) {
    OWNER("Owner"),
    STAFF("Staff"),
    CUSTOMER("Customer");

    companion object {
        fun fromRaw(raw: String?): AccountRole =
            entries.firstOrNull { it.name == raw } ?: OWNER
    }
}

enum class EarningsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class EventShift(val label: String) {
    DAY("Day Shift"),
    NIGHT("Night Shift"),
    FULL_DAY("Full Day");

    companion object {
        fun fromRaw(raw: String?): EventShift =
            entries.firstOrNull { it.name == raw } ?: DAY
    }
}

enum class EventSourceType(val label: String) {
    OWNER_DIRECT("Direct Booking"),
    STAFF_LOGGED("Staff Shift Log"),
    SHOP_ORDER("Shop Order"),
    CUSTOMER_REQUEST("Customer Booking");

    companion object {
        fun fromRaw(raw: String?): EventSourceType = when (raw) {
            "PARTNER_STUDIO" -> SHOP_ORDER
            else -> entries.firstOrNull { it.name == raw } ?: OWNER_DIRECT
        }
    }
}

enum class EventStatus(val label: String) {
    BOOKED("Booked"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): EventStatus =
            entries.firstOrNull { it.name == raw } ?: BOOKED
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class SaleCategory(val label: String) {
    EVENT_PAYMENT("Event Payment"),
    ALBUM_PRINT("Album & Prints"),
    CAMERA_RENTAL("Camera Rental"),
    DRONE_SHOOT("Drone Shoot"),
    EDITING_SERVICE("Editing Service"),
    PARTNER_PAYMENT("Shop Order Payment"),
    OTHER_SALE("Other Sale");

    companion object {
        fun fromRaw(raw: String?): SaleCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER_SALE
    }
}

enum class PartyType(val label: String) {
    CUSTOMER("Customer"),
    PARTNER_STUDIO("Other Shop"),
    STAFF("Staff"),
    WALK_IN("Walk-in");

    companion object {
        fun fromRaw(raw: String?): PartyType =
            entries.firstOrNull { it.name == raw } ?: WALK_IN
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    JAZZCASH("JazzCash"),
    EASYPAISA("EasyPaisa"),
    BANK_TRANSFER("Bank Transfer");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class EquipmentCategory(val label: String) {
    CAMERA("Camera"),
    LENS("Lens"),
    DRONE("Drone"),
    GIMBAL("Gimbal"),
    LIGHTING("Lighting"),
    AUDIO("Audio"),
    TRIPOD("Tripod"),
    ACCESSORY("Accessory");

    companion object {
        fun fromRaw(raw: String?): EquipmentCategory =
            entries.firstOrNull { it.name == raw } ?: CAMERA
    }
}

enum class EquipmentStatus(val label: String) {
    AVAILABLE("Available"),
    BOOKED("Booked"),
    IN_USE("In Use"),
    MAINTENANCE("Maintenance");

    companion object {
        fun fromRaw(raw: String?): EquipmentStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class EquipmentCondition(val label: String) {
    EXCELLENT("Excellent"),
    GOOD("Good"),
    FAIR("Fair"),
    NEEDS_REPAIR("Needs Repair");

    companion object {
        fun fromRaw(raw: String?): EquipmentCondition =
            entries.firstOrNull { it.name == raw } ?: GOOD
    }
}

enum class SalaryStatus(val label: String) {
    PENDING("Pending"),
    PARTIAL("Partial"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String?): SalaryStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class EquipmentBookingStatus(val label: String) {
    REQUESTED("Requested"),
    CONFIRMED("Confirmed"),
    RETURNED("Returned"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): EquipmentBookingStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeStudioId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioInvite(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val studioName: String = "",
    val email: String = "",
    val accountType: String = "STAFF",
    val linkedRecordId: String = "",
    val displayName: String = "",
    val claimedUid: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "Aman Studio",
    val city: String = "Jhang",
    val phone: String = "0308-6300266",
    val services: String = "PHOTO | VIDEO | DRONE | EDITING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val specialty: String = "Photographer",
    val baseSalaryPkr: Long = 0L,
    val commissionPerEventPkr: Long = 0L,
    val status: String = "ACTIVE",
    val linkedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PartnerStudio(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val studioName: String = "",
    val contactName: String = "",
    val phone: String = "",
    val email: String = "",
    val city: String = "Jhang",
    val status: String = "ACTIVE",
    val linkedUid: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerAccount(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val linkedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioEvent(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val title: String = "",
    val eventType: String = "WEDDING",
    val eventDate: String = "",
    val eventShift: String = "DAY",
    val eventTime: String = "",
    val venue: String = "",
    val servicesSummary: String = "",
    val sourceType: String = "OWNER_DIRECT",
    val clientName: String = "",
    val clientPhone: String = "",
    val customerId: String = "",
    val customerUid: String = "",
    val customerEmail: String = "",
    val partnerId: String = "",
    val partnerName: String = "",
    val partnerUid: String = "",
    val partnerEmail: String = "",
    val assignedStaffId: String = "",
    val assignedStaffName: String = "",
    val assignedStaffUid: String = "",
    val assignedStaffEmail: String = "",
    val totalAmountPkr: Long = 0L,
    val advancePaidPkr: Long = 0L,
    val remainingBalancePkr: Long = 0L,
    val eventStatus: String = "BOOKED",
    val paymentStatus: String = "UNPAID",
    val notes: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SaleTransaction(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val title: String = "",
    val category: String = "EVENT_PAYMENT",
    val amountPkr: Long = 0L,
    val saleDate: String = "",
    val partyType: String = "CUSTOMER",
    val partyId: String = "",
    val partyName: String = "",
    val partyUid: String = "",
    val partyEmail: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val staffUid: String = "",
    val staffEmail: String = "",
    val eventId: String = "",
    val paymentMethod: String = "CASH",
    val notes: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SalaryRecord(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val staffUid: String = "",
    val staffEmail: String = "",
    val monthKey: String = "",
    val baseSalaryPkr: Long = 0L,
    val commissionPkr: Long = 0L,
    val bonusPkr: Long = 0L,
    val advanceDeductedPkr: Long = 0L,
    val netPayablePkr: Long = 0L,
    val paidAmountPkr: Long = 0L,
    val status: String = "PENDING",
    val paidDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EquipmentItem(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val name: String = "",
    val category: String = "CAMERA",
    val brandModel: String = "",
    val serialNumber: String = "",
    val dailyRentalPkr: Long = 0L,
    val status: String = "AVAILABLE",
    val condition: String = "EXCELLENT",
    val assignedToName: String = "",
    val assignedToId: String = "",
    val viewerUids: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EquipmentBooking(
    @DocumentId val id: String = "",
    val studioId: String = "",
    val equipmentId: String = "",
    val equipmentName: String = "",
    val equipmentCategory: String = "CAMERA",
    val bookerType: String = "PARTNER_STUDIO",
    val bookerId: String = "",
    val bookerName: String = "",
    val bookerUid: String = "",
    val bookerEmail: String = "",
    val bookingDate: String = "",
    val returnDate: String = "",
    val rentalFeePkr: Long = 0L,
    val advancePaidPkr: Long = 0L,
    val remainingPkr: Long = 0L,
    val status: String = "REQUESTED",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class StudioSessionContext(
    val currentUid: String,
    val userEmail: String,
    val displayName: String,
    val studioId: String,
    val studioName: String,
    val activeRole: AccountRole,
    val availableInvites: List<StudioInvite>,
    val linkedRecordId: String = ""
)

data class EarningsSummary(
    val dailyTotal: Long = 0L,
    val weeklyTotal: Long = 0L,
    val monthlyTotal: Long = 0L,
    val yearlyTotal: Long = 0L,
    val pendingEventBalance: Long = 0L,
    val partnerReceivableBalance: Long = 0L,
    val monthlyBreakdown: List<Pair<String, Long>> = emptyList()
)

fun serverTimestamps(): Map<String, Any> = mapOf(
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
)
