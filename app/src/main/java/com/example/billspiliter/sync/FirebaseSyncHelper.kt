package com.example.billspiliter.sync

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.example.billspiliter.data.Expense
import com.example.billspiliter.data.Member
import com.example.billspiliter.data.Trip
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object FirebaseSyncHelper {
    private const val TAG = "FirebaseSyncHelper"
    private val rootRef = FirebaseDatabase.getInstance().reference.child("sharedTrips")

    // Firebase doesn't allow: ".", "#", "$", "[", or "]"
    private fun sanitizeKey(key: String): String {
        return key.replace(".", "_")
            .replace("#", "_")
            .replace("$", "_")
            .replace("[", "_")
            .replace("]", "_")
            .replace("/", "_")
            .trim()
    }

    /**
     * Upload trip + members + expenses under node "sharedTrips/{shareCode}".
     */
    suspend fun uploadFullTrip(
        context: Context,
        shareCode: String,
        trip: Trip,
        members: List<Member>,
        expenses: List<Expense>
    ) {
        val safeShareCode = sanitizeKey(shareCode)

        withContext(Dispatchers.IO) {
            try {
                val node = rootRef.child(safeShareCode)

                // Save trip info
                node.child("trip").setValue(trip).await()

                // Replace members node
                node.child("members").removeValue().await()
                for (m in members) {
                    val sanitized = m.copy(memberId = 0, tripId = 0)
                    node.child("members").push().setValue(sanitized).await()
                }

                // Replace expenses node
                node.child("expenses").removeValue().await()
                for (e in expenses) {
                    val sanitized = e.copy(expenseId = 0, tripId = 0)
                    node.child("expenses").push().setValue(sanitized).await()
                }

                // Add timestamp
                node.child("lastSyncedAt").setValue(System.currentTimeMillis()).await()

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Upload complete", Toast.LENGTH_SHORT).show()
                }
            } catch (ex: Exception) {
                Log.e(TAG, "uploadFullTrip failed", ex)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Upload failed: ${ex.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
