package com.example.data

import android.content.Context
import com.example.R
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

class TemplateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync templates.")

    private fun templatesCollection(userId: String) =
        db.collection("users").document(userId).collection("templates")

    fun observeTemplates(userId: String): Flow<List<SvgTemplate>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/templates"
        emitAll(
            templatesCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SvgTemplate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<SvgTemplate> { it.favorite }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createTemplate(
        title: String,
        category: TemplateCategory,
        svgCode: String,
        defaultBgHex: String,
        favorite: Boolean = false,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates"
        return try {
            val uid = requireUserId()
            val trimmedTitle = title.trim()
            val trimmedSvg = svgCode.trim()
            val normalizedBg = if (BackdropPalette.isValidHex(defaultBgHex)) defaultBgHex else BackdropPalette.TRANSPARENT

            require(trimmedTitle.length in 1..MAX_TITLE_LEN) {
                "Template name must be between 1 and $MAX_TITLE_LEN characters."
            }
            require(trimmedSvg.length in MIN_SVG_LEN..MAX_SVG_LEN) {
                "SVG code must be between $MIN_SVG_LEN and $MAX_SVG_LEN characters."
            }

            val docRef = templatesCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to trimmedTitle,
                "category" to category.name,
                "svgCode" to trimmedSvg,
                "defaultBgHex" to normalizedBg,
                "favorite" to favorite,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTemplate(
        templateId: String,
        title: String,
        category: TemplateCategory,
        svgCode: String,
        defaultBgHex: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank()) { "Template ID must not be blank." }
            val trimmedTitle = title.trim()
            val trimmedSvg = svgCode.trim()
            val normalizedBg = if (BackdropPalette.isValidHex(defaultBgHex)) defaultBgHex else BackdropPalette.TRANSPARENT

            require(trimmedTitle.length in 1..MAX_TITLE_LEN) {
                "Template name must be between 1 and $MAX_TITLE_LEN characters."
            }
            require(trimmedSvg.length in MIN_SVG_LEN..MAX_SVG_LEN) {
                "SVG code must be between $MIN_SVG_LEN and $MAX_SVG_LEN characters."
            }

            val docRef = templatesCollection(uid).document(templateId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to trimmedTitle,
                    "category" to category.name,
                    "svgCode" to trimmedSvg,
                    "defaultBgHex" to normalizedBg,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setFavorite(templateId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank()) { "Template ID must not be blank." }
            val docRef = templatesCollection(uid).document(templateId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTemplate(templateId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank()) { "Template ID must not be blank." }
            val docRef = templatesCollection(uid).document(templateId)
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

    companion object {
        const val MAX_TITLE_LEN = 80
        const val MIN_SVG_LEN = 10
        const val MAX_SVG_LEN = 250_000
    }
}
