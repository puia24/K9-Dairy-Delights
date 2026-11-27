const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_puia";
const OWNER_EMAIL = "puia4mlbb@gmail.com";
const SHOPKEEPER_A_UID = "shop_a_uid";
const SHOPKEEPER_B_UID = "shop_b_uid";
const STAFF_UID = "staff_zuala_uid";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

function ownerDb() {
  return testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
}

function customerDb(uid) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@example.com`,
    email_verified: true,
  }).firestore();
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("store_config").doc("main").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(
    unauthDb.collection("orders").doc("K9-0101-1111").set({
      userId: SHOPKEEPER_A_UID,
      customerType: "WHOLESALE",
      customerName: "Bad Store",
      customerPhone: "9876543210",
      deliveryAddress: "Aizawl",
      items: [{ productId: "sweet_dhoi", name: "Sweet Dhoi", quantity: 10, unitPrice: 18, lineTotal: 180, bulkDiscountApplied: false }],
      subtotal: 180,
      deliveryFee: 0,
      totalAmount: 180,
      paymentMethod: "COD",
      upiRefNumber: "",
      upiConfirmedCheck: false,
      paymentStatus: "COD_PENDING",
      orderStatus: "NEW",
      adminResponseNote: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner can seed products (Sweet Dhoi @ 18) and store_config; customers can read only", async () => {
  const oDb = ownerDb();
  const cDb = customerDb(SHOPKEEPER_A_UID);

  await assertSucceeds(
    oDb.collection("store_config").doc("main").set({
      storeOpen: true,
      bulkThreshold: 20,
      upiId: "apuiifanai187@oksbi",
      whatsappNumber: "919774462943",
      minOrderValue: 0,
      deliveryFee: 0,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    oDb.collection("products").doc("sweet_dhoi").set({
      name: "Sweet Dhoi",
      subtitle: "Perfect Sweet Indulgence",
      retailPrice: 18,
      wholesalePrice: 18,
      bulkDiscountPrice: 17,
      hasBulkDiscount: true,
      inStock: true,
      stockQuantity: 60,
      imageKey: "sweet_dhoi",
      sortOrder: 1,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(cDb.collection("products").get());
  await assertSucceeds(cDb.collection("store_config").doc("main").get());

  // Customer cannot mutate store_config or product prices
  await assertFails(cDb.collection("store_config").doc("main").update({ storeOpen: false, updatedAt: pastDate() }));
  await assertFails(cDb.collection("products").doc("sweet_dhoi").update({ wholesalePrice: 1, updatedAt: pastDate() }));
});

test("Shopkeeper profiles are strictly isolated per UID", async () => {
  const shopA = customerDb(SHOPKEEPER_A_UID);
  const shopB = customerDb(SHOPKEEPER_B_UID);

  await assertSucceeds(
    shopA.collection("shopkeepers").doc(SHOPKEEPER_A_UID).set({
      userId: SHOPKEEPER_A_UID,
      phoneNumber: "9774412345",
      shopName: "Zoram Store",
      contactName: "Liana",
      deliveryAddress: "Chanmari",
      locality: "Aizawl",
      createdAt: pastDate(10000),
      updatedAt: pastDate(5000),
    })
  );

  await assertSucceeds(shopA.collection("shopkeepers").doc(SHOPKEEPER_A_UID).get());
  await assertFails(shopB.collection("shopkeepers").doc(SHOPKEEPER_A_UID).get());
  await assertFails(shopB.collection("shopkeepers").get());
  await assertFails(
    shopB.collection("shopkeepers").doc(SHOPKEEPER_A_UID).set({
      userId: SHOPKEEPER_B_UID,
      phoneNumber: "9774499999",
      shopName: "Spoof",
      contactName: "",
      deliveryAddress: "Nowhere",
      locality: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Shopkeeper can place order, decrement stock, and read only own orders; unfiltered list fails", async () => {
  const oDb = ownerDb();
  const shopA = customerDb(SHOPKEEPER_A_UID);
  const shopB = customerDb(SHOPKEEPER_B_UID);

  await assertSucceeds(
    oDb.collection("products").doc("sweet_dhoi").set({
      name: "Sweet Dhoi",
      subtitle: "Perfect Sweet Indulgence",
      retailPrice: 18,
      wholesalePrice: 18,
      bulkDiscountPrice: 17,
      hasBulkDiscount: true,
      inStock: true,
      stockQuantity: 60,
      imageKey: "sweet_dhoi",
      sortOrder: 1,
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    shopA.collection("orders").doc("K9-2611-1001").set({
      userId: SHOPKEEPER_A_UID,
      customerType: "WHOLESALE",
      customerName: "Zoram Store",
      customerPhone: "9774412345",
      deliveryAddress: "Chanmari, Aizawl",
      items: [
        {
          productId: "sweet_dhoi",
          name: "Sweet Dhoi",
          quantity: 10,
          unitPrice: 18,
          lineTotal: 180,
          bulkDiscountApplied: false,
        },
      ],
      subtotal: 180,
      deliveryFee: 0,
      totalAmount: 180,
      paymentMethod: "UPI",
      upiRefNumber: "UPI999888",
      upiConfirmedCheck: true,
      paymentStatus: "UPI_VERIFY",
      orderStatus: "NEW",
      adminResponseNote: "",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Stock decrement allowed
  await assertSucceeds(
    shopA.collection("products").doc("sweet_dhoi").update({
      stockQuantity: 50,
      inStock: true,
      updatedAt: pastDate(2000),
    })
  );

  // Stock increment by customer rejected
  await assertFails(
    shopA.collection("products").doc("sweet_dhoi").update({
      stockQuantity: 100,
      inStock: true,
      updatedAt: pastDate(1000),
    })
  );

  // Filtered query succeeds for owner of order; unfiltered rejected for customers
  await assertSucceeds(shopA.collection("orders").where("userId", "==", SHOPKEEPER_A_UID).get());
  await assertFails(shopA.collection("orders").get());
  await assertFails(shopB.collection("orders").doc("K9-2611-1001").get());
  await assertFails(shopB.collection("orders").where("userId", "==", SHOPKEEPER_A_UID).get());

  // Customer cannot self-verify paymentStatus or orderStatus
  await assertFails(
    shopA.collection("orders").doc("K9-2611-1001").update({
      paymentStatus: "PAID_UPI",
      updatedAt: pastDate(1000),
    })
  );
});

test("Team invite & role claim enables added Staff to view/respond/collect COD, while blocking privilege escalation", async () => {
  const oDb = ownerDb();
  const staffDb = customerDb(STAFF_UID);
  const attackerDb = customerDb(SHOPKEEPER_B_UID);
  const accessKey = "hash_9436102233_2233";

  // Owner adds staff roster & invite
  await assertSucceeds(
    oDb.collection("staff_members").doc("staff_zuala").set({
      name: "Delivery Zuala",
      phoneNumber: "9436102233",
      pin: "2233",
      role: "STAFF",
      inviteHash: accessKey,
      pinInviteHash: "hash_pin_2233",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    oDb.collection("team_invites").doc(accessKey).set({
      memberId: "staff_zuala",
      name: "Delivery Zuala",
      phoneNumber: "9436102233",
      role: "STAFF",
      active: true,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Cannot list team_invites or spoof OWNER role
  await assertFails(attackerDb.collection("team_invites").get());
  await assertFails(
    attackerDb.collection("team_access").doc(SHOPKEEPER_B_UID).set({
      userId: SHOPKEEPER_B_UID,
      memberId: "staff_zuala",
      accessKey: accessKey,
      name: "Hacker",
      role: "OWNER",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Staff claims valid STAFF role using exact invite key
  await assertSucceeds(
    staffDb.collection("team_access").doc(STAFF_UID).set({
      userId: STAFF_UID,
      memberId: "staff_zuala",
      accessKey: accessKey,
      name: "Delivery Zuala",
      role: "STAFF",
      active: true,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Seed a COD order from Shopkeeper A
  const shopA = customerDb(SHOPKEEPER_A_UID);
  await assertSucceeds(
    shopA.collection("orders").doc("K9-2611-2002").set({
      userId: SHOPKEEPER_A_UID,
      customerType: "WHOLESALE",
      customerName: "Zoram Store",
      customerPhone: "9774412345",
      deliveryAddress: "Chanmari, Aizawl",
      items: [{ productId: "plain_dhoi", name: "Plain Dhoi", quantity: 20, unitPrice: 17, lineTotal: 340, bulkDiscountApplied: true }],
      subtotal: 340,
      deliveryFee: 0,
      totalAmount: 340,
      paymentMethod: "COD",
      upiRefNumber: "",
      upiConfirmedCheck: false,
      paymentStatus: "COD_PENDING",
      orderStatus: "NEW",
      adminResponseNote: "",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Staff can list orders, respond with delivery ETA, and mark COD_PENDING -> PAID_CASH
  await assertSucceeds(staffDb.collection("orders").get());
  await assertSucceeds(
    staffDb.collection("orders").doc("K9-2611-2002").update({
      orderStatus: "ACCEPTED",
      adminResponseNote: "On the way",
      estimatedDelivery: "In 1 hr (by 10:30 AM)",
      respondedBy: "Delivery Zuala (Staff / Delivery)",
      respondedAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    staffDb.collection("orders").doc("K9-2611-2002").update({
      paymentStatus: "PAID_CASH",
      confirmedBy: "Delivery Zuala (Staff / Delivery)",
      confirmedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Staff CANNOT delete orders, modify store_config, or read staff_members
  await assertFails(staffDb.collection("orders").doc("K9-2611-2002").delete());
  await assertFails(staffDb.collection("store_config").doc("main").update({ storeOpen: false, updatedAt: pastDate() }));
  await assertFails(staffDb.collection("staff_members").get());
});

test("Customer phones cannot claim PIN-only admin invites or escalate via team_invites", async () => {
  const oDb = ownerDb();
  const customerPhoneUid = "cust_phone_uid";
  const customerPhoneDb = customerDb(customerPhoneUid);
  const pinOnlyKey = "pin_only_1111";
  const mobilePinKey = "hash_9436109999_4455";
  const restrictedKey = "hash_9436108888_7788";

  // Customer registers their shop profile
  await assertSucceeds(
    customerPhoneDb.collection("shopkeepers").doc(customerPhoneUid).set({
      userId: customerPhoneUid,
      phoneNumber: "9876500001",
      shopName: "Customer Shop",
      contactName: "Customer",
      deliveryAddress: "Bazar",
      locality: "Aizawl",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Even if a legacy PIN-only invite exists, a customer phone CANNOT claim it
  await assertSucceeds(
    oDb.collection("team_invites").doc(pinOnlyKey).set({
      memberId: "owner_default",
      name: "Owner",
      phoneNumber: "",
      allowedEmail: "",
      role: "OWNER",
      active: true,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );
  await assertFails(
    customerPhoneDb.collection("team_access").doc(customerPhoneUid).set({
      userId: customerPhoneUid,
      memberId: "owner_default",
      accessKey: pinOnlyKey,
      name: "Owner",
      role: "OWNER",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Even a non-customer phone CANNOT claim a PIN-only invite (no phoneNumber and no allowedEmail)
  const freshUserUid = "fresh_random_uid";
  const freshUserDb = customerDb(freshUserUid);
  await assertFails(
    freshUserDb.collection("team_access").doc(freshUserUid).set({
      userId: freshUserUid,
      memberId: "owner_default",
      accessKey: pinOnlyKey,
      name: "Owner",
      role: "OWNER",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // A registered customer phone CANNOT claim a phone+PIN invite that does not authorize their email
  await assertSucceeds(
    oDb.collection("team_invites").doc(mobilePinKey).set({
      memberId: "staff_new",
      name: "Driver",
      phoneNumber: "9436109999",
      allowedEmail: "",
      role: "STAFF",
      active: true,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );
  await assertFails(
    customerPhoneDb.collection("team_access").doc(customerPhoneUid).set({
      userId: customerPhoneUid,
      memberId: "staff_new",
      accessKey: mobilePinKey,
      name: "Driver",
      role: "STAFF",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // An email-restricted invite blocks everyone except the authorized Google email
  await assertSucceeds(
    oDb.collection("team_invites").doc(restrictedKey).set({
      memberId: "co_owner_1",
      name: "Co-Owner",
      phoneNumber: "9436108888",
      allowedEmail: "coowner@example.com",
      role: "OWNER",
      active: true,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );
  await assertFails(
    freshUserDb.collection("team_access").doc(freshUserUid).set({
      userId: freshUserUid,
      memberId: "co_owner_1",
      accessKey: restrictedKey,
      name: "Co-Owner",
      role: "OWNER",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  const coOwnerDb = testEnv.authenticatedContext("co_owner_uid", {
    email: "CoOwner@example.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    coOwnerDb.collection("team_access").doc("co_owner_uid").set({
      userId: "co_owner_uid",
      memberId: "co_owner_1",
      accessKey: restrictedKey,
      name: "Co-Owner",
      role: "OWNER",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Shopkeeper can cancel own NEW/ACCEPTED unpaid order, but cannot cancel others' or dispatched/paid orders", async () => {
  const oDb = ownerDb();
  const aDb = customerDb(SHOPKEEPER_A_UID);
  const bDb = customerDb(SHOPKEEPER_B_UID);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("orders").doc("K9-2711-0001").set({
      userId: SHOPKEEPER_A_UID,
      customerType: "WHOLESALE",
      customerName: "Shop A",
      customerPhone: "9876543210",
      deliveryAddress: "Republic Venglai",
      items: [{ productId: "sweet_dhoi", name: "Sweet Dhoi", quantity: 10, unitPrice: 18, lineTotal: 180, bulkDiscountApplied: false }],
      subtotal: 180,
      deliveryFee: 0,
      totalAmount: 180,
      paymentMethod: "COD",
      upiRefNumber: "",
      upiConfirmedCheck: false,
      paymentStatus: "COD_PENDING",
      orderStatus: "NEW",
      adminResponseNote: "",
      createdAt: pastDate(20000),
      updatedAt: pastDate(20000),
    });
    await db.collection("orders").doc("K9-2711-0002").set({
      userId: SHOPKEEPER_A_UID,
      customerType: "WHOLESALE",
      customerName: "Shop A",
      customerPhone: "9876543210",
      deliveryAddress: "Republic Venglai",
      items: [{ productId: "sweet_dhoi", name: "Sweet Dhoi", quantity: 5, unitPrice: 18, lineTotal: 90, bulkDiscountApplied: false }],
      subtotal: 90,
      deliveryFee: 0,
      totalAmount: 90,
      paymentMethod: "UPI",
      upiRefNumber: "412345678901",
      upiConfirmedCheck: true,
      paymentStatus: "UPI_VERIFY",
      orderStatus: "ACCEPTED",
      estimatedDelivery: "In 1 hr",
      adminResponseNote: "Accepted",
      createdAt: pastDate(20000),
      updatedAt: pastDate(20000),
    });
    await db.collection("orders").doc("K9-2711-0003").set({
      userId: SHOPKEEPER_A_UID,
      customerType: "WHOLESALE",
      customerName: "Shop A",
      customerPhone: "9876543210",
      deliveryAddress: "Republic Venglai",
      items: [{ productId: "sweet_dhoi", name: "Sweet Dhoi", quantity: 5, unitPrice: 18, lineTotal: 90, bulkDiscountApplied: false }],
      subtotal: 90,
      deliveryFee: 0,
      totalAmount: 90,
      paymentMethod: "COD",
      upiRefNumber: "",
      upiConfirmedCheck: false,
      paymentStatus: "COD_PENDING",
      orderStatus: "OUT_FOR_DELIVERY",
      adminResponseNote: "",
      createdAt: pastDate(20000),
      updatedAt: pastDate(20000),
    });
    await db.collection("orders").doc("K9-2711-0004").set({
      userId: SHOPKEEPER_A_UID,
      customerType: "WHOLESALE",
      customerName: "Shop A",
      customerPhone: "9876543210",
      deliveryAddress: "Republic Venglai",
      items: [{ productId: "sweet_dhoi", name: "Sweet Dhoi", quantity: 5, unitPrice: 18, lineTotal: 90, bulkDiscountApplied: false }],
      subtotal: 90,
      deliveryFee: 0,
      totalAmount: 90,
      paymentMethod: "UPI",
      upiRefNumber: "412345678901",
      upiConfirmedCheck: true,
      paymentStatus: "PAID_UPI",
      orderStatus: "ACCEPTED",
      adminResponseNote: "",
      createdAt: pastDate(20000),
      updatedAt: pastDate(20000),
    });
  });

  // Shopkeeper B cannot cancel Shopkeeper A's order
  await assertFails(
    bDb.collection("orders").doc("K9-2711-0001").update({
      orderStatus: "CANCELLED",
      adminResponseNote: "Cancelled by customer",
      estimatedDelivery: "",
      respondedBy: "Customer",
      respondedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Shopkeeper A cannot tamper with totalAmount or stockRestored when cancelling
  await assertFails(
    aDb.collection("orders").doc("K9-2711-0001").update({
      orderStatus: "CANCELLED",
      totalAmount: 0,
      adminResponseNote: "Cancelled by customer",
      estimatedDelivery: "",
      respondedBy: "Customer",
      respondedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aDb.collection("orders").doc("K9-2711-0001").update({
      orderStatus: "CANCELLED",
      stockRestored: true,
      adminResponseNote: "Cancelled by customer",
      estimatedDelivery: "",
      respondedBy: "Customer",
      respondedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Shopkeeper A CANNOT cancel OUT_FOR_DELIVERY or already PAID_UPI order
  await assertFails(
    aDb.collection("orders").doc("K9-2711-0003").update({
      orderStatus: "CANCELLED",
      adminResponseNote: "Cancelled by customer",
      estimatedDelivery: "",
      respondedBy: "Customer",
      respondedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aDb.collection("orders").doc("K9-2711-0004").update({
      orderStatus: "CANCELLED",
      adminResponseNote: "Cancelled by customer",
      estimatedDelivery: "",
      respondedBy: "Customer",
      respondedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Shopkeeper A CAN cancel own NEW and ACCEPTED (unpaid) orders
  await assertSucceeds(
    aDb.collection("orders").doc("K9-2711-0001").update({
      orderStatus: "CANCELLED",
      adminResponseNote: "Cancelled by customer: Ordered by mistake",
      estimatedDelivery: "",
      respondedBy: "Customer",
      respondedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    aDb.collection("orders").doc("K9-2711-0002").update({
      orderStatus: "CANCELLED",
      adminResponseNote: "Cancelled by customer",
      estimatedDelivery: "",
      respondedBy: "Customer",
      respondedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Owner CAN mark stockRestored on cancelled order
  await assertSucceeds(
    oDb.collection("orders").doc("K9-2711-0001").update({
      stockRestored: true,
      updatedAt: pastDate(),
    })
  );
});

