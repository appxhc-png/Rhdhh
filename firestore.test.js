const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_apex_001";
const BOB_UID = "bob_apex_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDoctorPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Dr. Muhammed Rasim S",
    qualification: "MBBS, Chief Medical Officer",
    specialty: "General & Emergency OP",
    departmentTitle: "Chief Medical Officer Consultation",
    defaultMorningStart: 540,
    defaultMorningEnd: 780,
    defaultEveningStart: 960,
    defaultEveningEnd: 1200,
    googleFormUrl: "https://docs.google.com/forms/d/e/rasim/viewform",
    active: true,
    sortOrder: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validServicePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "ECG & Echocardiogram (Echo)",
    category: "Cardiology Diagnostics",
    timingsLabel: "08:30 AM – 01:30 PM • 04:00 PM – 08:00 PM",
    notes: "Bring previous ECG strips if available.",
    available: true,
    sortOrder: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validBookingPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    doctorId: "doc_ramees",
    doctorName: "Dr. Muhammed Ramees",
    tokenNumber: "T-01",
    patientName: "Amina Khalid",
    patientPhone: "+91 98470 12345",
    patientAge: "64",
    visitType: "REVIEW",
    lastVisitDate: "2 Weeks Ago",
    bookingChannel: "PHONE_CALL",
    seatPool: "STANDARD",
    slotDate: "2026-12-12",
    slotTimeLabel: "10:15 AM",
    slotMinutes: 615,
    recordedTimeLabel: "09:14:22 AM",
    callDurationSeconds: 45,
    status: "CONFIRMED",
    recordedAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validClinicConfigPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    clinicName: "Apex Health Care",
    doctorName: "Dr. Muhammed Rasim S",
    specialty: "Multi-Specialty Clinic & Diagnostics",
    clinicPhone: "+91 98470 00000",
    googleFormUrl: "https://docs.google.com/forms/",
    clinicHoursLabel: "08:30 AM – 01:30 PM • 04:00 PM – 08:30 PM",
    morningHours: "08:30 AM – 01:30 PM",
    eveningHours: "04:00 PM – 08:30 PM",
    slotDurationMinutes: 15,
    clinicStatus: "OPEN_TODAY",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDaySchedulePayload(uid, dateKey = "2026-12-15", doctorId = "doc_rasim", overrides = {}) {
  const now = new Date(Date.now() - 2000);
  const base = {
    userId: uid,
    slotDate: dateKey,
    openState: "OPEN",
    customNote: "Evening OP only",
    morningStartMinutes: 570,
    morningEndMinutes: 780,
    eveningStartMinutes: 960,
    eveningEndMinutes: 1170,
    slotDurationMinutes: 15,
    bookingWindowRule: "BEFORE_24H",
    standardSeatLimit: 15,
    reservedSeatQuota: 3,
    reservedReleaseState: "LOCKED",
    slots: [
      {
        slotId: "slot_600",
        label: "10:00 AM",
        minutes: 600,
        period: "MORNING",
        slotState: "OPEN",
        breakNote: "",
      },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
  if (doctorId) {
    base.doctorId = doctorId;
  }
  return base;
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

test("Unauthenticated users are denied across doctors, clinic_services, bookings, and schedules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("doctors").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("clinic_services").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("day_schedules").get());
});

test("Authenticated owner can manage doctors and clinic_services with cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("doctors").doc("doc_rasim");
  await assertSucceeds(docRef.set(validDoctorPayload(ALICE_UID)));
  await assertSucceeds(
    docRef.update({
      active: false,
      googleFormUrl: "https://docs.google.com/forms/d/e/updated/viewform",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const svcRef = aliceDb.collection("users").doc(ALICE_UID).collection("clinic_services").doc("svc_ecg_echo");
  await assertSucceeds(svcRef.set(validServicePayload(ALICE_UID)));
  await assertSucceeds(
    svcRef.update({
      available: false,
      notes: "Maintenance until 11 AM",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("doctors").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("clinic_services").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("doctors").doc("doc_rasim").update({
      active: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Multi-doctor day_schedules composite IDs and legacy dateKey IDs validate strictly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Composite doc_rasim__2026-12-15 succeeds
  const compositeRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("day_schedules")
    .doc("doc_rasim__2026-12-15");
  await assertSucceeds(compositeRef.set(validDaySchedulePayload(ALICE_UID, "2026-12-15", "doc_rasim")));

  // Update schedule openState & seat limits succeeds
  await assertSucceeds(
    compositeRef.update({
      openState: "CLOSED",
      customNote: "Doctor Leave",
      standardSeatLimit: 18,
      reservedSeatQuota: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Legacy 2026-12-15 ID without doctorId still succeeds
  const legacyRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("day_schedules")
    .doc("2026-12-15");
  await assertSucceeds(legacyRef.set(validDaySchedulePayload(ALICE_UID, "2026-12-15", null)));

  // Mismatched composite ID rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("day_schedules")
      .doc("doc_najuma__2026-12-15")
      .set(validDaySchedulePayload(ALICE_UID, "2026-12-15", "doc_rasim"))
  );
});

test("Multi-doctor bookings and clinic_config master hours + status updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bookingRef = aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("b_multi_1");
  await assertSucceeds(bookingRef.set(validBookingPayload(ALICE_UID)));

  // Reassign doctor & reschedule succeeds
  await assertSucceeds(
    bookingRef.update({
      doctorId: "doc_amjitha",
      doctorName: "Dr. Amjitha PT",
      slotTimeLabel: "11:00 AM",
      slotMinutes: 660,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const cfgRef = aliceDb.collection("users").doc(ALICE_UID).collection("clinic_config").doc("default");
  await assertSucceeds(cfgRef.set(validClinicConfigPayload(ALICE_UID)));
  await assertSucceeds(
    cfgRef.update({
      clinicStatus: "BREAK",
      morningHours: "08:30 AM – 01:30 PM",
      eveningHours: "04:00 PM – 08:30 PM",
      whatsappChannelUrl: "https://whatsapp.com/channel/apexhealthcare",
      appsScriptUrl: "https://script.google.com/macros/s/apex/exec",
      autoSyncEnabled: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});
