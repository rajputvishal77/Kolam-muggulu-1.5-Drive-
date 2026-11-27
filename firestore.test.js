const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-kolam-studio-rules";
const ALICE_UID = "alice_kolam_123";
const BOB_UID = "bob_kolam_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function validProfileCreate(uid, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    displayName: "Ananya Artist",
    email: "ananya@example.com",
    deviceName: "Google Pixel 9",
    designCount: 4,
    favoriteCount: 2,
    autoSyncEnabled: true,
    lastBackupAtMs: 1730000000000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDesignCreate(uid, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    name: "5x5 Lotus Sikku",
    description: "Festival morning kolam",
    family: "SQUARE",
    formula: "5×5",
    squareRows: 5,
    squareCols: 5,
    diamondPeak: 5,
    rowSequenceText: "1-3-5-3-1",
    dots: [
      { x2: 0, y2: 0 },
      { x2: 2, y2: 0 },
    ],
    openGates: [{ x2: 1, y2: 0, open: true }],
    markerStrokes: [
      {
        colorHex: "#FDE047",
        widthDp: 12.0,
        closed: false,
        points: [
          { x: 0.0, y: 0.0 },
          { x: 1.0, y: 1.0 },
        ],
      },
    ],
    vertexOffsets: [
      { dotX2: 0, dotY2: 0, gateX2: 1, gateY2: 0, x: 0.2, y: -0.1 },
    ],
    curvature: 0.88,
    loopRadius: 0.45,
    strokeWidth: 4.2,
    colorMode: "FESTIVAL",
    brushColorHex: "#F8FAFC",
    rotationDegrees: 45.0,
    chalkGlow: true,
    hideAutoWeave: false,
    favorite: true,
    localCreatedAtMs: 1730000000000,
    localUpdatedAtMs: 1730000005000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSettingsCreate(uid, ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    homeQuickToggleEnabled: true,
    homeStartTab: "LEARN",
    boxPlayEnabled: false,
    boxOutsideOpacity: 0.22,
    stepDivisionMode: "DIVIDE_EACH_STROKE",
    stepDivideEachCount: 2,
    stepDivideFullCount: 8,
    compactStepBar: true,
    autoStopAtPart: false,
    topPatternInfo: true,
    geometricAnalysis: true,
    tapHoldFullPreview: true,
    showGates: true,
    symmetryGuides: true,
    chalkGlow: true,
    inkSplatterEffects: true,
    touchMagnifierLoupe: true,
    hapticFeedbackEnabled: true,
    transparentThemeEnabled: false,
    themeMode: "DARK",
    themePalette: "ORION_INDIGO",
    materialYouEnabled: true,
    smoothMotionEnabled: true,
    compactModeEnabled: false,
    enable3dFeatures: true,
    arQuickPlaceFallback: true,
    arFreeOverlayMode: false,
    arSnapToGrid: false,
    arShowFloorHeightSlider: false,
    arShowSurfaceGrid: false,
    arShowStatusBanner: false,
    arAutoTrackSurface: true,
    splatterShape: "GRAINS",
    splatterColorSource: "RICE_WHITE",
    splatterCount: 7,
    splatterSpreadDp: 16.0,
    splatterSizeDp: 1.6,
    splatterDurationMs: 380,
    splatterGravity: "SUBTLE",
    splatterShowRing: false,
    splatterTrailEnabled: false,
    floorScaleEnabled: false,
    floorScaleUnit: "FT_1",
    floorWidthSquares: 10,
    floorHeightSquares: 10,
    floorAlignmentMode: "SQUARE_EQUALS_DOT_STEP",
    dotSpacingPx: 48.0,
    dotSizePx: 3.6,
    gridOpacity: 0.35,
    showDots: true,
    dotShape: "CIRCLE",
    dotColorHex: "#94A3B8",
    drawingPaletteMode: "NEW_PALETTE",
    activeKolamPaletteId: "rangoli_festive",
    syncPaletteDotColor: true,
    watermarkEnabled: true,
    shareWatermarkName: "KOLAM STUDIO",
    localUpdatedAtMs: 1730000010000,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules,
    },
  });
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test("unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfileCreate(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("designs").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("designs")
      .doc("design_1")
      .set(validDesignCreate(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .set(validSettingsCreate(ALICE_UID))
  );
});

test("owner can create, read, update, and delete backup profile while immutable fields are locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  const createdTs = new Date(Date.now() - 10000);

  await assertSucceeds(profileRef.set(validProfileCreate(ALICE_UID, createdTs)));
  await assertSucceeds(profileRef.get());

  // Listing /users is denied
  await assertFails(aliceDb.collection("users").get());

  // Partial update of mutable fields succeeds
  await assertSucceeds(
    profileRef.update({
      designCount: 7,
      favoriteCount: 3,
      autoSyncEnabled: false,
      lastBackupAtMs: 1730000099999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampering with immutable userId or createdAt fails
  await assertFails(
    profileRef.update({ userId: BOB_UID, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field injection fails
  await assertFails(
    profileRef.update({ isAdmin: true, updatedAt: new Date(Date.now() - 500) })
  );

  // Future timestamp fails
  await assertFails(
    profileRef.update({ updatedAt: new Date(Date.now() + 60000) })
  );

  // Owner delete succeeds
  await assertSucceeds(profileRef.delete());
});

test("owner can create, list, update, and delete synced Kolam designs with strict schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const designsCol = aliceDb.collection("users").doc(ALICE_UID).collection("designs");
  const designRef = designsCol.doc("design_abc123");
  const createdTs = new Date(Date.now() - 10000);

  // Valid Kotlin-aligned create succeeds
  await assertSucceeds(designRef.set(validDesignCreate(ALICE_UID, createdTs)));

  // Owner list & get succeed
  const listSnap = await assertSucceeds(designsCol.get());
  assert.equal(listSnap.size, 1);
  await assertSucceeds(designRef.get());

  // Valid partial update (rename + toggle favorite) succeeds
  await assertSucceeds(
    designRef.update({
      name: "5x5 Lotus Sikku (Gold)",
      favorite: false,
      localUpdatedAtMs: 1730000050000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid family enum fails
  await assertFails(
    designRef.update({
      family: "HEXAGON_INVALID",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Oversized name (> 120 chars) fails
  await assertFails(
    designRef.update({
      name: "K".repeat(121),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Changing immutable createdAt or userId fails
  await assertFails(
    designRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    designRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Injecting unexpected "id" (@DocumentId) field fails
  await assertFails(
    designsCol.doc("design_extra").set({
      ...validDesignCreate(ALICE_UID, createdTs),
      id: "design_extra",
    })
  );

  // Owner delete succeeds
  await assertSucceeds(designRef.delete());
});

test("owner can create and update synced studio settings only at preferences/settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prefsCol = aliceDb.collection("users").doc(ALICE_UID).collection("preferences");
  const settingsRef = prefsCol.doc("settings");
  const createdTs = new Date(Date.now() - 10000);

  // Arbitrary preference doc ID rejected
  await assertFails(
    prefsCol.doc("other_doc").set(validSettingsCreate(ALICE_UID, createdTs))
  );

  // Valid settings create succeeds
  await assertSucceeds(settingsRef.set(validSettingsCreate(ALICE_UID, createdTs)));
  await assertSucceeds(settingsRef.get());

  // Valid settings update succeeds
  await assertSucceeds(
    settingsRef.update({
      themeMode: "OLED",
      enable3dFeatures: false,
      watermarkEnabled: false,
      shareWatermarkName: "MY KOLAM",
      localUpdatedAtMs: 1730000090000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Oversized watermark (> 40 chars) fails
  await assertFails(
    settingsRef.update({
      shareWatermarkName: "W".repeat(41),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field fails
  await assertFails(
    settingsRef.update({
      secretRole: "owner",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("cross-user access is strictly forbidden across profile, designs, and settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfileCreate(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("designs")
      .doc("design_1")
      .set(validDesignCreate(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .set(validSettingsCreate(ALICE_UID, ts))
  );

  // Bob cannot read, list, update, create, or delete any of Alice's data
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ designCount: 99, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("designs").doc("design_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("designs").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("designs")
      .doc("design_2")
      .set(validDesignCreate(BOB_UID, ts))
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("designs")
      .doc("design_1")
      .update({ favorite: false, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("designs").doc("design_1").delete()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("settings")
      .update({ themeMode: "LIGHT", updatedAt: new Date(Date.now() - 500) })
  );
});
