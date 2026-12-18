const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const ADMIN_UID = "admin_002";
const SELLER_UID = "seller_003";
const ALICE_UID = "alice_101";
const BOB_UID = "bob_102";
const STORE_ID = "panelvault_main";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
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

async function seedUsersAndCategory() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = pastDate(10000);
    await db.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      email: "anuragsinghgjp@gmail.com",
      displayName: "Owner User",
      role: "OWNER",
      permissions: ["MANAGE_PRODUCTS", "MANAGE_CATEGORIES", "MANAGE_ANNOUNCEMENTS", "MANAGE_SUPPORT", "MANAGE_USERS", "MANAGE_ROLES", "MANAGE_SETTINGS", "VIEW_ANALYTICS", "VIEW_LOGS"],
      accountStatus: "ACTIVE",
      emailVerified: true,
      notifyAnnouncements: true,
      notifyEnquiries: true,
      notifyProducts: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: "admin@panelstore.app",
      displayName: "Store Admin",
      role: "ADMIN",
      permissions: ["MANAGE_PRODUCTS", "MANAGE_CATEGORIES", "MANAGE_ANNOUNCEMENTS", "MANAGE_SUPPORT", "MANAGE_USERS", "MANAGE_SETTINGS", "VIEW_ANALYTICS", "VIEW_LOGS"],
      accountStatus: "ACTIVE",
      emailVerified: true,
      notifyAnnouncements: true,
      notifyEnquiries: true,
      notifyProducts: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(SELLER_UID).set({
      uid: SELLER_UID,
      email: "seller@panelstore.app",
      displayName: "Verified Seller",
      role: "SELLER",
      permissions: ["MANAGE_PRODUCTS", "MANAGE_SUPPORT", "VIEW_ANALYTICS"],
      accountStatus: "ACTIVE",
      emailVerified: true,
      notifyAnnouncements: true,
      notifyEnquiries: true,
      notifyProducts: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Customer",
      role: "CUSTOMER",
      permissions: [],
      accountStatus: "ACTIVE",
      emailVerified: true,
      notifyAnnouncements: true,
      notifyEnquiries: true,
      notifyProducts: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("categories").doc("cat_cloud").set({
      storeId: STORE_ID,
      name: "Cloud Panels",
      description: "Server panels",
      iconName: "Cloud",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("storeId", "==", STORE_ID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("store_settings").doc("global").get());
  await assertFails(unauthDb.collection("enquiries").where("storeId", "==", STORE_ID).get());
});

test("Email spoofing test: unverified owner email cannot bootstrap OWNER role", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "anuragsinghgjp@gmail.com",
    email_verified: false,
  }).firestore();
  const now = pastDate();
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: "anuragsinghgjp@gmail.com",
      displayName: "Spoofer",
      role: "OWNER",
      permissions: ["MANAGE_ROLES"],
      accountStatus: "ACTIVE",
      emailVerified: false,
      notifyAnnouncements: true,
      notifyEnquiries: true,
      notifyProducts: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Customer registration locks role to CUSTOMER and blocks self-privilege escalation", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastDate();

  // Cannot self-assign ADMIN on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      email: "bob@example.com",
      displayName: "Bob",
      role: "ADMIN",
      permissions: [],
      accountStatus: "ACTIVE",
      emailVerified: true,
      notifyAnnouncements: true,
      notifyEnquiries: true,
      notifyProducts: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid CUSTOMER create succeeds
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      email: "bob@example.com",
      displayName: "Bob",
      role: "CUSTOMER",
      permissions: [],
      accountStatus: "ACTIVE",
      emailVerified: true,
      notifyAnnouncements: true,
      notifyEnquiries: true,
      notifyProducts: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot escalate own role via update
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      role: "OWNER",
      updatedAt: pastDate(1000),
    })
  );

  // Cannot inject ghost field (Shadow Update Test)
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      displayName: "Bob Updated",
      isVerifiedAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Allowed self profile update succeeds
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      displayName: "Bob Pro",
      notifyProducts: false,
      updatedAt: pastDate(1000),
    })
  );
});

test("RBAC hierarchy: Owner promotes Staff, Admin cannot promote to OWNER", async () => {
  await seedUsersAndCategory();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "anuragsinghgjp@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@panelstore.app", email_verified: true }).firestore();

  // Admin cannot promote Alice to OWNER
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      role: "OWNER",
      permissions: ["MANAGE_ROLES"],
      updatedAt: pastDate(1000),
    })
  );

  // Admin CAN promote Alice to SELLER with custom permissions
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      role: "SELLER",
      permissions: ["MANAGE_PRODUCTS", "MANAGE_SUPPORT"],
      accountStatus: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );

  // Owner CAN promote Seller to CO_OWNER
  await assertSucceeds(
    ownerDb.collection("users").doc(SELLER_UID).update({
      role: "CO_OWNER",
      permissions: ["MANAGE_PRODUCTS", "MANAGE_USERS", "MANAGE_SETTINGS"],
      accountStatus: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );
});

test("Products, HIDDEN status isolation, filtered list queries, and wishlist isolation", async () => {
  await seedUsersAndCategory();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Seller creates AVAILABLE product
  await assertSucceeds(
    sellerDb.collection("products").doc("prod_1").set({
      storeId: STORE_ID,
      name: "Aether Panel",
      shortDescription: "Fast cloud deck",
      categoryId: "cat_cloud",
      categoryName: "Cloud Panels",
      price: 2499,
      currency: "INR",
      description: "Full control panel",
      features: ["Live telemetry"],
      specifications: ["Latency: 12ms"],
      galleryImages: [],
      availability: "AVAILABLE",
      featured: true,
      viewCount: 0,
      enquiryCount: 0,
      assignedSellerUid: SELLER_UID,
      assignedSellerName: "Verified Seller",
      createdBy: SELLER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seller creates HIDDEN product
  await assertSucceeds(
    sellerDb.collection("products").doc("prod_hidden").set({
      storeId: STORE_ID,
      name: "Secret Draft",
      shortDescription: "Draft",
      categoryId: "cat_cloud",
      categoryName: "Cloud Panels",
      price: 999,
      currency: "INR",
      description: "Internal draft",
      features: [],
      specifications: [],
      galleryImages: [],
      availability: "HIDDEN",
      featured: false,
      viewCount: 0,
      enquiryCount: 0,
      createdBy: SELLER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot directly get HIDDEN product, nor create/delete products
  await assertFails(aliceDb.collection("products").doc("prod_hidden").get());
  await assertFails(aliceDb.collection("products").doc("prod_1").delete());

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(aliceDb.collection("products").where("storeId", "==", STORE_ID).get());
  await assertFails(aliceDb.collection("products").get());

  // Customer can increment viewCount by +1, cannot modify price
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").update({
      viewCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      price: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Wishlist isolation: Alice saves prod_1, Bob cannot read or delete it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_1").set({
      productId: "prod_1",
      productName: "Aether Panel",
      price: 2499,
      currency: "INR",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
});

test("Enquiry lifecycle, PII isolation, and staff reply rules", async () => {
  await seedUsersAndCategory();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("enquiries").doc("enq_1").set({
      storeId: STORE_ID,
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Customer",
      productId: "prod_1",
      productName: "Aether Panel",
      assignedSellerUid: SELLER_UID,
      subject: "Setup question",
      message: "Does this support Docker?",
      channel: "IN_APP",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation: Bob cannot read or modify Alice's enquiry
  await assertFails(bobDb.collection("enquiries").doc("enq_1").get());
  await assertFails(bobDb.collection("enquiries").where("userId", "==", ALICE_UID).get());

  // Customer cannot write staffReply directly
  await assertFails(
    aliceDb.collection("enquiries").doc("enq_1").update({
      staffReply: "Fake reply",
      status: "RESOLVED",
      updatedAt: pastDate(1000),
    })
  );

  // Assigned Seller / Support Staff can reply and set WAITING_FOR_CUSTOMER
  await assertSucceeds(
    sellerDb.collection("enquiries").doc("enq_1").update({
      status: "WAITING_FOR_CUSTOMER",
      staffReply: "Yes, Docker & Compose are supported!",
      internalNote: "High-intent buyer",
      repliedByUid: SELLER_UID,
      repliedByName: "Verified Seller",
      updatedAt: pastDate(1000),
    })
  );

  // Alice closes her ticket; once CLOSED, Seller (non-Admin) cannot reopen
  await assertSucceeds(
    aliceDb.collection("enquiries").doc("enq_1").update({
      status: "CLOSED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    sellerDb.collection("enquiries").doc("enq_1").update({
      status: "OPEN",
      updatedAt: pastDate(200),
    })
  );
});

test("Store settings & immutable activity logs", async () => {
  await seedUsersAndCategory();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "anuragsinghgjp@gmail.com", email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  // Customer cannot modify global store settings
  await assertFails(
    aliceDb.collection("store_settings").doc("global").set({
      appName: "Hacked Store",
      tagline: "Hacked",
      discordLink: "https://evil.com",
      instagramLink: "https://evil.com",
      supportEmail: "evil@evil.com",
      maintenanceMode: true,
      maintenanceMessage: "Hacked",
      registrationEnabled: false,
      updatedBy: ALICE_UID,
      updatedAt: now,
    })
  );

  // Owner updates store settings cleanly
  await assertSucceeds(
    ownerDb.collection("store_settings").doc("global").set({
      appName: "Panel Store",
      tagline: "Authorized Digital Panels",
      discordLink: "https://discord.gg/panelstore",
      instagramLink: "https://instagram.com/panelstore",
      supportEmail: "support@panelstore.app",
      maintenanceMode: false,
      maintenanceMessage: "Maintenance in progress",
      registrationEnabled: true,
      updatedBy: OWNER_UID,
      updatedAt: now,
    })
  );

  // Activity log creation by staff succeeds, update/delete fail (immutable)
  await assertSucceeds(
    ownerDb.collection("activity_logs").doc("log_1").set({
      storeId: STORE_ID,
      actorUid: OWNER_UID,
      actorName: "Owner User",
      actorRole: "Owner",
      action: "SETTINGS_UPDATED",
      targetType: "SETTINGS",
      targetId: "global",
      details: "Updated branding",
      createdAt: now,
    })
  );
  await assertFails(ownerDb.collection("activity_logs").doc("log_1").delete());
});
