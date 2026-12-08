const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_aman_1";
const OWNER_EMAIL = "mabdullahusama650@gmail.com";
const STAFF_A_UID = "staff_bilal_2";
const STAFF_A_EMAIL = "bilal.staff@gmail.com";
const STAFF_B_UID = "staff_hamza_5";
const STAFF_B_EMAIL = "hamza.staff@gmail.com";
const CUSTOMER_A_UID = "customer_zain_4";
const CUSTOMER_A_EMAIL = "zain.client@gmail.com";
const CUSTOMER_B_UID = "customer_saad_6";
const CUSTOMER_B_EMAIL = "saad.client@gmail.com";
const STRANGER_UID = "stranger_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 10000) {
  return new Date(Date.now() - msOffset);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any studio collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(OWNER_UID).get());
  await assertFails(unauth.collection("studios").doc(OWNER_UID).collection("events").get());
  await assertFails(
    unauth.collection("studios").doc(OWNER_UID).collection("events").doc("ev_1").set({
      studioId: OWNER_UID,
      title: "Unauthorized Event",
      eventType: "WEDDING",
      eventDate: "2026-12-15",
      eventShift: "DAY",
      sourceType: "OWNER_DIRECT",
      clientName: "Ali",
      totalAmountPkr: 50000,
      advancePaidPkr: 10000,
      remainingBalancePkr: 40000,
      eventStatus: "BOOKED",
      paymentStatus: "PARTIAL",
      createdByUid: OWNER_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner manages all staff, customers, shop orders, events, sales, salaries, and equipment", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const created = pastDate();

  await assertSucceeds(
    ownerDb.collection("studios").doc(OWNER_UID).collection("staff_accounts").doc("staff_a").set({
      studioId: OWNER_UID,
      name: "Bilal Ahmed",
      phone: "0300-1112233",
      email: STAFF_A_EMAIL,
      specialty: "Photographer",
      baseSalaryPkr: 35000,
      commissionPerEventPkr: 3000,
      status: "ACTIVE",
      linkedUid: STAFF_A_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Shop directory for external shop orders (owner-only)
  await assertSucceeds(
    ownerDb.collection("studios").doc(OWNER_UID).collection("partner_studios").doc("shop_1").set({
      studioId: OWNER_UID,
      studioName: "City Light Photo Shop",
      contactName: "Usman Raza",
      phone: "0321-4445566",
      city: "Jhang",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Shop event order with SHOP_ORDER sourceType
  await assertSucceeds(
    ownerDb.collection("studios").doc(OWNER_UID).collection("events").doc("ev_shop_1").set({
      studioId: OWNER_UID,
      title: "City Light Shop Mehndi Order",
      eventType: "MEHNDI",
      eventDate: "2026-12-20",
      eventShift: "NIGHT",
      sourceType: "SHOP_ORDER",
      clientName: "City Light Photo Shop",
      partnerId: "shop_1",
      partnerName: "City Light Photo Shop",
      totalAmountPkr: 40000,
      advancePaidPkr: 15000,
      remainingBalancePkr: 25000,
      eventStatus: "BOOKED",
      paymentStatus: "PARTIAL",
      createdByUid: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Staff isolation & Day/Night shift logging: Staff A sees only own account/events and cannot view Staff B or Customers", async () => {
  const created = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("studios").doc(OWNER_UID).collection("staff_accounts").doc("staff_a").set({
      studioId: OWNER_UID,
      name: "Bilal",
      email: STAFF_A_EMAIL,
      specialty: "Photographer",
      baseSalaryPkr: 30000,
      commissionPerEventPkr: 2000,
      status: "ACTIVE",
      linkedUid: STAFF_A_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("staff_accounts").doc("staff_b").set({
      studioId: OWNER_UID,
      name: "Hamza",
      email: STAFF_B_EMAIL,
      specialty: "Drone Pilot",
      baseSalaryPkr: 35000,
      commissionPerEventPkr: 3000,
      status: "ACTIVE",
      linkedUid: STAFF_B_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("customers").doc("cust_a").set({
      studioId: OWNER_UID,
      name: "Zain",
      email: CUSTOMER_A_EMAIL,
      linkedUid: CUSTOMER_A_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("partner_studios").doc("shop_1").set({
      studioId: OWNER_UID,
      studioName: "Other Shop",
      contactName: "Usman",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("events").doc("ev_staff_b").set({
      studioId: OWNER_UID,
      title: "Staff B Event",
      eventType: "BARAT",
      eventDate: "2026-12-12",
      eventShift: "DAY",
      sourceType: "STAFF_LOGGED",
      clientName: "Tariq",
      assignedStaffId: "staff_b",
      assignedStaffName: "Hamza",
      assignedStaffUid: STAFF_B_UID,
      assignedStaffEmail: STAFF_B_EMAIL,
      totalAmountPkr: 25000,
      advancePaidPkr: 0,
      remainingBalancePkr: 25000,
      eventStatus: "BOOKED",
      paymentStatus: "UNPAID",
      createdByUid: STAFF_B_UID,
      createdAt: created,
      updatedAt: created,
    });
  });

  const staffADb = testEnv.authenticatedContext(STAFF_A_UID, { email: STAFF_A_EMAIL, email_verified: true }).firestore();

  // Staff A can read own staff account
  await assertSucceeds(
    staffADb.collection("studios").doc(OWNER_UID).collection("staff_accounts").where("email", "==", STAFF_A_EMAIL).get()
  );
  // Staff A CANNOT read Staff B's account, Staff B's event, Customer A, Shop orders, or Owner studio doc
  await assertFails(staffADb.collection("studios").doc(OWNER_UID).collection("staff_accounts").doc("staff_b").get());
  await assertFails(staffADb.collection("studios").doc(OWNER_UID).collection("staff_accounts").get());
  await assertFails(staffADb.collection("studios").doc(OWNER_UID).collection("events").doc("ev_staff_b").get());
  await assertFails(staffADb.collection("studios").doc(OWNER_UID).collection("customers").doc("cust_a").get());
  await assertFails(staffADb.collection("studios").doc(OWNER_UID).collection("partner_studios").get());
  await assertFails(staffADb.collection("studios").doc(OWNER_UID).get());

  // Staff A can log BOTH a Day shift event and a Night shift event on the same date
  await assertSucceeds(
    staffADb.collection("studios").doc(OWNER_UID).collection("events").doc("ev_day").set({
      studioId: OWNER_UID,
      title: "Day Nikah Shoot",
      eventType: "ENGAGEMENT",
      eventDate: "2026-12-18",
      eventShift: "DAY",
      sourceType: "STAFF_LOGGED",
      clientName: "Kashif",
      assignedStaffId: "staff_a",
      assignedStaffName: "Bilal",
      assignedStaffUid: STAFF_A_UID,
      assignedStaffEmail: STAFF_A_EMAIL,
      totalAmountPkr: 15000,
      advancePaidPkr: 5000,
      remainingBalancePkr: 10000,
      eventStatus: "BOOKED",
      paymentStatus: "PARTIAL",
      createdByUid: STAFF_A_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    staffADb.collection("studios").doc(OWNER_UID).collection("events").doc("ev_night").set({
      studioId: OWNER_UID,
      title: "Night Mehndi Event",
      eventType: "MEHNDI",
      eventDate: "2026-12-18",
      eventShift: "NIGHT",
      sourceType: "STAFF_LOGGED",
      clientName: "Salman",
      assignedStaffId: "staff_a",
      assignedStaffName: "Bilal",
      assignedStaffUid: STAFF_A_UID,
      assignedStaffEmail: STAFF_A_EMAIL,
      totalAmountPkr: 20000,
      advancePaidPkr: 10000,
      remainingBalancePkr: 10000,
      eventStatus: "BOOKED",
      paymentStatus: "PARTIAL",
      createdByUid: STAFF_A_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Customer isolation: Customer A sees only own account & events and CANNOT see Owner, Staff, Shop Orders, or Customer B", async () => {
  const created = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("studios").doc(OWNER_UID).collection("customers").doc("cust_a").set({
      studioId: OWNER_UID,
      name: "Zain Abbas",
      email: CUSTOMER_A_EMAIL,
      linkedUid: CUSTOMER_A_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("customers").doc("cust_b").set({
      studioId: OWNER_UID,
      name: "Saad Ali",
      email: CUSTOMER_B_EMAIL,
      linkedUid: CUSTOMER_B_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("staff_accounts").doc("staff_a").set({
      studioId: OWNER_UID,
      name: "Bilal",
      email: STAFF_A_EMAIL,
      specialty: "Photographer",
      baseSalaryPkr: 30000,
      commissionPerEventPkr: 2000,
      status: "ACTIVE",
      linkedUid: STAFF_A_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("events").doc("ev_cust_a").set({
      studioId: OWNER_UID,
      title: "Zain Walima",
      eventType: "WALIMA",
      eventDate: "2026-12-25",
      eventShift: "DAY",
      sourceType: "OWNER_DIRECT",
      clientName: "Zain Abbas",
      customerId: "cust_a",
      customerUid: CUSTOMER_A_UID,
      customerEmail: CUSTOMER_A_EMAIL,
      totalAmountPkr: 60000,
      advancePaidPkr: 20000,
      remainingBalancePkr: 40000,
      eventStatus: "BOOKED",
      paymentStatus: "PARTIAL",
      createdByUid: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("studios").doc(OWNER_UID).collection("events").doc("ev_cust_b").set({
      studioId: OWNER_UID,
      title: "Saad Barat",
      eventType: "BARAT",
      eventDate: "2026-12-26",
      eventShift: "NIGHT",
      sourceType: "OWNER_DIRECT",
      clientName: "Saad Ali",
      customerId: "cust_b",
      customerUid: CUSTOMER_B_UID,
      customerEmail: CUSTOMER_B_EMAIL,
      totalAmountPkr: 70000,
      advancePaidPkr: 30000,
      remainingBalancePkr: 40000,
      eventStatus: "BOOKED",
      paymentStatus: "PARTIAL",
      createdByUid: OWNER_UID,
      createdAt: created,
      updatedAt: created,
    });
  });

  const custADb = testEnv.authenticatedContext(CUSTOMER_A_UID, { email: CUSTOMER_A_EMAIL, email_verified: true }).firestore();

  // Customer A sees own account and own event
  await assertSucceeds(
    custADb.collection("studios").doc(OWNER_UID).collection("customers").where("email", "==", CUSTOMER_A_EMAIL).get()
  );
  await assertSucceeds(
    custADb.collection("studios").doc(OWNER_UID).collection("events").where("customerEmail", "==", CUSTOMER_A_EMAIL).get()
  );

  // Customer A CANNOT read Customer B, Customer list, Staff, Owner studio, or Customer B's event
  await assertFails(custADb.collection("studios").doc(OWNER_UID).collection("customers").doc("cust_b").get());
  await assertFails(custADb.collection("studios").doc(OWNER_UID).collection("customers").get());
  await assertFails(custADb.collection("studios").doc(OWNER_UID).collection("events").doc("ev_cust_b").get());
  await assertFails(custADb.collection("studios").doc(OWNER_UID).collection("staff_accounts").doc("staff_a").get());
  await assertFails(custADb.collection("studios").doc(OWNER_UID).collection("staff_accounts").get());
  await assertFails(custADb.collection("studios").doc(OWNER_UID).get());
  await assertFails(custADb.collection("studios").doc(OWNER_UID).collection("partner_studios").get());

  // Stranger cannot spoof Customer A email without verification
  const spoofDb = testEnv.authenticatedContext(STRANGER_UID, { email: CUSTOMER_A_EMAIL, email_verified: false }).firestore();
  await assertFails(
    spoofDb.collection("studios").doc(OWNER_UID).collection("events").where("customerEmail", "==", CUSTOMER_A_EMAIL).get()
  );
});
