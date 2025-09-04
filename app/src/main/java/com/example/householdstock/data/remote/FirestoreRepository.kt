package com.example.householdstock.data.remote

import com.example.householdstock.data.model.Product
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val householdId: String
) {
    private fun productsRef() =
        db.collection("households").document(householdId).collection("products")

    fun streamProducts(onChange: (List<Product>) -> Unit): ListenerRegistration =
        productsRef().orderBy("name").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            onChange(snap.documents.mapNotNull { d -> d.toObject(Product::class.java)?.copy(id = d.id) })
        }

    suspend fun upsert(product: Product): String {
        val data = hashMapOf(
            "name" to product.name,
            "quantity" to product.quantity,
            "minQuantity" to product.minQuantity,
            "unit" to product.unit,
            "location" to product.location,
            "tags" to product.tags,
            "barcode" to product.barcode,
            "updatedAt" to FieldValue.serverTimestamp(),
            "updatedBy" to auth.currentUser?.uid
        )
        return if (product.id.isBlank()) {
            productsRef().add(data).await().id
        } else {
            productsRef().document(product.id).set(data, SetOptions.merge()).await()
            product.id
        }
    }

    suspend fun getById(id: String): Product? {
        val d = productsRef().document(id).get().await()
        val p = d.toObject(Product::class.java) ?: return null
        return p.copy(id = d.id)
    }

    suspend fun getByBarcode(barcode: String): Product? {
        val q = productsRef().whereEqualTo("barcode", barcode).limit(1).get().await()
        val d = q.documents.firstOrNull() ?: return null
        val p = d.toObject(Product::class.java) ?: return null
        return p.copy(id = d.id)
    }

    suspend fun getAll(): List<Product> =
        productsRef().orderBy("name").get().await()
            .documents.mapNotNull { d -> d.toObject(Product::class.java)?.copy(id = d.id) }

    /** Compat: comportamiento ADD existente */
    suspend fun handleScan(barcode: String): Pair<String, Boolean> = handleScanAdd(barcode)

    /** Nuevo: suma +1 si existe; si no, crea con qty=1 */
    suspend fun handleScanAdd(barcode: String): Pair<String, Boolean> {
        val q = productsRef().whereEqualTo("barcode", barcode).limit(1).get().await()
        return if (!q.isEmpty) {
            val doc = q.documents.first().reference
            db.runTransaction { tx ->
                val snap = tx.get(doc)
                val curr = (snap.getDouble("quantity") ?: 0.0)
                tx.update(doc, mapOf(
                    "quantity" to curr + 1,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "updatedBy" to auth.currentUser?.uid
                ))
                doc.id
            }.await() to false
        } else {
            val id = productsRef().add(
                mapOf(
                    "name" to "",              // luego lo editamos en form
                    "quantity" to 1.0,
                    "minQuantity" to 1.0,
                    "unit" to "u",
                    "location" to "",
                    "tags" to emptyList<String>(),
                    "barcode" to barcode,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "updatedBy" to auth.currentUser?.uid
                )
            ).await().id
            id to true
        }
    }

    /** Nuevo: resta 1 sin permitir negativos. No crea.
     *  Retorna (id, newQty) si había producto; (null, null) si no existe.
     */
    suspend fun handleScanRemove(barcode: String): Pair<String?, Double?> {
        val q = productsRef().whereEqualTo("barcode", barcode).limit(1).get().await()
        val doc = q.documents.firstOrNull()?.reference ?: return null to null

        val result = db.runTransaction { tx ->
            val snap = tx.get(doc)
            val curr = (snap.getDouble("quantity") ?: 0.0)
            val newQty = if (curr > 0.0) curr - 1.0 else 0.0
            if (newQty != curr) {
                tx.update(doc, mapOf(
                    "quantity" to newQty,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "updatedBy" to auth.currentUser?.uid
                ))
            }
            Pair(doc.id, newQty)
        }.await()

        return result
    }

    suspend fun delete(id: String) = productsRef().document(id).delete().await()
}
