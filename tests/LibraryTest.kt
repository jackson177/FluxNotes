package studio.flux.notes

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class LibraryTest {
    @Test fun upgrade() {
        val old = """{"notes":[{"id":"abc1","title":"T","body":"One\nTwo","folder":"Work","color":9,"cover":3,"paper":4,"list":true,"done":[null,true],"pin":true,"star":false,"state":"Archive","time":1234,"labels":["A"],"clips":["0123456789abcdef0123456789abcdef"]}],"books":["Work"],"theme":3}"""
        val db = Library.decode(old)
        assertEquals(listOf(false,true),db.notes.single().done)
        assertEquals(db,Library.decode(db.encode()))
        assertEquals(db,db.merge(db.copy(notes=listOf(db.notes.single().copy(title="duplicate")))))
        assertEquals("",db.rename("Work","").notes.single().folder)
    }
    @Test fun history() {
        var n = Note(body="a",labels=listOf("A"))
        repeat(7) { n=n.copy(body=it.toString()).checkpoint(n) }
        assertEquals(5,n.versions.size)
        assertEquals("5",n.restore(n.versions.first().data).body)
        assertEquals(n,Note.parse(n.json()))
    }
    @Test fun keepImport() {
        val input=JSONArray("""[{"title":"Trip","listContent":[{"text":"Bag","isChecked":true}],"labels":[{"name":"Travel"}]},{"title":"gone","isTrashed":true}]""")
        val db=Library().fromKeep(input)
        assertEquals("Travel",db.notes.single().folder)
        assertTrue(db.notes.single().done.single())
        assertTrue(db.fromKeep(input).notes.isEmpty())
    }
    @Test(expected=IllegalArgumentException::class) fun invalidClip() {
        Note.parse(Note(clips=listOf("../a")).json())
    }
}
