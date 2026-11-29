package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Mandatory End-to-End Test Suite verifying all 6 IVAA Multi-Admin Notification,
 * External App Integration, and Real Estate Module scenarios against production Room + Repository + Dispatcher.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminNotificationAndRealEstateE2ETest {

    private lateinit var db: IvaaLocalDatabase
    private lateinit var dao: IvaaRecordDao

    private val fatherAdminSession = LocalSession(
        userId = "local_admin_ahmed",
        role = UserRole.ADMIN,
        displayName = "Ahmed Ali",
        email = "mayahmed79@gmail.com",
        phone = "+91 93447 88139"
    )

    private val secondAdminSession = LocalSession(
        userId = "local_admin_imaya",
        role = UserRole.ADMIN,
        displayName = "Imaya",
        email = "imaya@ivaa.in",
        phone = "+91 98400 10002"
    )

    private val customerPhone2Session = LocalSession(
        userId = "cust_phone_9840155443",
        role = UserRole.CUSTOMER,
        displayName = "Mother Customer",
        email = "mother@example.com",
        phone = "+91 98401 55443"
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, IvaaLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.recordDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun bothExistingAdminsPreservedDynamicallyWithCorrectContacts() = runTest {
        val admins = IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
        assertEquals(2, admins.size)

        val ahmed = admins.firstOrNull { it.adminId == "local_admin_ahmed" }
        val imaya = admins.firstOrNull { it.adminId == "local_admin_imaya" }
        assertNotNull(ahmed)
        assertNotNull(imaya)

        // Primary Admin contact details (normalized from @mayahmed79@gmail.com)
        assertEquals("Ahmed Ali", ahmed!!.displayName)
        assertEquals("mayahmed79@gmail.com", ahmed.email)
        assertEquals("+91 93447 88139", ahmed.phone)
        assertTrue(ahmed.isPrimary)

        // Second Admin existing details preserved without overwriting
        assertEquals("Imaya", imaya!!.displayName)
        assertEquals("imaya@ivaa.in", imaya.email)
        assertEquals("+91 98400 10002", imaya.phone)
        assertFalse(imaya.isPrimary)

        // Re-seeding does NOT duplicate or overwrite either Admin
        val again = IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
        assertEquals(2, again.size)
    }

    @Test
    fun test1_FatherAdminOnPhone1_MotherSubmitsEnquiryOnPhone2_BothAdminsNotifiedAndVisible() = runTest {
        IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, fatherAdminSession.userId, fatherAdminSession.displayName, "phone_1", "fcm_father_phone1_token_123456"
        )
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, secondAdminSession.userId, secondAdminSession.displayName, "phone_imaya", "fcm_imaya_phone_token_123456"
        )

        // Mother submits an architecture enquiry on Phone 2
        val customerRepo = IvaaRepository(dao, customerPhone2Session, appContext = null)
        val submitResult = customerRepo.createEnquiry(
            customerName = "Mother Customer",
            email = "mother@example.com",
            phone = "+91 98401 55443",
            serviceRequired = "Architecture Enquiry",
            projectLocation = "Anna Nagar, Chennai",
            propertyType = "Independent House",
            approxBudget = 8500000.0,
            description = "Need architectural elevation and floor plan for 3BHK home",
            referenceImageUris = emptyList()
        )
        assertTrue(submitResult.isSuccess)

        // Father Admin (Admin 1) sees the enquiry immediately in Admin Dashboard
        val admin1Repo = IvaaRepository(dao, fatherAdminSession, appContext = null)
        val admin1Finance = IvaaFinanceRepository(admin1Repo)
        val admin1Enquiries = admin1Repo.observeAllEnquiries().first()
        assertEquals(1, admin1Enquiries.size)
        assertEquals("Mother Customer", admin1Enquiries.first().customerName)
        assertEquals("IVAA App", admin1Enquiries.first().source)

        // Admin 1 received formatted push notification
        val admin1Notifs = admin1Finance.observeOwnNotifications(fatherAdminSession.userId).first()
        assertEquals(1, admin1Notifs.size)
        assertEquals("NEW CUSTOMER ENQUIRY", admin1Notifs.first().title)
        assertTrue(admin1Notifs.first().message.contains("Customer: Mother Customer"))
        assertTrue(admin1Notifs.first().message.contains("Source: IVAA App"))

        // Second Admin (Admin 2) ALSO received notification & sees the same enquiry
        val admin2Repo = IvaaRepository(dao, secondAdminSession, appContext = null)
        val admin2Finance = IvaaFinanceRepository(admin2Repo)
        val admin2Enquiries = admin2Repo.observeAllEnquiries().first()
        assertEquals(1, admin2Enquiries.size)
        val admin2Notifs = admin2Finance.observeOwnNotifications(secondAdminSession.userId).first()
        assertEquals(1, admin2Notifs.size)
        assertEquals("NEW CUSTOMER ENQUIRY", admin2Notifs.first().title)

        // Email notification queued for BOTH Admin email addresses
        val emails = admin1Repo.observeEmailQueue().first()
        assertEquals(1, emails.size)
        assertTrue(emails.first().toEmails.contains("mayahmed79@gmail.com"))
        assertTrue(emails.first().toEmails.contains("imaya@ivaa.in"))
    }

    @Test
    fun test2_SecondAdminOnPhone2_NewCustomerSubmitsEnquiry_BothAdminsReceiveIt() = runTest {
        IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, secondAdminSession.userId, secondAdminSession.displayName, "phone_2", "fcm_admin2_phone2_token_123456"
        )

        val newCustomerSession = LocalSession(
            userId = "cust_phone_9944001122",
            role = UserRole.CUSTOMER,
            displayName = "Karthik Narayanan",
            email = "karthik@example.com",
            phone = "+91 99440 01122"
        )
        val customerRepo = IvaaRepository(dao, newCustomerSession, appContext = null)
        val res = customerRepo.createEnquiry(
            customerName = "Karthik Narayanan",
            email = "karthik@example.com",
            phone = "+91 99440 01122",
            serviceRequired = "Interior Design",
            projectLocation = "Coimbatore",
            propertyType = "Villa",
            approxBudget = 4200000.0,
            description = "Full Italian marble living room & modular kitchen",
            referenceImageUris = emptyList()
        )
        assertTrue(res.isSuccess)

        val admin2Repo = IvaaRepository(dao, secondAdminSession, appContext = null)
        val admin1Repo = IvaaRepository(dao, fatherAdminSession, appContext = null)
        val admin2Finance = IvaaFinanceRepository(admin2Repo)
        val admin1Finance = IvaaFinanceRepository(admin1Repo)

        // Both Admin 2 (logged in) AND Admin 1 (independently) receive the notification & enquiry
        assertEquals(1, admin2Repo.observeAllEnquiries().first().size)
        assertEquals(1, admin1Repo.observeAllEnquiries().first().size)
        assertEquals(1, admin2Finance.observeOwnNotifications(secondAdminSession.userId).first().size)
        assertEquals(1, admin1Finance.observeOwnNotifications(fatherAdminSession.userId).first().size)
    }

    @Test
    fun test3_ExternalAppEnquiry_NotifiesBothAdminsWithExternalSourceAndPreventsDuplicates() = runTest {
        IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)

        val externalPayload = ExternalEnquiryPayload(
            externalRequestId = "ext_req_4410",
            customerName = "Vikram Sundar",
            phone = "+91 98409 33221",
            email = "vikram@partner.in",
            requestType = "Turnkey Renovation",
            message = "Office floor renovation request from Partner App",
            location = "Velachery, Chennai",
            sourceAppName = "Partner Construction App",
            approxBudget = 12000000.0
        )

        val firstIngest = IvaaNotificationDispatcher.ingestExternalAppEnquiry(dao, externalPayload)
        assertTrue(firstIngest.isSuccess)
        val summary = firstIngest.getOrThrow()
        assertFalse(summary.wasDuplicate)
        assertEquals("External App", summary.enquiry.source)
        assertEquals("Service Request", summary.enquiry.enquiryCategory)
        assertEquals(setOf("local_admin_ahmed", "local_admin_imaya"), summary.notifiedAdminIds.toSet())

        // Replaying the exact same external webhook payload MUST be deduplicated cleanly
        val replay = IvaaNotificationDispatcher.ingestExternalAppEnquiry(dao, externalPayload)
        assertTrue(replay.isSuccess)
        assertTrue(replay.getOrThrow().wasDuplicate)

        val admin1Repo = IvaaRepository(dao, fatherAdminSession, appContext = null)
        val admin1Finance = IvaaFinanceRepository(admin1Repo)
        val admin2Finance = IvaaFinanceRepository(IvaaRepository(dao, secondAdminSession, appContext = null))

        // Exactly 1 enquiry in dashboard marked External App
        val allEnquiries = admin1Repo.observeAllEnquiries().first()
        assertEquals(1, allEnquiries.size)
        assertEquals("External App", allEnquiries.first().source)
        assertEquals("Partner Construction App", allEnquiries.first().sourceAppName)

        // Exactly 1 notification per Admin formatted as NEW SERVICE REQUEST / Source: External App
        val n1 = admin1Finance.observeOwnNotifications(fatherAdminSession.userId).first()
        val n2 = admin2Finance.observeOwnNotifications(secondAdminSession.userId).first()
        assertEquals(1, n1.size)
        assertEquals(1, n2.size)
        assertEquals("NEW SERVICE REQUEST", n1.first().title)
        assertTrue(n1.first().message.contains("Source: External App"))
    }

    @Test
    fun test4_RealEstatePropertyLifecycleAndEnquiryNotifiesBothAdmins() = runTest {
        IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)
        val admin1Repo = IvaaRepository(dao, fatherAdminSession, appContext = null)

        // Admin creates Real Estate listing with multiple photos
        val createProp = admin1Repo.saveRealEstateProperty(
            existingId = null,
            title = "ECR Luxury Sea-View Villa",
            propertyType = "Villa",
            listingCategory = "For Sale",
            price = 38500000.0,
            location = "East Coast Road, Chennai",
            areaSqFt = "4200 sq.ft",
            bedrooms = "4 BHK",
            bathrooms = "5 Bath",
            description = "Architectural courtyard villa with private garden.",
            highlights = "Private pool, teakwood interiors",
            imageUris = listOf("content://media/photo1", "content://media/photo2"),
            availabilityStatus = "Available",
            featured = true
        )
        assertTrue(createProp.isSuccess)

        val props = admin1Repo.observeAllRealEstateProperties().first()
        assertEquals(1, props.size)
        val property = props.first()
        assertEquals(2, property.imageUris.size)

        // Admin quick updates price & availability status
        val quickRes = admin1Repo.updateRealEstatePriceAndStatus(property.id, 39500000.0, "Reserved")
        assertTrue(quickRes.isSuccess)
        val updatedProp = admin1Repo.observeAllRealEstateProperties().first().first()
        assertEquals(39500000.0, updatedProp.price, 0.01)
        assertEquals("Reserved", updatedProp.availabilityStatus)

        // Customer submits a Real Estate enquiry on this property
        val customerRepo = IvaaRepository(dao, customerPhone2Session, appContext = null)
        val propEnqRes = customerRepo.createRealEstateEnquiry(
            property = updatedProp,
            customerName = "Mother Customer",
            phone = "+91 98401 55443",
            email = "mother@example.com",
            message = "Interested in a site visit this weekend"
        )
        assertTrue(propEnqRes.isSuccess)

        // Enquiry is linked to the property and visible to both Admins
        val enquiries = admin1Repo.observeAllEnquiries().first()
        assertEquals(1, enquiries.size)
        assertEquals("Real Estate", enquiries.first().enquiryCategory)
        assertEquals(updatedProp.id, enquiries.first().propertyId)
        assertEquals("ECR Luxury Sea-View Villa", enquiries.first().propertyTitle)

        // Both Admins received NEW REAL ESTATE ENQUIRY notifications
        val admin1Notifs = IvaaFinanceRepository(admin1Repo).observeOwnNotifications(fatherAdminSession.userId).first()
        val admin2Notifs = IvaaFinanceRepository(IvaaRepository(dao, secondAdminSession, appContext = null))
            .observeOwnNotifications(secondAdminSession.userId).first()
        assertEquals(1, admin1Notifs.size)
        assertEquals(1, admin2Notifs.size)
        assertEquals("NEW REAL ESTATE ENQUIRY", admin1Notifs.first().title)
        assertTrue(admin1Notifs.first().message.contains("ECR Luxury Sea-View Villa"))

        // Admin deletes the property cleanly
        val delRes = admin1Repo.deleteRealEstateProperty(updatedProp.id)
        assertTrue(delRes.isSuccess)
        assertEquals(0, admin1Repo.observeAllRealEstateProperties().first().size)
    }

    @Test
    fun test5_OneAdminLogsOut_OtherAdminContinuesReceivingAlerts_LoggedOutAdminSeesAllOnLogin() = runTest {
        IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)

        // Both Admins register devices
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, fatherAdminSession.userId, fatherAdminSession.displayName, "father_dev", "token_father_active_1234567890"
        )
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, secondAdminSession.userId, secondAdminSession.displayName, "imaya_dev", "token_imaya_active_1234567890"
        )

        // Admin 1 logs out -> ONLY Admin 1's device is deactivated; Admin 2's device stays active
        IvaaNotificationDispatcher.deactivateAdminDevice(dao, fatherAdminSession.userId, "father_dev")

        // New customer submits enquiry while Admin 1 is logged out
        val summary = IvaaNotificationDispatcher.ingestEnquiryAndNotifyAdmins(
            dao,
            Enquiry(
                id = "enq_while_admin1_out",
                enquiryCode = "IVAA-ENQ-7777",
                userId = customerPhone2Session.userId,
                customerName = "Priya Raman",
                phone = "+91 98400 55667",
                serviceRequired = "3D Architectural Visualization",
                projectLocation = "Madurai",
                propertyType = "Villa",
                status = "New",
                source = "IVAA App",
                enquiryCategory = "Service Enquiry"
            )
        )

        // Push targets ONLY Admin 2's active device (not logged-out Admin 1 device)
        assertEquals(1, summary.plannedDevicePushes.size)
        assertEquals("token_imaya_active_1234567890", summary.plannedDevicePushes.first().fcmToken)

        // When Admin 1 logs back in later, ALL enquiries & notifications remain visible in Admin 1's dashboard!
        val admin1Repo = IvaaRepository(dao, fatherAdminSession, appContext = null)
        val admin1Enquiries = admin1Repo.observeAllEnquiries().first()
        assertEquals(1, admin1Enquiries.size)
        assertEquals("Priya Raman", admin1Enquiries.first().customerName)
        assertFalse(admin1Enquiries.first().isRead)

        val admin1Notifs = IvaaFinanceRepository(admin1Repo).observeOwnNotifications(fatherAdminSession.userId).first()
        assertEquals(1, admin1Notifs.size)
    }

    @Test
    fun test6_BothAdminsLoggedInSimultaneouslyMultiDevice_SingleEnquiryZeroDuplicates() = runTest {
        IvaaNotificationDispatcher.ensureAdminAccountsSeeded(dao)

        // Both Admins logged in across 3 devices simultaneously (Father has phone + tablet; Imaya has phone)
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, fatherAdminSession.userId, fatherAdminSession.displayName, "father_phone", "token_father_phone_1234567890"
        )
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, fatherAdminSession.userId, fatherAdminSession.displayName, "father_tablet", "token_father_tablet_1234567890"
        )
        IvaaNotificationDispatcher.registerAdminDevice(
            dao, secondAdminSession.userId, secondAdminSession.displayName, "imaya_phone", "token_imaya_phone_1234567890"
        )

        val enquiry = Enquiry(
            id = "enq_simultaneous_01",
            enquiryCode = "IVAA-ENQ-8888",
            userId = customerPhone2Session.userId,
            customerName = "Arjun Menon",
            phone = "+91 98402 77880",
            serviceRequired = "Turnkey Construction",
            projectLocation = "OMR, Chennai",
            propertyType = "Residential",
            approxBudget = 15000000.0,
            status = "New",
            source = "IVAA App",
            enquiryCategory = "Service Enquiry",
            dedupKey = "simultaneous_test_key_01"
        )

        // First delivery
        val first = IvaaNotificationDispatcher.ingestEnquiryAndNotifyAdmins(dao, enquiry)
        assertFalse(first.wasDuplicate)
        assertEquals(3, first.plannedDevicePushes.size) // 1 push per active registered device

        // Duplicate delivery attempt (e.g. concurrent sync callback from second listener)
        val duplicate = IvaaNotificationDispatcher.ingestEnquiryAndNotifyAdmins(dao, enquiry.copy(id = "enq_simultaneous_dup"))
        assertTrue(duplicate.wasDuplicate)
        assertEquals(0, duplicate.plannedDevicePushes.size)

        // Verify strictly 1 enquiry record, 1 notification for Admin 1, 1 notification for Admin 2, 1 email record
        val admin1Repo = IvaaRepository(dao, fatherAdminSession, appContext = null)
        assertEquals(1, admin1Repo.observeAllEnquiries().first().size)
        assertEquals(1, IvaaFinanceRepository(admin1Repo).observeOwnNotifications(fatherAdminSession.userId).first().size)
        assertEquals(
            1,
            IvaaFinanceRepository(IvaaRepository(dao, secondAdminSession, appContext = null))
                .observeOwnNotifications(secondAdminSession.userId).first().size
        )
        assertEquals(1, admin1Repo.observeEmailQueue().first().size)

        // Mark enquiry read by Admin 1 -> synced read status across dashboard
        assertTrue(admin1Repo.markEnquiryRead(enquiry.id, true).isSuccess)
        val updated = admin1Repo.observeAllEnquiries().first().first()
        assertTrue(updated.isRead)
        assertTrue(updated.readByAdminIds.contains(fatherAdminSession.userId))
    }
}
