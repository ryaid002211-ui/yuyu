const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "ryaid002211@gmail.com";
const DEV_EMAIL = "dev2@example.com";
const USER_UID = "user_uid_123";
const OTHER_UID = "other_uid_456";
const ADMIN_UID = "admin_uid_001";
const DEV_UID = "dev_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write portalApps or licenses", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("portalApps").get());
  await assertFails(unauth.collection("licenses").get());
  await assertFails(unauth.collection("licenses").doc("adminplus_abc123").get());
  await assertFails(
    unauth.collection("licenses").doc("adminplus_abc123").set({
      appKey: "adminplus",
      deviceCode: "abc123",
      deviceModel: "Test Phone",
      ownerUid: USER_UID,
      developerEmail: ADMIN_EMAIL,
      status: "trial",
      startDate: "2026-12-26",
      endDate: "2027-01-25",
      usedCount: 0,
      maxCount: 250,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Email spoofing with email_verified=false cannot access admin privileges", async () => {
  const spoofAdmin = testEnv
    .authenticatedContext(OTHER_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofAdmin.collection("portalApps").doc("custom_app").set({
      name: "Spoof",
      title: "Spoof",
      developerEmail: ADMIN_EMAIL,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(spoofAdmin.collection("licenses").get());
});

test("Verified portal admin can manage portalApps and licenses", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("portalApps").doc("adminplus").set({
      name: "الاداري الشامل",
      title: "مطور برنامج الاداري الشامل",
      icon: "▤",
      description: "لوحة مستقلة",
      developerEmail: ADMIN_EMAIL,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    adminDb.collection("licenses").doc("adminplus_e052d215556408cc").set({
      appKey: "adminplus",
      deviceCode: "e052d215556408cc",
      deviceModel: "HONOR HEY3-W00",
      ownerName: "رياض اليافعي",
      ownerUid: "",
      developerEmail: ADMIN_EMAIL,
      status: "active",
      startDate: "2026-12-21",
      endDate: "2027-12-21",
      usedCount: 0,
      maxCount: 0,
      activationKey: "RYH-ABCD-1234",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    adminDb.collection("licenses").where("appKey", "==", "adminplus").get()
  );
});

test("Android user can self-register trial ONLY and cannot escalate status or dates", async () => {
  const userDb = testEnv
    .authenticatedContext(USER_UID, {
      email: "customer@example.com",
      email_verified: true,
    })
    .firestore();

  const ref = userDb.collection("licenses").doc("adminplus_dev11223344");
  await assertSucceeds(
    ref.set({
      appKey: "adminplus",
      deviceCode: "dev11223344",
      deviceModel: "Samsung A54",
      ownerName: "عميل جديد",
      ownerUid: USER_UID,
      developerEmail: ADMIN_EMAIL,
      status: "trial",
      startDate: "2026-12-26",
      endDate: "2027-01-25",
      usedCount: 0,
      maxCount: 250,
      activationKey: "",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Allowed: monotonic usage update + model update
  await assertSucceeds(
    ref.update({
      deviceModel: "Samsung A54 5G",
      usedCount: 5,
      updatedAt: pastDate(1000),
    })
  );

  // Forbidden: escalating status to active
  await assertFails(
    ref.update({
      status: "active",
      updatedAt: pastDate(500),
    })
  );

  // Forbidden: extending endDate
  await assertFails(
    ref.update({
      endDate: "2030-01-01",
      updatedAt: pastDate(500),
    })
  );

  // Forbidden: ghost field injection
  await assertFails(
    ref.update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );

  // Forbidden: future timestamp
  await assertFails(
    ref.update({
      usedCount: 6,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Forbidden: self-creating an active license directly
  await assertFails(
    userDb.collection("licenses").doc("adminplus_hacked01").set({
      appKey: "adminplus",
      deviceCode: "hacked01",
      deviceModel: "Hacker Phone",
      ownerUid: USER_UID,
      developerEmail: ADMIN_EMAIL,
      status: "active",
      startDate: "2026-12-26",
      endDate: "2030-12-26",
      usedCount: 0,
      maxCount: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Allowed: user reads own license by doc and filtered list query
  await assertSucceeds(ref.get());
  await assertSucceeds(
    userDb.collection("licenses").where("ownerUid", "==", USER_UID).get()
  );

  // Forbidden: unfiltered list query
  await assertFails(userDb.collection("licenses").get());
});

test("Pre-registered unclaimed license can be claimed once by device user", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("licenses").doc("adminplus_e052d215556408cc").set({
      appKey: "adminplus",
      deviceCode: "e052d215556408cc",
      deviceModel: "HONOR HEY3-W00",
      ownerName: "عميل مفعل",
      ownerUid: "",
      developerEmail: ADMIN_EMAIL,
      status: "active",
      startDate: "2026-12-21",
      endDate: "2027-12-21",
      usedCount: 0,
      maxCount: 0,
      activationKey: "RYH-KEY1-9999",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const userDb = testEnv.authenticatedContext(USER_UID, {
    email: "buyer@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "other@example.com",
    email_verified: true,
  }).firestore();

  const ref = userDb.collection("licenses").doc("adminplus_e052d215556408cc");
  await assertSucceeds(ref.get());
  await assertSucceeds(
    ref.update({
      ownerUid: USER_UID,
      deviceModel: "HONOR HEY3-W00",
      updatedAt: pastDate(1000),
    })
  );

  // Another user can no longer read or hijack the claimed license
  await assertFails(otherDb.collection("licenses").doc("adminplus_e052d215556408cc").get());
  await assertFails(
    otherDb.collection("licenses").doc("adminplus_e052d215556408cc").update({
      ownerUid: OTHER_UID,
      updatedAt: pastDate(500),
    })
  );
});

test("Assigned developer can manage only their own program's licenses", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("portalApps").doc("custom_devapp").set({
      name: "برنامج جديد",
      title: "مطور برنامج جديد",
      developerEmail: DEV_EMAIL,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await ctx.firestore().collection("licenses").doc("custom_devapp_d1").set({
      appKey: "custom_devapp",
      deviceCode: "d1",
      deviceModel: "Pixel 8",
      ownerName: "عميل",
      ownerUid: USER_UID,
      developerEmail: DEV_EMAIL,
      status: "trial",
      startDate: "2026-12-26",
      endDate: "2027-01-25",
      usedCount: 0,
      maxCount: 250,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await ctx.firestore().collection("licenses").doc("adminplus_d2").set({
      appKey: "adminplus",
      deviceCode: "d2",
      deviceModel: "Pixel 9",
      ownerName: "عميل آخر",
      ownerUid: OTHER_UID,
      developerEmail: ADMIN_EMAIL,
      status: "active",
      startDate: "2026-12-26",
      endDate: "2027-12-26",
      usedCount: 0,
      maxCount: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const devDb = testEnv.authenticatedContext(DEV_UID, {
    email: DEV_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    devDb.collection("licenses").where("developerEmail", "==", DEV_EMAIL).where("appKey", "==", "custom_devapp").get()
  );
  await assertSucceeds(
    devDb.collection("licenses").doc("custom_devapp_d1").update({
      status: "active",
      endDate: "2027-12-26",
      updatedAt: pastDate(500),
    })
  );
  // Cannot access adminplus licenses
  await assertFails(devDb.collection("licenses").doc("adminplus_d2").get());
  await assertFails(
    devDb.collection("licenses").doc("adminplus_d2").update({
      status: "blocked",
      updatedAt: pastDate(500),
    })
  );
});
