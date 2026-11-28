const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_123";
const BOB_UID = "bob_student_456";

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

test("Unauthenticated user: cannot read or write budgets, depenses, or charges_fixes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("depenses").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("charges_fixes").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("depenses")
      .doc("dep_1")
      .set({
        userId: ALICE_UID,
        titre: "Café",
        montant: 12,
        categorie: "ALIMENTATION",
        essentiel: true,
        dateDepense: "2026-11-28",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Authenticated owner: valid Kotlin budget create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const budgetRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("budgets")
    .doc("current");

  await assertSucceeds(
    budgetRef.set({
      userId: ALICE_UID,
      moisAnnee: "Novembre 2026",
      montantMensuel: 1800,
      montantEpargne: 300,
      libelleEpargne: "Épargne / Ticket Retour l'Bled",
      plafondQuotidien: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving immutable createdAt & userId
  await assertSucceeds(
    budgetRef.update({
      montantMensuel: 2000,
      plafondQuotidien: 50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    budgetRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/extra field
  await assertFails(
    budgetRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid Kotlin depense create, list query, and delete succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const depRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("depenses");

  await assertSucceeds(
    depRef.doc("dep_1").set({
      userId: ALICE_UID,
      titre: "Café & Msemen Fac",
      montant: 14,
      categorie: "ALIMENTATION",
      essentiel: true,
      dateDepense: "2026-11-28",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(depRef.get());

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    depRef.doc("dep_2").set({
      id: "dep_2",
      userId: ALICE_UID,
      titre: "Extra ID",
      montant: 10,
      categorie: "AUTRE",
      essentiel: true,
      dateDepense: "2026-11-28",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject non-positive montant or invalid date/category
  await assertFails(
    depRef.doc("dep_3").set({
      userId: ALICE_UID,
      titre: "Montant zéro",
      montant: 0,
      categorie: "ALIMENTATION",
      essentiel: true,
      dateDepense: "2026-11-28",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    depRef.doc("dep_4").set({
      userId: ALICE_UID,
      titre: "Bad cat",
      montant: 20,
      categorie: "UNKNOWN",
      essentiel: true,
      dateDepense: "2026-11-28",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    depRef.doc("dep_5").set({
      userId: ALICE_UID,
      titre: "Future",
      montant: 20,
      categorie: "AUTRE",
      essentiel: true,
      dateDepense: "2026-11-28",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(depRef.doc("dep_1").delete());
});

test("Authenticated owner: valid Kotlin charge_fixe create and partial toggles succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const chargeDoc = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("charges_fixes")
    .doc("charge_1");

  await assertSucceeds(
    chargeDoc.set({
      userId: ALICE_UID,
      nom: "Loyer Chambre Coloc",
      montant: 550,
      jourEcheance: 1,
      payee: false,
      alerteActive: true,
      iconType: "LOYER",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    chargeDoc.update({
      payee: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    chargeDoc.update({
      alerteActive: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Out-of-bounds jourEcheance must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("charges_fixes")
      .doc("charge_bad_day")
      .set({
        userId: ALICE_UID,
        nom: "Test",
        montant: 100,
        jourEcheance: 32,
        payee: false,
        alerteActive: true,
        iconType: "AUTRE",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's collections", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("depenses")
      .doc("alice_dep")
      .set({
        userId: ALICE_UID,
        titre: "Alice Café",
        montant: 15,
        categorie: "ALIMENTATION",
        essentiel: true,
        dateDepense: "2026-11-28",
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("depenses").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("depenses")
      .doc("alice_dep")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("depenses")
      .doc("alice_dep")
      .update({ titre: "Hacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("depenses")
      .doc("bob_spoof")
      .set({
        userId: BOB_UID,
        titre: "Spoof",
        montant: 50,
        categorie: "AUTRE",
        essentiel: false,
        dateDepense: "2026-11-28",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});
