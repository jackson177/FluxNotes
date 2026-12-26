package studio.flux.notes

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

fun id() = UUID.randomUUID().toString().replace("-", "")
fun JSONArray.values() = List(length()) { get(it) }
private fun JSONObject.strings(key: String) = optJSONArray(key)?.values()?.map { it as String }.orEmpty()
private fun JSONArray.checks() = values().map { if (it == JSONObject.NULL) false else it as Boolean }
data class Revision(val data: String, val time: Long)
data class Note(
    val id: String = studio.flux.notes.id(), val title: String = "", val body: String = "",
    val folder: String = "", val color: Int = 0, val cover: Int = -1, val paper: Int = 0,
    val list: Boolean = false, val done: List<Boolean> = emptyList(),
    val pin: Boolean = false, val star: Boolean = false, val state: String = "",
    val time: Long = System.currentTimeMillis(), val labels: List<String> = emptyList(),
    val clips: List<String> = emptyList(), val versions: List<Revision> = emptyList(),
    val keep: String = "", val demo: Boolean = false
) {
    fun snapshot() = JSONArray().put(title).put(body).put(list).put(JSONArray(done)).toString()
    fun restore(data: String): Note {
        val fields = JSONArray(data)
        return copy(title = fields.getString(0), body = fields.getString(1),
            list = fields.getBoolean(2), done = fields.getJSONArray(3).checks())
    }
    fun checkpoint(original: Note): Note {
        val old = original.snapshot()
        if (old == snapshot() || versions.firstOrNull()?.data == old) return this
        return copy(versions = (listOf(Revision(old, System.currentTimeMillis())) + versions).take(5))
    }
    fun json() = JSONObject().put("id",id).put("title",title).put("body",body)
        .put("folder",folder).put("color",color).put("cover",cover).put("paper",paper)
        .put("list",list).put("done",JSONArray(done)).put("state",state).put("pin",pin)
        .put("star",star).put("time",time).put("labels",JSONArray(labels)).put("clips",JSONArray(clips))
        .put("demo",demo).put("keep",keep).put("versions",JSONArray(versions.map {
            JSONObject().put("data",it.data).put("when",it.time)
        }))
    companion object {
        fun parse(o: JSONObject): Note {
            val note = Note(o.getString("id"),o.getString("title"),o.getString("body"),
                o.getString("folder"),o.getInt("color"),o.optInt("cover",-1).coerceIn(-1,17),
                o.optInt("paper",0).coerceIn(0,7),o.getBoolean("list"),o.getJSONArray("done").checks(),
                o.getBoolean("pin"),o.getBoolean("star"),o.getString("state"),o.getLong("time"),
                o.strings("labels"),o.strings("clips"),o.optJSONArray("versions")?.values().orEmpty().map {
                    val v = it as JSONObject
                    Revision(v.getString("data"),v.getLong("when"))
                },o.optString("keep",""),o.optBoolean("demo"))
            require(note.id.matches(Regex("[a-z0-9]+")) && note.color in 0..17 &&
                note.state in listOf("","Archive","Trash") && note.versions.size <= 5)
            require(note.clips.all { it.matches(Regex("[a-f0-9]{32}")) })
            note.versions.forEach { note.restore(it.data) }
            return note
        }
    }
}

data class Library(
    val notes: List<Note> = emptyList(), val books: List<String> = emptyList(),
    val theme: Int = 0, val sort: Int = 0, val list: Boolean = false,
    val tint: Boolean = true, val haptics: Boolean = true, val mono: Boolean = true, val size: Int = 1
) {
    fun encode() = JSONObject().put("notes", JSONArray(notes.map { it.json() }))
        .put("books",JSONArray(books)).put("theme",theme).put("sort",sort).put("list",list)
        .put("tint",tint).put("haptics",haptics).put("mono",mono).put("size",size).toString()
    fun merge(other: Library) = copy(notes = (notes + other.notes).distinctBy { it.id },
        books = (books + other.books).distinct())
    fun rename(from: String, to: String) = copy(
        books = books.map { if (it == from) to else it }.filter { it.isNotBlank() }.distinct(),
        notes = notes.map { if (it.folder == from) it.copy(folder = to) else it })
    companion object {
        fun decode(s: String): Library {
            val o = JSONObject(s)
            return Library(o.getJSONArray("notes").values().map { Note.parse(it as JSONObject) },
                o.getJSONArray("books").values().map { it as String },o.optInt("theme",0).coerceIn(0,4),
                o.optInt("sort",0).coerceIn(0,2),o.optBoolean("list"),o.optBoolean("tint",true),
                o.optBoolean("haptics",true),o.optBoolean("mono",true),o.optInt("size",1).coerceIn(0,3))
        }
        fun examples() = Library(listOf(
            Note(title="Weekend plans",body="Visit the market\nPack lunch\nWalk by the river",list=true,
                folder="Personal",cover=1,color=9,pin=true,demo=true),
            Note(title="Travel ideas",body="Plan a day trip",cover=0,color=16,pin=true,demo=true,time=System.currentTimeMillis()-60000),
            Note(title="Shopping list",body="Basil\nBread\nLemons",list=true,done=listOf(true,false,false),demo=true,time=System.currentTimeMillis()-120000),
            Note(title="Ideas",body="Sketch a new book cover",folder="Ideas",cover=4,color=5,paper=7,demo=true,time=System.currentTimeMillis()-180000),
            Note(title="Reading",body="Build a summer reading list",cover=15,color=15,paper=1,demo=true,time=System.currentTimeMillis()-240000)
        ),listOf("Personal","Ideas"))
    }
}

fun Library.fromKeep(input: JSONArray): Library {
    val seen = notes.map { it.keep }.toMutableSet()
    val colors = mapOf("RED" to 4,"ORANGE" to 10,"YELLOW" to 5,"GREEN" to 9,"TEAL" to 3,
        "BLUE" to 1,"DARK_BLUE" to 11,"PURPLE" to 2,"PINK" to 6,"BROWN" to 14,"GRAY" to 16,"CERULEAN" to 7)
    val additions = input.values().mapNotNull { value ->
        val k = value as? JSONObject ?: return@mapNotNull null
        if (k.optBoolean("isTrashed")) return@mapNotNull null
        val rows = k.optJSONArray("listContent")?.values()?.filterIsInstance<JSONObject>()
        val title = k.optString("title")
        val body = rows?.joinToString("\n") { it.optString("text").replace('\n',' ') } ?: k.optString("textContent")
        if (title.isEmpty() && body.isEmpty()) return@mapNotNull null
        val done = rows.orEmpty().map { it.optBoolean("isChecked") }
        val key = JSONArray().put(k.opt("createdTimestampUsec") ?: "").put(title).put(body)
            .put(JSONArray(done)).toString().replace("<\\/", "</")
        if (!seen.add(key)) return@mapNotNull null
        val labels = k.optJSONArray("labels")?.values().orEmpty().filterIsInstance<JSONObject>()
            .map { it.optString("name") }.filter { it.isNotBlank() }
        Note(title=title,body=body,list=rows!=null,done=done,keep=key,labels=labels,
            folder=labels.firstOrNull()?:"Keep",color=colors[k.optString("color")]?:0,
            pin=k.optBoolean("isPinned"),state=if(k.optBoolean("isArchived")) "Archive" else "",
            time=(k.optLong("userEditedTimestampUsec", k.optLong("createdTimestampUsec",0L))/1000)
                .takeIf { it>0 } ?: System.currentTimeMillis())
    }
    return Library(additions, additions.map { it.folder }.distinct())
}
