const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user cannot read or write any cinema/IPTV collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/movieSites`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/movieSites`).doc("site_1").set({
      userId: ALICE_UID,
      name: "Takflix",
      url: "https://takflix.com",
      category: "Фільми",
      notes: "",
      favorite: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/iptvPlaylists`).get());
});

test("MovieSite: owner create, partial update, list, and invalid payload rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/movieSites`).doc("site_1").set({
      userId: ALICE_UID,
      name: "Takflix",
      url: "https://takflix.com",
      category: "Фільми",
      notes: "Українське кіно",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/movieSites`).doc("site_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/movieSites`).get());

  // Cross-user access denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/movieSites`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/movieSites`).doc("site_1").get());

  // Reject extra id field matching @DocumentId trap
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/movieSites`).doc("site_2").set({
      id: "site_2",
      userId: ALICE_UID,
      name: "Bad",
      url: "https://example.com",
      category: "Фільми",
      notes: "",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid non-HTTP URL
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/movieSites`).doc("site_3").set({
      userId: ALICE_UID,
      name: "JS Scheme",
      url: "javascript:alert(1)",
      category: "Фільми",
      notes: "",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/movieSites`).doc("site_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("SavedMedia, IptvPlaylist, FavoriteChannel, WatchHistoryEntry: owner CRUD & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/savedMedia`).doc("media_1").set({
      userId: ALICE_UID,
      title: "Big Buck Bunny",
      streamUrl: "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
      sourceSite: "Mux Test",
      category: "Фільм",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/iptvPlaylists`).doc("pl_1").set({
      userId: ALICE_UID,
      name: "Україна IPTV",
      sourceUrl: "https://iptv-org.github.io/iptv/countries/ua.m3u",
      inlineContent: "",
      sourceType: "URL",
      channelCount: 42,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/favoriteChannels`).doc("ch_1").set({
      userId: ALICE_UID,
      name: "Суспільне Культура",
      streamUrl: "https://example.com/live.m3u8",
      logoUrl: "",
      groupTitle: "Культура",
      playlistName: "Україна IPTV",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/watchHistory`).doc("hist_1").set({
      userId: ALICE_UID,
      title: "Суспільне Культура",
      streamUrl: "https://example.com/live.m3u8",
      mediaType: "IPTV",
      playerMode: "BUILTIN",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp tampered payload fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/watchHistory`).doc("hist_bad").set({
      userId: ALICE_UID,
      title: "Future",
      streamUrl: "https://example.com/live.m3u8",
      mediaType: "IPTV",
      playerMode: "BUILTIN",
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Bob cannot write to Alice's subcollections
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/iptvPlaylists`).doc("pl_bob").set({
      userId: BOB_UID,
      name: "Hijack",
      sourceUrl: "https://example.com/list.m3u",
      inlineContent: "",
      sourceType: "URL",
      channelCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("TorrServerProfile: owner CRUD, region allowlist, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/torrServers`).doc("ts_ua").set({
      userId: ALICE_UID,
      name: "TorrServer Україна",
      baseUrl: "http://127.0.0.1:8090",
      region: "Україна",
      username: "",
      password: "",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/torrServers`).doc("ts_ua").update({
      region: "Росія",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid region rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/torrServers`).doc("ts_bad").set({
      userId: ALICE_UID,
      name: "Bad Region",
      baseUrl: "http://127.0.0.1:8090",
      region: "Mars",
      username: "",
      password: "",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/torrServers`).get());
});

