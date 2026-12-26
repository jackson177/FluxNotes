package studio.flux.notes

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import org.json.JSONArray

class Main : Device() {
    @Volatile private var latest=Library()
    var db by mutableStateOf(Library())
        private set
    var newDraft:String?=null
    var recordingId by mutableStateOf("")
    var playingId by mutableStateOf("")
    var portrait by mutableStateOf("")
    var pending by mutableStateOf<Library?>(null)
    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor()
    private var save: java.util.concurrent.ScheduledFuture<*>? = null
    private val clock = java.util.concurrent.ScheduledThreadPoolExecutor(1).apply { removeOnCancelPolicy=true }
    private var dirty=false
    private var loaded=false
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge(androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        if(android.os.Build.VERSION.SDK_INT>=29) {
            window.isNavigationBarContrastEnforced=false
            window.isStatusBarContrastEnforced=false
        }
        if(android.os.Build.VERSION.SDK_INT>=28) window.navigationBarDividerColor=android.graphics.Color.TRANSPARENT
        portrait=store.getString("photo","").orEmpty()
        val raw=store.getString("notes",null)
        try {
            db=if(raw==null) Library.examples() else Library.decode(raw)
        } catch (_: Exception) {
            setContent { androidx.compose.material3.Text("Library could not be opened. Your data was left unchanged.",color=androidx.compose.ui.graphics.Color.White) }
            return
        }
        loaded=true
        latest=db
        val shared=if(state==null && intent.action==Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT) else null
        val start=shared?.let { Note(body=it) }
        if(start!=null) putNote(start)
        setContent { Flux(this,start?.id) }
    }
    fun change(next: Library) {
        db=next
        dirty=true
        latest=next
        persist(230)
    }
    private fun persist(delay: Long) {
        if(!loaded || !dirty) return
        save?.cancel(false)
        val snapshot=db
        save=clock.schedule({
            if(!store.edit().putString("notes",snapshot.encode()).commit()) message("Save failed. Please export a backup.")
        },delay,java.util.concurrent.TimeUnit.MILLISECONDS)
    }
    override fun onPause() {
        super.onPause()
        persist(0)
    }
    override fun onDestroy() {
        clock.shutdown()
        writer.shutdown()
        super.onDestroy()
    }
    fun putNote(note: Note) {
        val all=db.notes
        change(db.copy(notes=if(all.any { it.id==note.id }) all.map { if(it.id==note.id) note else it } else listOf(note)+all))
    }
    override fun audioChanged(recordingOwner: String, playingId: String) {
        this.recordingId=recordingOwner
        this.playingId=playingId
    }
    override fun savedClip(noteId: String, clipId: String) {
        val n=db.notes.find { it.id==noteId } ?: return
        putNote(n.copy(clips=n.clips+clipId,time=System.currentTimeMillis(),demo=false))
    }
    public override fun photoChanged() { portrait=store.getString("photo","").orEmpty() }
    override fun imported(data: String,keep: Boolean) {
        val incoming=if(keep) latest.fromKeep(JSONArray(data)) else Library.decode(data)
        runOnUiThread {
            val ids=db.notes.map { it.id }.toSet()
            pending=incoming.copy(notes=incoming.notes.distinctBy { it.id }.filterNot { it.id in ids })
        }
    }
    fun backup() {
        val snapshot=db
        writer.execute {
            exportSnapshot=snapshot.encode()
            runOnUiThread { if(!isDestroyed) file(true) }
        }
    }
}
