package app.zoshop

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** A Firestore szabályai, amelyeket a projekt létrehozója másol be: a régebbi változat nem írhat felül újabbat. */
const val FIRESTORE_RULES = """rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /families/{family}/items/{item} {
      allow read, create: if request.auth != null;
      allow update: if request.auth != null && request.resource.data.t > resource.data.t;
    }
  }
}
"""

enum class SyncStatus { OFF, CONNECTING, ON, ERROR }

/** A közös lista kapcsolata a család saját Firebase projektjével. */
object Cloud {
    var status by mutableStateOf(SyncStatus.OFF)
        private set
    var error by mutableStateOf("")
        private set
    var link by mutableStateOf<FamilyLink?>(null)
        private set

    private var store: Store? = null
    private var items: CollectionReference? = null
    private var listener: ListenerRegistration? = null
    private val known = HashMap<String, Long>()
    private var ready = false

    private fun keys(context: Context) = Keys(context)

    fun start(context: Context, s: Store) {
        store = s
        val saved = keys(context).secretText("family")?.let(FamilyLink::fromStored) ?: return
        connect(context, saved)
    }

    fun join(context: Context, family: FamilyLink) {
        disconnect()
        keys(context).setSecretText("family", family.stored())
        connect(context, family)
    }

    fun leave(context: Context) {
        disconnect()
        keys(context).removeSecretText("family")
        link = null
        status = SyncStatus.OFF
    }

    private fun disconnect() {
        listener?.remove()
        listener = null
        items = null
        ready = false
        known.clear()
    }

    private fun connect(context: Context, family: FamilyLink) {
        link = family
        status = SyncStatus.CONNECTING
        error = ""
        try {
            // Projektenként külön példány, hogy másik családba is át lehessen lépni újraindítás nélkül.
            val name = "family-${family.projectId}"
            val options = FirebaseOptions.Builder().setProjectId(family.projectId).setApplicationId(family.appId).setApiKey(family.apiKey).build()
            val app = FirebaseApp.getApps(context).firstOrNull { it.name == name } ?: FirebaseApp.initializeApp(context.applicationContext, options, name)
            val auth = FirebaseAuth.getInstance(app)
            if (auth.currentUser != null) listen(app, family)
            else auth.signInAnonymously().addOnSuccessListener { if (link == family) listen(app, family) }.addOnFailureListener { fail(it) }
        } catch (e: Exception) {
            fail(e)
        }
    }

    private fun listen(app: FirebaseApp, family: FamilyLink) {
        val collection = FirebaseFirestore.getInstance(app).collection("families").document(family.familyId).collection("items")
        items = collection
        listener = collection.addSnapshotListener { snapshot, e ->
            if (e != null) {
                fail(e)
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            val changes = snapshot.documentChanges.filter { it.type != DocumentChange.Type.REMOVED }.mapNotNull { change ->
                val doc = change.document
                val updated = doc.getLong("t") ?: return@mapNotNull null
                known[doc.id] = updated
                unseal(family.key, doc.id, doc.getString("d").orEmpty())?.let { readChange(doc.id, updated, it) }
            }
            ready = true
            status = SyncStatus.ON
            store?.receive(changes)
            push()
        }
    }

    /** Minden mentés után: ami még nincs fent, felmegy. Térerő nélkül a Firestore sorba teszi. */
    fun push() {
        val family = link ?: return
        val collection = items ?: return
        val state = store?.state ?: return
        // Az első olvasás előtt nem tudjuk, mi van már fent.
        if (!ready) return
        outgoing(state, known).forEach { c ->
            known[c.uid] = c.updated
            collection.document(c.uid).set(mapOf("t" to c.updated, "d" to seal(family.key, c.uid, changeText(c))))
        }
    }

    private fun fail(e: Exception) {
        status = SyncStatus.ERROR
        error = e.message.orEmpty().take(200)
    }
}
