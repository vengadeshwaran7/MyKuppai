const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_greenbin_1";
const BOB_UID = "bob_greenbin_2";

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reports").get());
  await assertFails(unauthDb.collection("communityPosts").get());
  await assertFails(unauthDb.collection("leaderboard").get());
});

test("UserProfile: owner create, partial update, cross-user & ghost-field denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Green",
      neighborhoodZone: "Chennai_Central",
      streetAddress: "42 Anna Nagar 2nd Ave",
      remindersEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      neighborhoodZone: "Bengaluru_East",
      remindersEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ neighborhoodZone: "Mumbai_West" }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      neighborhoodZone: "InvalidZone",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("WasteReport & DispatchReport: citizen creates with photoData+voiceNoteData, only Supervisor changes status", async () => {
  const SUPERVISOR_UID = "supervisor_uid_1";
  const SPOOF_UID = "spoof_uid_1";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const supervisorDb = testEnv.authenticatedContext(SUPERVISOR_UID, {
    email: "vengadeshwaran7@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext(SPOOF_UID, {
    email: "vengadeshwaran7@gmail.com",
    email_verified: false,
  }).firestore();

  const created = new Date(Date.now() - 4000);
  const reportRef = aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("report_1");
  const dispatchRef = aliceDb.collection("dispatchReports").doc("report_1");

  await assertSucceeds(
    reportRef.set({
      userId: ALICE_UID,
      issueType: "OPEN_DUMPING",
      location: "12.9716, 77.5946 • Gandhi Road",
      description: "Open dumping near corner park gate.",
      severity: "HIGH",
      status: "REPORTED",
      anonymous: true,
      beforePhotoUri: "",
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      voiceNoteData: "data:audio/mp4;base64,AAAAFGZ0eXA=",
      voiceNoteDurationSec: 12,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    dispatchRef.set({
      userId: ALICE_UID,
      reporterLabel: "Anonymous Resident",
      neighborhoodZone: "Chennai_Central",
      issueType: "OPEN_DUMPING",
      location: "12.9716, 77.5946 • Gandhi Road",
      description: "Open dumping near corner park gate.",
      severity: "HIGH",
      status: "REPORTED",
      anonymous: true,
      beforePhotoUri: "",
      afterPhotoUri: "",
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      voiceNoteData: "data:audio/mp4;base64,AAAAFGZ0eXA=",
      voiceNoteDurationSec: 12,
      assignedToId: "",
      assignedToName: "",
      resolutionNote: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Citizen Alice CANNOT change her own report status to IN_PROGRESS or CLEANED
  await assertFails(
    reportRef.update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    dispatchRef.update({
      status: "CLEANED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Spoofed unverified admin email CANNOT update dispatchReports or wardBroadcasts
  await assertFails(
    spoofDb.collection("dispatchReports").doc("report_1").update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 1800),
    })
  );

  // Non-owner citizen Bob cannot read Alice's dispatch report
  await assertFails(bobDb.collection("dispatchReports").doc("report_1").get());
  await assertFails(bobDb.collection("dispatchReports").get());

  // Verified Supervisor transitions status Reported -> In Progress -> Cleaned across both docs
  await assertSucceeds(
    supervisorDb.collection("dispatchReports").doc("report_1").update({
      status: "IN_PROGRESS",
      assignedToId: SUPERVISOR_UID,
      assignedToName: "Sanitary Supervisor",
      resolutionNote: "Crew forwarded via WhatsApp",
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    supervisorDb.collection("users").doc(ALICE_UID).collection("reports").doc("report_1").update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertSucceeds(
    supervisorDb.collection("dispatchReports").doc("report_1").update({
      status: "CLEANED",
      assignedToId: SUPERVISOR_UID,
      assignedToName: "Sanitary Supervisor",
      resolutionNote: "Spot cleared",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    supervisorDb.collection("users").doc(ALICE_UID).collection("reports").doc("report_1").update({
      status: "CLEANED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("WasteLog & ScrapPickupRequest: create, list, owner isolation, and immutable logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("wasteLogs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      stream: "SCRAP",
      itemLabel: "Scrap Pickup: Paper, Plastic",
      weightKg: 3.0,
      ecoPoints: 15,
      createdAt: now,
    })
  );
  await assertFails(logRef.update({ ecoPoints: 999 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wasteLogs").doc("log_1").delete());
  await assertSucceeds(logRef.delete());

  const scrapRef = aliceDb.collection("users").doc(ALICE_UID).collection("scrapRequests").doc("scrap_1");
  await assertSucceeds(
    scrapRef.set({
      userId: ALICE_UID,
      itemsSummary: "Paper, Cardboard",
      bagSize: "MEDIUM",
      address: "14th Cross St, Anna Nagar",
      dealerId: "dealer_ravi",
      dealerName: "Sri Murugan Scrap Mart",
      dealerPhone: "9840112233",
      status: "REQUESTED",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scrapRequests").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scrapRequests").get());
});

test("CommunityFeed: create post, appreciate clap, comment, author or Supervisor moderation delete", async () => {
  const SUPERVISOR_UID = "supervisor_uid_1";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const supervisorDb = testEnv.authenticatedContext(SUPERVISOR_UID, {
    email: "vengadeshwaran7@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  const postRef = aliceDb.collection("communityPosts").doc("post_1");
  await assertSucceeds(
    postRef.set({
      authorId: ALICE_UID,
      authorName: "Alice",
      wardOrStreet: "Ward 94 • Anna Nagar",
      tag: "Composting",
      caption: "Started kitchen pot composting today!",
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      likesCount: 0,
      likedBy: [],
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Neighbor Bob reads, likes, and posts congratulation comment
  await assertSucceeds(bobDb.collection("communityPosts").get());
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_1").update({
      likedBy: [BOB_UID],
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "சூப்பர்! 👏",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CANNOT delete Alice's post
  await assertFails(bobDb.collection("communityPosts").doc("post_1").delete());

  // Supervisor CAN delete inappropriate community post
  await assertSucceeds(supervisorDb.collection("communityPosts").doc("post_1").delete());
});

test("Leaderboard & WardBroadcast: signed-in read, owner standing, supervisor broadcast", async () => {
  const SUPERVISOR_UID = "supervisor_uid_1";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const supervisorDb = testEnv.authenticatedContext(SUPERVISOR_UID, {
    email: "vengadeshwaran7@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Priya",
      streetName: "Anna Nagar East",
      ecoPoints: 85,
      cleanStreakDays: 3,
      pickupsCompleted: 1,
      reportsCount: 1,
      cleanedSpotsCount: 1,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).update({ ecoPoints: 999, updatedAt: now }));

  await assertFails(
    aliceDb.collection("wardBroadcasts").doc("wb_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorRole: "SUPERVISOR",
      neighborhoodZone: "Chennai_Central",
      title: "Fake alert",
      message: "Unauthorized",
      priority: "INFO",
      createdAt: now,
    })
  );
  await assertSucceeds(
    supervisorDb.collection("wardBroadcasts").doc("wb_1").set({
      authorId: SUPERVISOR_UID,
      authorName: "Sanitary Supervisor",
      authorRole: "LOCAL_REP",
      neighborhoodZone: "Chennai_Central",
      title: "Street Cleaning Drive",
      message: "Cleaning crew reaching 2nd Avenue at 8 AM.",
      priority: "URGENT",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("wardBroadcasts").get());
});

test("ScrapRequests (empty phone) & PublicDustbins: shared read, owner/supervisor delete", async () => {
  const SUPERVISOR_UID = "supervisor_uid_2";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const supervisorDb = testEnv.authenticatedContext(SUPERVISOR_UID, {
    email: "vengadeshwaran7@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // OSM dealer without listed phone number must be allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scrapRequests").doc("sr_osm_1").set({
      userId: ALICE_UID,
      itemsSummary: "Paper, Cardboard",
      bagSize: "MEDIUM",
      address: "Main Road (11.01680, 76.95580)",
      dealerId: "osm_node_12345",
      dealerName: "Nearby Recycling Point",
      dealerPhone: "",
      status: "REQUESTED",
      createdAt: now,
    })
  );

  // Alice pins a missing public dustbin
  const binRef = aliceDb.collection("publicDustbins").doc("bin_1");
  await assertSucceeds(
    binRef.set({
      createdBy: ALICE_UID,
      binType: "DRY",
      latitude: 11.0168,
      longitude: 76.9558,
      note: "Near bus shelter",
      areaLabel: "Gandhipuram",
      createdAt: now,
    })
  );

  // Invalid bin type denied
  await assertFails(
    aliceDb.collection("publicDustbins").doc("bin_bad").set({
      createdBy: ALICE_UID,
      binType: "INVALID",
      latitude: 11.0168,
      longitude: 76.9558,
      note: "",
      areaLabel: "Gandhipuram",
      createdAt: now,
    })
  );

  // Bob can list shared dustbins but CANNOT delete Alice's pin or update unrelated fields
  await assertSucceeds(bobDb.collection("publicDustbins").get());
  await assertFails(bobDb.collection("publicDustbins").doc("bin_1").delete());
  await assertFails(aliceDb.collection("publicDustbins").doc("bin_1").update({ note: "Updated" }));

  // Non-admin CANNOT create an official municipal dustbin
  await assertFails(
    aliceDb.collection("publicDustbins").doc("bin_fake_official").set({
      createdBy: ALICE_UID,
      binType: "WET",
      latitude: 11.017,
      longitude: 76.956,
      note: "Fake official",
      areaLabel: "Gandhipuram",
      isOfficial: true,
      status: "NORMAL",
      createdAt: now,
    })
  );

  // Supervisor CAN create an official dustbin
  await assertSucceeds(
    supervisorDb.collection("publicDustbins").doc("bin_official_1").set({
      createdBy: SUPERVISOR_UID,
      binType: "WET",
      latitude: 11.0175,
      longitude: 76.9565,
      note: "Ward office bin",
      areaLabel: "Gandhipuram",
      isOfficial: true,
      status: "NORMAL",
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Citizen Bob CAN mark an existing dustbin as OVERFLOWING with optional photo
  await assertSucceeds(
    bobDb.collection("publicDustbins").doc("bin_official_1").update({
      status: "OVERFLOWING",
      reportedBy: BOB_UID,
      overflowPhotoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      updatedAt: now,
    })
  );

  // Citizen Bob CANNOT reset an overflowing bin back to NORMAL
  await assertFails(
    bobDb.collection("publicDustbins").doc("bin_official_1").update({
      status: "NORMAL",
      overflowPhotoData: "",
      reportedBy: "",
      updatedAt: now,
    })
  );

  // Supervisor CAN resolve an overflowing bin back to NORMAL
  await assertSucceeds(
    supervisorDb.collection("publicDustbins").doc("bin_official_1").update({
      status: "NORMAL",
      overflowPhotoData: "",
      reportedBy: "",
      updatedAt: now,
    })
  );

  // Supervisor can delete a pin
  await assertSucceeds(supervisorDb.collection("publicDustbins").doc("bin_1").delete());

  // Owner can delete their own pin
  await assertSucceeds(
    aliceDb.collection("publicDustbins").doc("bin_2").set({
      createdBy: ALICE_UID,
      binType: "WET",
      latitude: 11.017,
      longitude: 76.956,
      note: "Corner shop",
      areaLabel: "Gandhipuram",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("publicDustbins").doc("bin_2").delete());
});


