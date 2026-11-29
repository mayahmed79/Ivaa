package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class UserRole { ADMIN, STAFF, CUSTOMER }
enum class ApprovalStatus { APPROVED, PENDING, REJECTED }

fun safeRole(raw: String?): UserRole =
    UserRole.entries.firstOrNull { it.name == raw } ?: UserRole.CUSTOMER

fun safeApproval(raw: String?): ApprovalStatus =
    ApprovalStatus.entries.firstOrNull { it.name == raw } ?: ApprovalStatus.PENDING

fun formatInr(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    format.maximumFractionDigits = 0
    return format.format(amount)
}

fun formatTimestamp(ts: Timestamp?, fallback: String = "Just now"): String {
    val date: Date = ts?.toDate() ?: return fallback
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
}

fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
fun currentTimeFormatted(): String = SimpleDateFormat("hh:mm a", Locale.US).format(Date())

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "CUSTOMER",
    val approvalStatus: String = "APPROVED",
    val language: String = "en",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val customerCode: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val city: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val staffCode: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val designation: String = "",
    val department: String = "",
    val status: String = "Active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val designation: String = "",
    val experienceYears: Long = 0L,
    val notes: String = "",
    val status: String = "PENDING",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Enquiry(
    @DocumentId val id: String = "",
    val enquiryCode: String = "",
    val userId: String = "",
    val customerName: String = "",
    val email: String = "",
    val phone: String = "",
    val serviceRequired: String = "",
    val projectLocation: String = "",
    val propertyType: String = "",
    val approxBudget: Double = 0.0,
    val description: String = "",
    val referenceImageUris: List<String> = emptyList(),
    val status: String = "New",
    val followUpNotes: String = "",
    val source: String = "IVAA App",
    val sourceAppName: String = "IVAA Architects & Interiors",
    val enquiryCategory: String = "Service Enquiry",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val isRead: Boolean = false,
    val readByAdminIds: List<String> = emptyList(),
    val dedupKey: String = "",
    val submittedAtDisplay: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Project(
    @DocumentId val id: String = "",
    val projectCode: String = "",
    val name: String = "",
    val customerUserId: String = "",
    val customerName: String = "",
    val location: String = "",
    val category: String = "Architecture",
    val status: String = "Planning",
    val budget: Double = 0.0,
    val startDate: String = "",
    val expectedCompletion: String = "",
    val assignedStaffUids: List<String> = emptyList(),
    val assignedStaffNames: String = "",
    val description: String = "",
    val progressPercent: Long = 0L,
    val customerVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectUpdate(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val customerUserId: String = "",
    val assignedStaffUids: List<String> = emptyList(),
    val authorUserId: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val title: String = "",
    val summary: String = "",
    val photoUri: String = "",
    val documentLabel: String = "",
    val approvedForCustomer: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Milestone(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val customerUserId: String = "",
    val assignedStaffUids: List<String> = emptyList(),
    val title: String = "",
    val dueDate: String = "",
    val status: String = "Pending",
    val progressPercent: Long = 0L,
    val approvedForCustomer: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectTask(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val assignedToUserId: String = "",
    val assignedToName: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = "Medium",
    val status: String = "Pending",
    val dueDate: String = "",
    val progressNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffName: String = "",
    val dateKey: String = "",
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val siteLocation: String = "",
    val status: String = "Present",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffName: String = "",
    val leaveType: String = "Casual",
    val fromDate: String = "",
    val toDate: String = "",
    val reason: String = "",
    val status: String = "Pending",
    val adminRemarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BillingLineItem(
    val description: String = "",
    val qty: Double = 1.0,
    val unitPrice: Double = 0.0
) {
    val lineTotal: Double get() = qty * unitPrice
}

@Keep
@IgnoreExtraProperties
data class Quotation(
    @DocumentId val id: String = "",
    val documentNumber: String = "",
    val customerUserId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val lineItems: List<Map<String, Any>> = emptyList(),
    val materialCharges: Double = 0.0,
    val labourCharges: Double = 0.0,
    val discount: Double = 0.0,
    val gstPercent: Double = 0.0,
    val gstAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val terms: String = "",
    val status: String = "Draft",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedLineItems(): List<BillingLineItem> = lineItems.map { map ->
        BillingLineItem(
            description = (map["description"] as? String).orEmpty(),
            qty = (map["qty"] as? Number)?.toDouble() ?: 1.0,
            unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Invoice(
    @DocumentId val id: String = "",
    val documentNumber: String = "",
    val customerUserId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val lineItems: List<Map<String, Any>> = emptyList(),
    val materialCharges: Double = 0.0,
    val labourCharges: Double = 0.0,
    val discount: Double = 0.0,
    val gstPercent: Double = 0.0,
    val gstAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val amountPaid: Double = 0.0,
    val remainingBalance: Double = 0.0,
    val dueDate: String = "",
    val terms: String = "",
    val status: String = "Issued",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedLineItems(): List<BillingLineItem> = lineItems.map { map ->
        BillingLineItem(
            description = (map["description"] as? String).orEmpty(),
            qty = (map["qty"] as? Number)?.toDouble() ?: 1.0,
            unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val paymentCode: String = "",
    val customerUserId: String = "",
    val customerName: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val invoiceId: String = "",
    val paymentType: String = "Project",
    val amount: Double = 0.0,
    val method: String = "Bank Transfer",
    val referenceNumber: String = "",
    val paymentDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val expenseCode: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val category: String = "Material",
    val amount: Double = 0.0,
    val expenseDate: String = "",
    val description: String = "",
    val status: String = "Paid",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Vendor(
    @DocumentId val id: String = "",
    val vendorCode: String = "",
    val name: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val email: String = "",
    val materialSpecialty: String = "",
    val totalPurchased: Double = 0.0,
    val totalPaid: Double = 0.0,
    val pendingBalance: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConsultationBooking(
    @DocumentId val id: String = "",
    val bookingCode: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val email: String = "",
    val serviceType: String = "",
    val preferredDate: String = "",
    val timeSlot: String = "",
    val slotKey: String = "",
    val notes: String = "",
    val status: String = "Pending",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConfirmedSlot(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val preferredDate: String = "",
    val timeSlot: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "General",
    val relatedId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerActivityEvent(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val phoneNumber: String = "",
    val activityType: String = "Customer Login",
    val timestampDisplay: String = "",
    val readByAdmin: Boolean = false,
    val dedupKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun formatDateTimeNow(): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

@Keep
@IgnoreExtraProperties
data class RealEstateProperty(
    @DocumentId val id: String = "",
    val propertyCode: String = "",
    val title: String = "",
    val propertyType: String = "Residential",
    val listingCategory: String = "For Sale",
    val price: Double = 0.0,
    val priceDisplay: String = "",
    val location: String = "",
    val areaSqFt: String = "",
    val bedrooms: String = "",
    val bathrooms: String = "",
    val description: String = "",
    val highlights: String = "",
    val imageUris: List<String> = emptyList(),
    val coverDrawableKey: String = "villa",
    val availabilityStatus: String = "Available",
    val featured: Boolean = false,
    val createdByAdminId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAccountRecord(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val linkedAuthUid: String = "",
    val active: Boolean = true,
    val isPrimary: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminDeviceRegistration(
    @DocumentId val id: String = "",
    val adminUserId: String = "",
    val adminName: String = "",
    val deviceId: String = "",
    val fcmToken: String = "",
    val platform: String = "android",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmailNotificationRecord(
    @DocumentId val id: String = "",
    val toEmails: List<String> = emptyList(),
    val subject: String = "",
    val body: String = "",
    val enquiryId: String = "",
    val source: String = "IVAA App",
    val status: String = "Queued",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanySettings(
    @DocumentId val id: String = "default",
    val companyName: String = "IVAA Architects & Interiors",
    val tagline: String = "Design. Build. Manage.",
    val address: String = "No. 42, Cathedral Garden Avenue, Chennai",
    val phone: String = "+91 93447 88139",
    val email: String = "mayahmed79@gmail.com",
    val gstNumber: String = "",
    val invoicePrefix: String = "IVAA-INV",
    val quotationPrefix: String = "IVAA-QT",
    val defaultTerms: String = "All quotations are valid for 30 days. Work commences upon written confirmation and advance receipt.",
    val gstEnabled: Boolean = false,
    val defaultGstPercent: Double = 0.0,
    val staffCanUploadPhotos: Boolean = true,
    val staffCanUpdateMilestones: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object IvaaCatalog {
    val projectCategories = listOf(
        "Architecture & Planning",
        "Residential Construction",
        "Commercial Construction",
        "Interior Design",
        "Home Renovation",
        "Office Renovation",
        "Kitchen Design",
        "Bedroom Design",
        "Living Room Design",
        "Modular Interiors",
        "Turnkey Projects",
        "3D Design & Visualization",
        "Consultation Services",
        "Real Estate"
    )
    val projectStatuses = listOf("Planning", "Design", "Approval", "In Progress", "On Hold", "Completed")
    val enquiryStatuses = listOf("New", "Contacted", "Discussion", "Quotation Sent", "Converted", "Rejected")
    val enquirySources = listOf("IVAA App", "External App")
    val enquiryCategories = listOf("Service Enquiry", "Service Request", "Real Estate")
    val realEstateTypes = listOf("Residential", "Commercial", "Apartment", "Independent House", "Villa", "Plot / Land")
    val realEstateListingCategories = listOf("For Sale", "For Lease", "New Launch")
    val realEstateStatuses = listOf("Available", "Reserved", "Sold")
    val propertyTypes = listOf("Luxury Villa", "Penthouse / Apartment", "Independent Home", "Commercial Studio", "Office / Retail", "Renovation Project", "Plot / Land")
    val consultationServices = listOf(
        "Architecture & Planning",
        "Residential Construction",
        "Commercial Construction",
        "Interior Design",
        "Home Renovation",
        "Office Renovation",
        "Kitchen Design",
        "Bedroom Design",
        "Living Room Design",
        "Modular Interiors",
        "Turnkey Projects",
        "3D Design & Visualization",
        "Consultation Services",
        "Real Estate Advisory"
    )
    val consultationTimeSlots = listOf("10:00 AM", "11:30 AM", "02:00 PM", "03:30 PM", "05:00 PM")
    val expenseCategories = listOf("Material", "Labour", "Vendor", "Site", "Office")
    val paymentTypes = listOf("Advance", "Project", "Milestone", "Final")
    val paymentMethods = listOf("Bank Transfer", "Cheque", "Cash", "UPI Ref")
    val leaveTypes = listOf("Casual", "Sick", "Earned")
    val taskPriorities = listOf("Low", "Medium", "High")
    val taskStatuses = listOf("Pending", "In Progress", "Completed")

    fun buildSlotKey(date: String, slot: String): String {
        val cleanDate = date.replace(Regex("[^a-zA-Z0-9\\-]"), "")
        val cleanSlot = slot.replace(Regex("[^a-zA-Z0-9]"), "")
        return "${cleanDate}_${cleanSlot}"
    }
}
