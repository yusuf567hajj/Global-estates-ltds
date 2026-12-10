const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_guest_456";
const ADMIN_UID = "admin_yusuf_789";
const ADMIN_EMAIL = "yusufmasoud522@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function buildPropertyPayload(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerId,
    hostName: "Alice Kamau",
    hostRole: "owner",
    title: "Emerald Ridge Penthouse",
    description: "Luxury penthouse overlooking Karura Forest with private terrace.",
    propertyType: "Apartment",
    category: "Rent",
    country: "Kenya",
    city: "Nairobi",
    location: "Westlands, Nairobi",
    address: "14 Peponi Road",
    bedrooms: 3,
    bathrooms: 3,
    guests: 6,
    size: 240.0,
    sizeUnit: "sqm",
    price: 250000.0,
    currency: "KSh",
    amenities: ["WiFi", "Parking", "Security"],
    imageUrls: ["https://example.com/1.jpg"],
    coverImageUrl: "https://example.com/1.jpg",
    status: "published",
    promotionPlan: "none",
    promotionStatus: "none",
    latitude: -1.2647,
    longitude: 36.8019,
    demoListing: false,
    viewsCount: 0,
    enquiriesCount: 0,
    bookingsCount: 0,
    favoritesCount: 0,
    ratingAvg: 0.0,
    reviewCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write properties or users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("properties").where("status", "==", "published").get()
  );
  await assertFails(
    unauthDb.collection("properties").doc("prop_1").set(buildPropertyPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User profile PII isolation & anti-privilege-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Kamau",
      email: "alice@example.com",
      role: "owner",
      country: "Kenya",
      subscriptionPlanId: "free",
      subscriptionStatus: "active",
      preferredLanguage: "English",
      preferredCurrency: "KSh",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's PII profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice cannot set role to admin or inject ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Property CRUD, query alignment, owner isolation, and @DocumentId parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create without "id" field
  await assertSucceeds(
    aliceDb.collection("properties").doc("prop_1").set(buildPropertyPayload(ALICE_UID))
  );

  // Reject property with extra "id" field (CustomClassMapper parity)
  await assertFails(
    aliceDb.collection("properties").doc("prop_2").set({
      id: "prop_2",
      ...buildPropertyPayload(ALICE_UID),
    })
  );

  // Filtered published query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(
    bobDb.collection("properties").where("status", "==", "published").get()
  );
  await assertFails(bobDb.collection("properties").get());

  // Owner query succeeds
  await assertSucceeds(
    aliceDb.collection("properties").where("ownerId", "==", ALICE_UID).get()
  );

  // Bob cannot edit Alice's property
  await assertFails(
    bobDb.collection("properties").doc("prop_1").update({
      title: "Hijacked Property",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can increment viewsCount by 1
  await assertSucceeds(
    bobDb.collection("properties").doc("prop_1").update({
      viewsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can edit her property
  await assertSucceeds(
    aliceDb.collection("properties").doc("prop_1").update({
      price: 265000.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Bookings, availability blocks, and verified reviews enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("properties").doc("prop_vac_1").set(
      buildPropertyPayload(ALICE_UID, { category: "Vacation", propertyType: "Villa", price: 10000.0 })
    )
  );

  // Bob cannot review before booking
  await assertFails(
    bobDb.collection("properties").doc("prop_vac_1").collection("reviews").doc("rev_fake").set({
      propertyId: "prop_vac_1",
      bookingId: "book_missing",
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      ownerId: ALICE_UID,
      rating: 5,
      comment: "Never stayed here!",
      moderationStatus: "approved",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob creates pending booking
  await assertSucceeds(
    bobDb.collection("bookings").doc("book_1").set({
      propertyId: "prop_vac_1",
      propertyTitle: "Emerald Ridge Penthouse",
      propertyCategory: "Vacation",
      propertyCoverImage: "https://example.com/1.jpg",
      guestId: BOB_UID,
      guestName: "Bob",
      guestEmail: "bob@example.com",
      ownerId: ALICE_UID,
      hostName: "Alice Kamau",
      checkInEpoch: 1797000000,
      checkOutEpoch: 1797172800,
      nights: 2,
      guestsCount: 2,
      nightlyPrice: 10000.0,
      serviceFee: 0.0,
      totalAmount: 20000.0,
      currency: "KSh",
      commissionRate: 10.0,
      commissionAmount: 2000.0,
      hostPayout: 18000.0,
      status: "pending",
      paymentStatus: "pending",
      demoBooking: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob creates booked availability block
  await assertSucceeds(
    bobDb.collection("properties").doc("prop_vac_1").collection("availability").doc("blk_1").set({
      propertyId: "prop_vac_1",
      ownerId: ALICE_UID,
      createdBy: BOB_UID,
      startDateEpoch: 1797000000,
      endDateEpoch: 1797172800,
      reason: "booked",
      bookingId: "book_1",
      createdAt: now,
    })
  );

  // Mark booking paid
  await assertSucceeds(
    bobDb.collection("bookings").doc("book_1").update({
      status: "paid",
      paymentStatus: "paid",
      paymentId: "pay_1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Bob can leave a verified review
  await assertSucceeds(
    bobDb.collection("properties").doc("prop_vac_1").collection("reviews").doc("book_1_bob").set({
      propertyId: "prop_vac_1",
      bookingId: "book_1",
      reviewerId: BOB_UID,
      reviewerName: "Bob",
      ownerId: ALICE_UID,
      rating: 5,
      comment: "Incredible stay, spotless villa and warm hospitality!",
      moderationStatus: "approved",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin monetization settings require verified admin email; unverified spoof rejected", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const settingsPayload = {
    commissionPercent: 12.0,
    featuredPrice: 500.0,
    featuredDays: 14,
    featuredActive: true,
    premiumPrice: 1000.0,
    premiumDays: 30,
    premiumActive: true,
    topPlacementPrice: 2500.0,
    topPlacementDays: 30,
    topPlacementActive: true,
    freePrice: 0.0,
    freeListingLimit: 1,
    freeFeaturedLimit: 0,
    basicPrice: 2000.0,
    basicListingLimit: 10,
    basicFeaturedLimit: 1,
    proPrice: 5000.0,
    proListingLimit: 50,
    proFeaturedLimit: 5,
    agencyPrice: 10000.0,
    agencyListingLimit: 200,
    agencyFeaturedLimit: 20,
    currency: "KSh",
    updatedAt: now,
  };

  await assertFails(
    spoofedAdminDb.collection("monetization_settings").doc("global").set(settingsPayload)
  );
  await assertSucceeds(
    realAdminDb.collection("monetization_settings").doc("global").set(settingsPayload)
  );
});
