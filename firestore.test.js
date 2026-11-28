const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";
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

test("Unauthenticated access is denied across all Intraverse collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/universes`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/tracks`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/universes`).doc("univ_a").set({
      userId: ALICE_UID,
      name: "Post-Moderncore",
      slug: "post-moderncore",
      protectedUniverse: false,
      systemDefault: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's workspace", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/universes`).doc("univ_hebrew").set({
      userId: ALICE_UID,
      name: "Hebrew Metal / Post-Hardcore",
      slug: "hebrew-metal-post-hardcore",
      protectedUniverse: true,
      systemDefault: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/universes`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/universes`).doc("univ_hebrew").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/tracks`).doc("track_1").set({
      userId: BOB_UID,
      universeId: "univ_hebrew",
      title: "Hijack",
      favorite: false,
      playCount: 0,
      energyLevel: "UNANALYZED",
      bpmSource: "UNAVAILABLE",
      keySource: "UNAVAILABLE",
      energySource: "UNAVAILABLE",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Protected universe cannot be deleted; tracks & audio metrics update cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/universes`).doc("univ_hebrew").set({
      userId: ALICE_UID,
      name: "Hebrew Metal / Post-Hardcore",
      slug: "hebrew-metal",
      protectedUniverse: true,
      systemDefault: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/universes`).doc("univ_hebrew").delete());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tracks`).doc("trk_01").set({
      userId: ALICE_UID,
      universeId: "univ_hebrew",
      title: "Glass Skyline",
      artist: "Writeous",
      durationMs: 215000,
      favorite: false,
      playCount: 0,
      bpm: 0,
      musicalKey: "",
      energyScore: 0,
      energyLevel: "UNANALYZED",
      bpmSource: "UNAVAILABLE",
      keySource: "UNAVAILABLE",
      energySource: "UNAVAILABLE",
      characteristicTags: ["Drop C", "Muscular Riffs"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update from Audio Analysis Engine
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tracks`).doc("trk_01").update({
      bpm: 142.5,
      musicalKey: "C Minor",
      energyScore: 0.84,
      energyLevel: "HIGH",
      bpmSource: "DETECTED",
      keySource: "DETECTED",
      energySource: "DETECTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & @DocumentId 'id' injection
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tracks`).doc("trk_02").set({
      id: "trk_02",
      userId: ALICE_UID,
      universeId: "univ_hebrew",
      title: "Bad Doc",
      favorite: false,
      playCount: 0,
      energyLevel: "UNANALYZED",
      bpmSource: "UNAVAILABLE",
      keySource: "UNAVAILABLE",
      energySource: "UNAVAILABLE",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Songwriting projects, immutable lyric revisions, and locked demo takes enforce rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/projects`).doc("proj_1").set({
      userId: ALICE_UID,
      universeId: "univ_post_moderncore",
      catalogueGroup: "Writeous",
      releaseType: "SINGLE",
      title: "Static Between Us",
      concept: "Tension between restraint and breakdown impact",
      currentLyrics: "Verse 1\nLeave the porch light on & count the miles",
      arScores: [8, 8, 9, 8, 8, 9, 7, 8, 8, 9, 7, 8, 8],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/projects/proj_1/revisions`).doc("rev_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      versionNumber: 1,
      label: "Focus Mode Draft v1",
      lyricsText: "Verse 1\nLeave the porch light on & count the miles",
      changeNote: "Initial focus capture",
      createdAt: created,
    })
  );

  // Revisions are strictly append-only (update and delete forbidden)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/projects/proj_1/revisions`).doc("rev_1").update({
      lyricsText: "Overwritten!",
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/projects/proj_1/revisions`).doc("rev_1").delete()
  );

  // Original demo take must set lockedOriginal: true and cannot be overwritten
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/projects/proj_1/demos`).doc("demo_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      title: "Focus Vocal Take 1",
      takeType: "VOCAL",
      localFilePath: "/data/user/0/app/files/demos/take_1.m4a",
      durationMs: 14200,
      bpmAtRecording: 138,
      lockedOriginal: true,
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/projects/proj_1/demos`).doc("demo_1").update({
      localFilePath: "/replaced.m4a",
    })
  );
});

test("Sound Lab sets, timestamped notes, playlists, and influences validate cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/soundLabSets`).doc("set_1").set({
      userId: ALICE_UID,
      universeId: "univ_post_moderncore",
      projectId: "proj_1",
      name: "Chorus Punch Study",
      trackAId: "trk_01",
      trackBId: "trk_02",
      loopStartMs: 42000,
      loopEndMs: 68000,
      comparisonFocus: "CHORUS",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/soundLabSets/set_1/notes`).doc("note_1").set({
      userId: ALICE_UID,
      setId: "set_1",
      trackId: "trk_01",
      timestampMs: 45200,
      category: "GUITARS",
      sectionTag: "Chorus Entry",
      noteText: "Low-tuned octave slide opens wide stereo field before chest-belt hook",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/influences`).doc("inf_1").set({
      userId: ALICE_UID,
      universeId: "univ_post_moderncore",
      artistName: "Bring Me The Horizon",
      albumOrSong: "Sempiternal",
      characteristicTags: ["Dynamic Contrast", "Dark Nasal Grit", "Huge Melodic Hooks"],
      vocalStyleTags: ["Strained Edge", "Chest Belt"],
      guitarToneTags: ["Low-Tuned Muscular"],
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Album workspaces, tracklist reordering, and immutable sequence versions enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/albums`).doc("album_wayn").set({
      userId: ALICE_UID,
      universeId: "univ_post_moderncore",
      catalogueGroup: "Writeous",
      title: "Who Are You Now",
      releaseFormat: "EP",
      status: "WRITING",
      concept: "Confusion to self-understanding",
      albumNotes: "First half unstable, second half resolved.",
      targetTrackCount: 4,
      themes: ["Identity", "Isolation", "Transformation"],
      songThemeMap: { proj_1: ["Identity"] },
      trackIds: ["proj_1", "proj_2"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reorder tracks & update notes succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/albums`).doc("album_wayn").update({
      trackIds: ["proj_2", "proj_1"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Append-only version snapshot succeeds, update/delete fail
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/albums/album_wayn/versions`).doc("ver_1").set({
      userId: ALICE_UID,
      albumId: "album_wayn",
      versionNumber: 1,
      editionLabel: "Original Sequence",
      trackIdsSnapshot: ["proj_2", "proj_1"],
      notes: "Tighter opening pacing",
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/albums/album_wayn/versions`).doc("ver_1").update({
      editionLabel: "Mutated",
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/albums/album_wayn/versions`).doc("ver_1").delete()
  );

  // Cross-user access denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/albums`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/albums/album_wayn/versions`).get());
});

test("Song identities, Song Family evolution, and Smart Version Detection track updates enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/songIdentities`).doc("sid_silence").set({
      userId: ALICE_UID,
      universeId: "univ_post_moderncore",
      canonicalTitle: "Let The Silence Speak",
      primaryArtist: "My Songs",
      canonicalTrackId: "my_song_silence_melodic",
      musicalWorkId: "S001",
      evolutionStages: ["V1 Demo|Early melodic take|my_song_silence_melodic"],
      relatedSongLinks: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tracks`).doc("trk_v1").set({
      userId: ALICE_UID,
      universeId: "univ_post_moderncore",
      title: "Let The Silence Speak (Live Cut)",
      favorite: false,
      playCount: 0,
      energyLevel: "HIGH",
      bpmSource: "DETECTED",
      keySource: "DETECTED",
      energySource: "DETECTED",
      songIdentityId: "sid_silence",
      recordingFingerprintId: "rec_live_1",
      identityLayer: "SAME_SONG_DIFFERENT_RECORDING",
      versionType: "LIVE",
      familyRole: "LIVE",
      confidenceTier: "SUGGESTED_MATCH",
      versionConfidence: 0.89,
      versionMatchStatus: "SUGGESTED",
      evolutionStage: "Live Cut",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tracks`).doc("trk_v1").update({
      versionMatchStatus: "CONFIRMED",
      confidenceTier: "AUTOMATIC",
      versionConfidence: 1.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/songIdentities`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/songIdentities`).doc("sid_bob").set({
      userId: BOB_UID,
      universeId: "univ_post_moderncore",
      canonicalTitle: "Hijack",
      createdAt: created,
      updatedAt: created,
    })
  );
});

