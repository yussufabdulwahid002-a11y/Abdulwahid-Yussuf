const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";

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

test("Unauthenticated requests are denied across all USHA collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("public_profiles").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("stories").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("live_rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("chats").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(
    unauth.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "@alice",
      authorFollowersCount: 100,
      mediaType: "PHOTO",
      caption: "Hello",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Public profiles and private PII split collection enforce ownership and prevent ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "@alice_creates",
      displayName: "Alice Nova",
      bio: "Visual director",
      followersCount: 1200000,
      followingCount: 45,
      postsCount: 12,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alice@usha.app",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());

  // Bob can query public profiles with visibility == PUBLIC, but unfiltered fails
  await assertSucceeds(bobDb.collection("public_profiles").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("public_profiles").get());

  // Shadow update with ghost field is rejected
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can increment Alice's followersCount by +1 only
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 1200001,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot arbitrarily jump Alice's followersCount or change her bio
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 5000000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Posts, Reels, Likes, and Comments enforce parity, increments, and @DocumentId exclusion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create valid Reel
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Nova",
      authorHandle: "@alice_creates",
      authorFollowersCount: 1200000,
      mediaType: "REEL",
      caption: "Midnight neon vibes in Tokyo",
      assetKey: "post_neon",
      category: "Nightlife",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject payload containing @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_id").set({
      id: "post_bad_id",
      authorId: ALICE_UID,
      authorName: "Alice Nova",
      authorHandle: "@alice_creates",
      authorFollowersCount: 10,
      mediaType: "PHOTO",
      caption: "Bad payload",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Query alignment: visibility == PUBLIC succeeds, unfiltered fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob likes Alice's post and increments likesCount
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      postId: "post_1",
      userId: BOB_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob comments on Alice's post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      authorFollowersCount: 400,
      text: "Amazing shot!",
      postVisibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      commentsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot delete Alice's post or mutate caption
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Stories and Live Rooms enforce ownership and terminal ENDED lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Nova",
      authorHandle: "@alice_creates",
      authorFollowersCount: 1200000,
      caption: "Live from Studio!",
      accentTheme: "ELECTRIC_VIOLET",
      visibility: "PUBLIC",
      expiresAtEpochMs: Date.now() + 86400000,
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("stories").where("visibility", "==", "PUBLIC").get());

  await assertSucceeds(
    aliceDb.collection("live_rooms").doc("room_1").set({
      hostId: ALICE_UID,
      hostName: "Alice Nova",
      hostHandle: "@alice_creates",
      hostFollowersCount: 1200000,
      title: "Midnight Beat Session",
      topic: "Music",
      status: "LIVE",
      viewerCount: 1,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob joins live room (+1 viewer) and sends chat
  await assertSucceeds(
    bobDb.collection("live_rooms").doc("room_1").update({
      viewerCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("live_rooms").doc("room_1").collection("comments").doc("lc_1").set({
      roomId: "room_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderHandle: "@bob",
      text: "Drop the synth!",
      roomVisibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Alice ends the stream; terminal lock blocks further updates
  await assertSucceeds(
    aliceDb.collection("live_rooms").doc("room_1").update({
      status: "ENDED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("live_rooms").doc("room_1").update({
      status: "LIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Chats, Calls, and USHA AI messages isolate members and owners", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").set({
      memberUids: [ALICE_UID, BOB_UID],
      peerTitle: "Bob",
      peerHandle: "@bob",
      lastMessage: "Hey!",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("m_1").set({
      chatId: "chat_ab",
      senderId: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Yo Alice!",
      messageType: "TEXT",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie cannot read Alice & Bob's chat or messages
  await assertFails(charlieDb.collection("chats").doc("chat_ab").get());
  await assertFails(charlieDb.collection("chats").doc("chat_ab").collection("messages").doc("m_1").get());
  await assertFails(charlieDb.collection("chats").doc("chat_ab").collection("messages").get());

  // Call session
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      calleeId: BOB_UID,
      calleeName: "Bob",
      callType: "VIDEO",
      status: "RINGING",
      memberUids: [ALICE_UID, BOB_UID],
      durationSeconds: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(charlieDb.collection("calls").doc("call_1").get());

  // USHA AI messages strictly isolated to owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_messages").doc("ai_1").set({
      userId: ALICE_UID,
      role: "USER",
      text: "Write a viral Reel hook for my Tokyo neon video",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_messages").get());
});
