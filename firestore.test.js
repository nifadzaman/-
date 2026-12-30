const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_svg_user";
const BOB_UID = "bob_svg_user";
const SAMPLE_SVG = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200"><text x="100" y="100">Hello</text></svg>';

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTemplatePayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Launch Badge",
    category: "BADGE",
    svgCode: SAMPLE_SVG,
    defaultBgHex: "TRANSPARENT",
    favorite: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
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

test("Unauthenticated user cannot list, read, create, update, or delete templates", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("users").doc(ALICE_UID).collection("templates");

  await assertFails(ref.get());
  await assertFails(ref.doc("tpl_1").get());
  await assertFails(ref.doc("tpl_1").set(validTemplatePayload(ALICE_UID)));
  await assertFails(ref.doc("tpl_1").update({ title: "Tampered", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(ref.doc("tpl_1").delete());
});

test("Owner can list empty collection, create, read, partially update, star, and delete template", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("templates");

  // Empty subcollection list must succeed (rule checks wildcard userId, never existing()).
  await assertSucceeds(colRef.get());

  // Create mirrors Kotlin repository payload (no @DocumentId `id` field).
  const docRef = colRef.doc("tpl_1");
  await assertSucceeds(docRef.set(validTemplatePayload(ALICE_UID)));

  // Read & list
  await assertSucceeds(docRef.get());
  await assertSucceeds(colRef.get());

  // Partial update mirroring Kotlin updateTemplate()
  await assertSucceeds(
    docRef.update({
      title: "Launch Badge v2",
      category: "POSTER",
      svgCode: SAMPLE_SVG.replace("Hello", "VectorSnap"),
      defaultBgHex: "#FFFFFF",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Favorite toggle mirroring Kotlin setFavorite()
  await assertSucceeds(
    docRef.update({
      favorite: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete
  await assertSucceeds(docRef.delete());
});

test("Cross-user isolation blocks Bob from accessing Alice's templates", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("templates")
      .doc("alice_tpl")
      .set(validTemplatePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = bobDb.collection("users").doc(ALICE_UID).collection("templates");

  await assertFails(aliceCol.get());
  await assertFails(aliceCol.doc("alice_tpl").get());
  await assertFails(aliceCol.doc("alice_tpl").update({ title: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceCol.doc("alice_tpl").delete());
  await assertFails(aliceCol.doc("bob_spoof").set(validTemplatePayload(BOB_UID)));
});

test("Schema validation rejects spoofed userId, ghost id field, invalid category/bg, future timestamps, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("templates");

  // Spoofed owner userId inside payload
  await assertFails(colRef.doc("t_spoof").set(validTemplatePayload(BOB_UID)));

  // Extra ghost field (`id` forbidden when Kotlin uses @DocumentId)
  await assertFails(colRef.doc("t_ghost").set(validTemplatePayload(ALICE_UID, { id: "t_ghost" })));

  // Invalid category enum
  await assertFails(colRef.doc("t_cat").set(validTemplatePayload(ALICE_UID, { category: "UNKNOWN" })));

  // Invalid background hex
  await assertFails(colRef.doc("t_bg").set(validTemplatePayload(ALICE_UID, { defaultBgHex: "red" })));

  // Empty title & overly long title
  await assertFails(colRef.doc("t_empty").set(validTemplatePayload(ALICE_UID, { title: "" })));
  await assertFails(colRef.doc("t_long").set(validTemplatePayload(ALICE_UID, { title: "A".repeat(81) })));

  // Tampered future timestamp
  await assertFails(colRef.doc("t_future").set(validTemplatePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })));

  // Valid create, then reject immutable createdAt / userId update and ghost field shadow update
  await assertSucceeds(colRef.doc("t_ok").set(validTemplatePayload(ALICE_UID)));
  await assertFails(colRef.doc("t_ok").update({ createdAt: new Date(Date.now() - 100), updatedAt: new Date(Date.now() - 100) }));
  await assertFails(colRef.doc("t_ok").update({ userId: BOB_UID, updatedAt: new Date(Date.now() - 100) }));
  await assertFails(colRef.doc("t_ok").update({ isAdmin: true, updatedAt: new Date(Date.now() - 100) }));
});
