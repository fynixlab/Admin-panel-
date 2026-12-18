const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const OTHER_UID = "other_uid_999";
const ADMIN_EMAIL = "nskskkskssd@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedAdminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function nonAdminContext() {
  return testEnv.authenticatedContext(OTHER_UID, {
    email: "intruder@gmail.com",
    email_verified: true,
  });
}

test("Unauthenticated users cannot read or write admin_collections or admin_logs", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("admin_collections").get());
  await assertFails(db.collection("admin_logs").get());
  await assertFails(
    db.collection("admin_collections").doc("col_1").set({
      userId: ADMIN_UID,
      path: "users",
      label: "Users",
      category: "USERS",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const db = unverifiedAdminContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    db.collection("admin_collections").doc("col_1").set({
      userId: ADMIN_UID,
      path: "users",
      label: "Users",
      category: "USERS",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(db.collection("admin_collections").where("userId", "==", ADMIN_UID).get());
});

test("Non-admin authenticated user cannot read or write admin collections", async () => {
  const db = nonAdminContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    db.collection("admin_collections").doc("col_1").set({
      userId: OTHER_UID,
      path: "users",
      label: "Users",
      category: "USERS",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(db.collection("admin_collections").where("userId", "==", OTHER_UID).get());
});

test("Verified admin: valid create, filtered list, partial update, and delete on admin_collections", async () => {
  const db = adminContext().firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("admin_collections").doc("col_users").set({
      userId: ADMIN_UID,
      path: "users",
      label: "App Users",
      category: "USERS",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.collection("admin_collections").where("userId", "==", ADMIN_UID).get()
  );

  // Unfiltered list query must fail
  await assertFails(db.collection("admin_collections").get());

  // Valid partial update
  await assertSucceeds(
    db.collection("admin_collections").doc("col_users").update({
      label: "Registered Users",
      updatedAt: updated,
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    db.collection("admin_collections").doc("col_ghost").set({
      id: "col_ghost",
      userId: ADMIN_UID,
      path: "users",
      label: "Users",
      category: "USERS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    db.collection("admin_collections").doc("col_users").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("admin_collections").doc("col_future").set({
      userId: ADMIN_UID,
      path: "notices",
      label: "Notices",
      category: "CONTENT",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(db.collection("admin_collections").doc("col_users").delete());
});

test("Verified admin: admin_logs are append-only (create & filtered list succeed, update fails)", async () => {
  const db = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("admin_logs").doc("log_1").set({
      userId: ADMIN_UID,
      action: "UPDATE",
      collectionPath: "notices",
      documentId: "notice_01",
      summary: "Updated banner message",
      createdAt: now,
    })
  );

  await assertSucceeds(
    db.collection("admin_logs").where("userId", "==", ADMIN_UID).get()
  );

  await assertFails(db.collection("admin_logs").get());

  await assertFails(
    db.collection("admin_logs").doc("log_1").update({
      summary: "Tampered log",
    })
  );

  await assertSucceeds(db.collection("admin_logs").doc("log_1").delete());
});
