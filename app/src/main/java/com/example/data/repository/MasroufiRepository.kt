package com.example.data.repository

import android.content.Context
import com.example.config.FirebaseConfig
import com.example.data.demo.DemoDataProvider
import com.example.data.model.BudgetMensuel
import com.example.data.model.CategorieDepense
import com.example.data.model.ChargeFixe
import com.example.data.model.ChargeFixeIcon
import com.example.data.model.Depense
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MasroufiRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) : MasroufiStorageService {
  constructor(context: Context) : this(FirebaseConfig.getFirestore(context))

  private fun requireUserId(expectedUserId: String? = null): String {
    val uid =
      auth.currentUser?.uid
        ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    if (expectedUserId != null) {
      check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
    }
    return uid
  }

  override fun observeBudget(userId: String): Flow<BudgetMensuel?> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/budgets/$BUDGET_DOC_ID"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("budgets")
        .document(BUDGET_DOC_ID)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              BudgetMensuel::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  override fun observeDepenses(userId: String): Flow<List<Depense>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/depenses"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("depenses")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              Depense::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedWith(
              compareByDescending<Depense> { it.dateDepense }
                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  override fun observeChargesFixes(userId: String): Flow<List<ChargeFixe>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/charges_fixes"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("charges_fixes")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              ChargeFixe::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedBy { it.jourEcheance }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  override suspend fun saveBudget(
    userId: String,
    moisAnnee: String,
    montantMensuel: Double,
    montantEpargne: Double,
    libelleEpargne: String,
    plafondQuotidien: Double,
  ): Result<Unit> {
    var docPath = "users/$userId/budgets/$BUDGET_DOC_ID"
    return try {
      val uid = requireUserId(userId)
      val cleanMonth = moisAnnee.trim().ifEmpty { DateUtils.currentMonthYearLabel() }.take(50)
      val cleanSavingsLabel =
        libelleEpargne.trim().ifEmpty { "Épargne / Ticket Retour l'Bled" }.take(100)
      val safeMensuel = montantMensuel.coerceIn(0.0, 1_000_000.0)
      val safeEpargne = montantEpargne.coerceIn(0.0, 1_000_000.0)
      val safePlafond = plafondQuotidien.coerceIn(0.0, 100_000.0)

      val docRef =
        db.collection("users").document(uid).collection("budgets").document(BUDGET_DOC_ID)
      docPath = docRef.path
      val existingSnap = docRef.get().await()

      if (existingSnap.exists()) {
        docRef
          .update(
            mapOf(
              "moisAnnee" to cleanMonth,
              "montantMensuel" to safeMensuel,
              "montantEpargne" to safeEpargne,
              "libelleEpargne" to cleanSavingsLabel,
              "plafondQuotidien" to safePlafond,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "moisAnnee" to cleanMonth,
              "montantMensuel" to safeMensuel,
              "montantEpargne" to safeEpargne,
              "libelleEpargne" to cleanSavingsLabel,
              "plafondQuotidien" to safePlafond,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun addDepense(
    userId: String,
    titre: String,
    montant: Double,
    categorie: CategorieDepense,
    essentiel: Boolean,
    dateDepense: String,
  ): Result<Unit> {
    var docPath = "users/$userId/depenses"
    return try {
      val uid = requireUserId(userId)
      val cleanTitle = titre.trim().take(120)
      require(cleanTitle.isNotEmpty()) { "Le titre est obligatoire." }
      require(montant > 0.0 && montant <= 1_000_000.0) { "Montant invalide." }
      require(DATE_REGEX.matches(dateDepense)) { "Date invalide." }

      val docRef = db.collection("users").document(uid).collection("depenses").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "titre" to cleanTitle,
            "montant" to montant,
            "categorie" to categorie.name,
            "essentiel" to essentiel,
            "dateDepense" to dateDepense,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun deleteDepense(userId: String, depenseId: String): Result<Unit> {
    var docPath = "users/$userId/depenses/$depenseId"
    return try {
      val uid = requireUserId(userId)
      require(depenseId.isNotBlank()) { "Identifiant de dépense invalide." }
      val docRef =
        db.collection("users").document(uid).collection("depenses").document(depenseId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun addChargeFixe(
    userId: String,
    nom: String,
    montant: Double,
    jourEcheance: Int,
    alerteActive: Boolean,
    iconType: ChargeFixeIcon,
  ): Result<Unit> {
    var docPath = "users/$userId/charges_fixes"
    return try {
      val uid = requireUserId(userId)
      val cleanNom = nom.trim().take(120)
      require(cleanNom.isNotEmpty()) { "Le nom de la charge est obligatoire." }
      require(montant > 0.0 && montant <= 1_000_000.0) { "Montant invalide." }
      val safeJour = jourEcheance.coerceIn(1, 31).toLong()

      val docRef = db.collection("users").document(uid).collection("charges_fixes").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "nom" to cleanNom,
            "montant" to montant,
            "jourEcheance" to safeJour,
            "payee" to false,
            "alerteActive" to alerteActive,
            "iconType" to iconType.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun toggleChargePayee(userId: String, charge: ChargeFixe): Result<Unit> {
    var docPath = "users/$userId/charges_fixes/${charge.id}"
    return try {
      val uid = requireUserId(userId)
      require(charge.id.isNotBlank()) { "Charge ID manquant." }
      val docRef =
        db.collection("users").document(uid).collection("charges_fixes").document(charge.id)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "payee" to !charge.payee,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun toggleChargeAlerte(userId: String, charge: ChargeFixe): Result<Unit> {
    var docPath = "users/$userId/charges_fixes/${charge.id}"
    return try {
      val uid = requireUserId(userId)
      require(charge.id.isNotBlank()) { "Charge ID manquant." }
      val docRef =
        db.collection("users").document(uid).collection("charges_fixes").document(charge.id)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "alerteActive" to !charge.alerteActive,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun deleteChargeFixe(userId: String, chargeId: String): Result<Unit> {
    var docPath = "users/$userId/charges_fixes/$chargeId"
    return try {
      val uid = requireUserId(userId)
      require(chargeId.isNotBlank()) { "Charge ID manquant." }
      val docRef =
        db.collection("users").document(uid).collection("charges_fixes").document(chargeId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  override suspend fun loadDemoData(userId: String): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      val userDoc = db.collection("users").document(uid)
      val demo = DemoDataProvider.createRealisticDemo(uid)

      val existingDepenses = userDoc.collection("depenses").get().await()
      val existingCharges = userDoc.collection("charges_fixes").get().await()
      val budgetRef = userDoc.collection("budgets").document(BUDGET_DOC_ID)
      val budgetExists = budgetRef.get().await().exists()

      val batch = db.batch()
      existingDepenses.documents.forEach { batch.delete(it.reference) }
      existingCharges.documents.forEach { batch.delete(it.reference) }

      if (budgetExists) {
        batch.update(
          budgetRef,
          mapOf(
            "moisAnnee" to demo.budget.moisAnnee,
            "montantMensuel" to demo.budget.montantMensuel,
            "montantEpargne" to demo.budget.montantEpargne,
            "libelleEpargne" to demo.budget.libelleEpargne,
            "plafondQuotidien" to demo.budget.plafondQuotidien,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        batch.set(
          budgetRef,
          mapOf(
            "userId" to uid,
            "moisAnnee" to demo.budget.moisAnnee,
            "montantMensuel" to demo.budget.montantMensuel,
            "montantEpargne" to demo.budget.montantEpargne,
            "libelleEpargne" to demo.budget.libelleEpargne,
            "plafondQuotidien" to demo.budget.plafondQuotidien,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      demo.charges.forEach { charge ->
        val ref = userDoc.collection("charges_fixes").document()
        batch.set(
          ref,
          mapOf(
            "userId" to uid,
            "nom" to charge.nom,
            "montant" to charge.montant,
            "jourEcheance" to charge.jourEcheance,
            "payee" to charge.payee,
            "alerteActive" to charge.alerteActive,
            "iconType" to charge.iconType,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      demo.depenses.forEach { dep ->
        val ref = userDoc.collection("depenses").document()
        batch.set(
          ref,
          mapOf(
            "userId" to uid,
            "titre" to dep.titre,
            "montant" to dep.montant,
            "categorie" to dep.categorie,
            "essentiel" to dep.essentiel,
            "dateDepense" to dep.dateDepense,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  override suspend fun resetToBlank(userId: String): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      val userDoc = db.collection("users").document(uid)
      val empty = DemoDataProvider.emptyBudget(uid)

      val existingDepenses = userDoc.collection("depenses").get().await()
      val existingCharges = userDoc.collection("charges_fixes").get().await()
      val budgetRef = userDoc.collection("budgets").document(BUDGET_DOC_ID)
      val budgetExists = budgetRef.get().await().exists()

      val batch = db.batch()
      existingDepenses.documents.forEach { batch.delete(it.reference) }
      existingCharges.documents.forEach { batch.delete(it.reference) }

      if (budgetExists) {
        batch.update(
          budgetRef,
          mapOf(
            "moisAnnee" to empty.moisAnnee,
            "montantMensuel" to empty.montantMensuel,
            "montantEpargne" to empty.montantEpargne,
            "libelleEpargne" to empty.libelleEpargne,
            "plafondQuotidien" to empty.plafondQuotidien,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        batch.set(
          budgetRef,
          mapOf(
            "userId" to uid,
            "moisAnnee" to empty.moisAnnee,
            "montantMensuel" to empty.montantMensuel,
            "montantEpargne" to empty.montantEpargne,
            "libelleEpargne" to empty.libelleEpargne,
            "plafondQuotidien" to empty.plafondQuotidien,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  companion object {
    const val BUDGET_DOC_ID = "current"
    private val DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
  }
}
