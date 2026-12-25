const { describe, it, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const DATABASE_ID = "ai-studio-android-a26d65bb-1a78-412d-8603-29870958908a";

let testEnv;

function validProjectPayload(uid, overrides = {}) {
  return {
    userId: uid,
    title: "My 4K Reel Cut",
    kind: "VIDEO",
    aspectRatio: "9:16",
    canvasStyle: "BLUR",
    canvasColorHex: "#0C0C10",
    durationMs: 12000,
    clipCount: 2,
    audioTrackCount: 1,
    filterId: "cinema_warm",
    exportResolution: "4K",
    exportFps: 60,
    exportBitrateMbps: 45,
    adjustments: {
      brightness: 0.05,
      contrast: 1.15,
      saturation: 1.1,
      warmth: 0.1,
      tint: 0.0,
      exposure: 0.1,
      sharpness: 0.3,
      vignette: 0.2,
      denoise: 0.15,
      fadeInMs: 500,
      fadeOutMs: 800,
      stabilizeLevel: 2,
      chromaEnabled: false,
    },
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 500),
    ...overrides,
  };
}

describe("Vreniq Firestore Security Rules", () => {
  before(async () => {
    const rules = fs.readFileSync("firestore.rules", "utf8");
    testEnv = await initializeTestEnvironment({
      projectId: "gen-lang-client-0871724308",
      firestore: {
        rules,
        host: "127.0.0.1",
        port: 8085,
      },
    });
  });

  after(async () => {
    await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  it("allows owner to create, read, list, update, and delete own project backup", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
    const ref = aliceDb.collection("users").doc("alice").collection("projects").doc("proj_123");
    await assertSucceeds(ref.set(validProjectPayload("alice")));
    await assertSucceeds(ref.get());
    await assertSucceeds(aliceDb.collection("users").doc("alice").collection("projects").get());
    await assertSucceeds(
      ref.update({
        title: "Updated 4K Edit",
        exportBitrateMbps: 50,
        updatedAt: new Date(Date.now() - 200),
      })
    );
    await assertSucceeds(ref.delete());
  });

  it("denies unauthenticated access", async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
    const ref = anonDb.collection("users").doc("alice").collection("projects").doc("proj_123");
    await assertFails(ref.get());
    await assertFails(ref.set(validProjectPayload("alice")));
  });

  it("denies cross-user read, list, write, and delete", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
    await aliceDb.collection("users").doc("alice").collection("projects").doc("proj_1").set(validProjectPayload("alice"));

    const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
    const aliceRef = bobDb.collection("users").doc("alice").collection("projects").doc("proj_1");
    await assertFails(aliceRef.get());
    await assertFails(bobDb.collection("users").doc("alice").collection("projects").get());
    await assertFails(aliceRef.update({ title: "Hacked" }));
    await assertFails(aliceRef.delete());
  });

  it("blocks ghost fields and invalid enum values", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
    const ref = aliceDb.collection("users").doc("alice").collection("projects").doc("proj_bad");
    await assertFails(ref.set(validProjectPayload("alice", { isAdmin: true })));
    await assertFails(ref.set(validProjectPayload("alice", { exportResolution: "16K" })));
  });

  it("blocks immutable field tampering on update", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
    const ref = aliceDb.collection("users").doc("alice").collection("projects").doc("proj_imm");
    await assertSucceeds(ref.set(validProjectPayload("alice")));
    await assertFails(ref.update({ userId: "bob", updatedAt: new Date(Date.now() - 100) }));
    await assertFails(ref.update({ createdAt: new Date(Date.now() - 50000), updatedAt: new Date(Date.now() - 100) }));
  });
});
