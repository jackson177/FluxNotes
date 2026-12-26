@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package studio.flux.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import kotlin.math.*

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle

private fun Note.tasks() = body.split('\n').mapIndexed { i,t -> t to (done.getOrNull(i)==true) }
private fun Note.withTasks(rows:List<Pair<String,Boolean>>) =
    copy(body=rows.joinToString("\n") { it.first },done=rows.map { it.second })

@Composable fun Editor(app:Main,n:Note,close:()->Unit) {
    val db=app.db
    val initial=remember { n }
    var checked by rememberSaveable { mutableStateOf(false) }
    var focus by rememberSaveable { mutableStateOf(false) }
    var dialog by remember { mutableStateOf("") }
    var clip by remember { mutableStateOf("") }
    val past=remember { mutableStateListOf<Note>() }
    val future=remember { mutableStateListOf<Note>() }
    var body by remember { mutableStateOf(TextFieldValue(n.body)) }
    val requester=remember { FocusRequester() }
    val fontSize=listOf(16,18,21,24)[db.size].sp
    val style=LocalTextStyle.current.copy(fontSize=fontSize,color=Color.White)
    val accent=if(db.tint) palette[n.color].second else MaterialTheme.colorScheme.primary
    val bg by animateColorAsState(palette[n.color].first,label="Paper")
    fun save(next:Note,history:Boolean=true) {
        if(history) {
            past.add(n)
            if(past.size>60)past.removeAt(0)
            future.clear()
        }
        var edit=next.copy(demo=false,time=System.currentTimeMillis(),versions=n.versions,clips=n.clips)
        if(!checked && initial.snapshot()!=edit.snapshot()) {
            if(initial.title!="" || initial.body!="") edit=edit.checkpoint(initial)
            checked=true
        }
        if(edit.body!=body.text)body=TextFieldValue(edit.body,TextRange(edit.body.length))
        app.putNote(edit)
    }
    fun exit() {
        app.stopAudio()
        val current=app.db.notes.find { it.id==n.id }
        if(current!=null && initial.title.isEmpty() && initial.body.isEmpty() &&
            current.title.isBlank() && current.body.isBlank() && current.clips.isEmpty() &&
            current.versions.isEmpty() && current.cover<0 && !current.pin && !current.star &&
            current.labels.isEmpty() && current.state=="" && current.keep.isEmpty() &&
            current.time==initial.time && initial==current && current.id==app.newDraft) {
            app.change(app.db.copy(notes=app.db.notes.filterNot { it.id==n.id }))
        }
        app.newDraft=null
        close()
    }
    BackHandler { if(focus)focus=false else exit() }
    Column(Modifier.fillMaxSize().background(bg).paper(n).imePadding()) {
        if(focus) TextButton({focus=false},Modifier.align(Alignment.End)){Text("Done")}
        else CompositionLocalProvider(LocalContentColor provides accent) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Action(Icons.AutoMirrored.Rounded.ArrowBack,"Back"){exit()}
                Spacer(Modifier.weight(1f))
                IconButton({save(n.copy(pin=!n.pin))}){Icon(icons.PushPin,if(n.pin)"Unpin" else "Pin",tint=if(n.pin)accent else Color.Gray)}
                Action(if(n.star)icons.Star else icons.StarBorder,"Favorite"){save(n.copy(star=!n.star))}
                Action(icons.AutoAwesome,"Writing tools"){dialog="Tools"}
                Action(icons.MoreVert,"Options"){dialog="More"}
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=18.dp)) {
            if(!focus && n.cover>=0) Artwork(n.cover,n.color,Modifier.fillMaxWidth().height(104.dp).clickable {dialog="Style"})
            BasicTextField(n.title,{save(n.copy(title=it))},Modifier.fillMaxWidth().padding(vertical=12.dp),
                singleLine=true,textStyle=style.copy(fontSize=29.sp,fontWeight=FontWeight.Bold),
                cursorBrush=SolidColor(accent),decorationBox={inner->
                    Box { if(n.title=="") Text("Title",fontSize=29.sp,color=Color.LightGray);inner() }
                })
            if(!focus) {
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(n.folder!="") AssistChip({dialog="Book"},{Text(n.folder)})
                    n.labels.forEach { tag->AssistChip({dialog="Tags"},{Text("#"+tag)}) }
                }
                n.clips.forEachIndexed { i,name ->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Action(if(app.playingId==name)icons.Stop else icons.PlayArrow,"Play or stop"){app.play(name)}
                        Text("Recording ${i+1}",Modifier.weight(1f))
                        Action(icons.Delete,"Remove recording"){clip=name;dialog="Delete clip"}
                    }
                }
            }
            if(n.list) {
                val rows=n.tasks()
                rows.forEachIndexed { i,row ->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(row.second,{done->
                            save(n.withTasks(rows.toMutableList().apply { set(i,row.first to done) }))
                        })
                        BasicTextField(row.first,{text->
                            val parts=text.split('\n').mapIndexed { j,t->t to (j==0 && row.second) }
                            save(n.withTasks(rows.take(i)+parts+rows.drop(i+1)))
                        },Modifier.weight(1f),textStyle=style.copy(color=if(row.second) Color.LightGray else Color.White),
                            cursorBrush=SolidColor(accent))
                        Action(icons.Close,"Remove task"){save(n.withTasks(rows.filterIndexed { j,_->j!=i }))}
                    }
                }
                TextButton({save(n.withTasks(rows+("" to false)))}){Text("+ Add item")}
            } else BasicTextField(body,{v->
                body=v
                if(v.text!=n.body)save(n.copy(body=v.text))
            },Modifier.fillMaxWidth().heightIn(min=210.dp).focusRequester(requester),textStyle=style,
                cursorBrush=SolidColor(accent),decorationBox={inner->
                    Box { if(n.body.isEmpty())Text("Start writing…",color=Color.LightGray,fontSize=fontSize);inner() }
                })
            Spacer(Modifier.height(64.dp))
        }
        if(app.recordingId==n.id) Button({app.stopAudio()},Modifier.fillMaxWidth()){Text("Stop and save recording")}
        if(!focus) CompositionLocalProvider(LocalContentColor provides accent) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically) {
                IconButton({future.add(n);save(past.removeAt(past.lastIndex),false)},enabled=past.isNotEmpty()){Icon(Icons.AutoMirrored.Rounded.Undo,"Undo")}
                IconButton({past.add(n);save(future.removeAt(future.lastIndex),false)},enabled=future.isNotEmpty()){Icon(Icons.AutoMirrored.Rounded.Redo,"Redo")}
                Action(icons.Palette,"Covers and paper"){dialog="Style"}
                Action(icons.Checklist,"Convert checklist"){save(n.copy(list=!n.list,done=emptyList()))}
                Action(icons.Mic,"Record"){app.record(n.id)}
                Action(Icons.AutoMirrored.Rounded.Label,"Tags"){dialog="Tags"}
                Text(if(n.list)"${n.done.count { it }}/${n.tasks().size}" else "${n.body.length} chars",fontSize=12.sp)
            }
        }
    }
    val dismiss={dialog=""}
    when(dialog) {
        "Tools"->Choices("Writing tools",listOf("Focus mode","Find & replace","Tags","Reading size","Versions",
            if(n.list)"Checklist tools" else "Insert at cursor"),dismiss) {
            if(it==0)focus=true else dialog=listOf("","Find","Tags","Size","Versions",if(n.list)"Checklist" else "Insert")[it]
        }
        "Checklist"->Choices("Checklist",listOf("Completed last","Check all","Uncheck all","Clear completed"),dismiss){i->
            val rows=n.tasks()
            save(n.withTasks(when(i) {
                0->rows.sortedBy { it.second }
                3->rows.filterNot { it.second }
                else->rows.map { it.first to (i==1) }
            }))
        }
        "Insert"->Choices("Insert",listOf("Bullet","Today's date","Divider"),dismiss){i->
            val text=listOf("\n• ",java.time.LocalDate.now().toString(),"\n─────\n")[i]
            val pos=body.selection.min
            body=TextFieldValue(body.text.replaceRange(pos,body.selection.max,text),TextRange(pos+text.length))
            save(n.copy(body=body.text))
        }
        "Size"->Choices("Reading size",listOf("Compact","Standard","Large","Extra large"),dismiss){
            app.change(db.copy(size=it))
        }
        "Tags"->Ask("Tags separated by commas",n.labels.joinToString(", "),dismiss){
            save(n.copy(labels=it.split(',').map { tag->tag.trim() }.filter { tag->tag!="" }.distinct()))
        }
        "Versions"->Choices(if(n.versions.isEmpty()) "No earlier versions" else "Restore version",
            n.versions.map { v-> val prior=n.restore(v.data)
                java.text.DateFormat.getDateTimeInstance().format(java.util.Date(v.time))+"\n"+prior.title+" · "+prior.body.take(80)
            },dismiss){ save(n.restore(n.versions[it].data)) }
        "More"->Choices("Note options",listOf("Move to notebook","Share text","Duplicate","Archive","Move to trash"),dismiss) {
            when(it) {
                0->dialog="Book"
                1->app.share(n.title+"\n\n"+if(n.list)n.tasks().joinToString("\n"){(if(it.second)"[x] " else "[ ] ")+it.first} else n.body)
                2->{app.putNote(n.copy(id=id(),title=n.title+" copy",time=System.currentTimeMillis(),pin=false,demo=false,keep=""));exit()}
                else->{save(n.copy(state=if(it==3)"Archive" else "Trash"));exit()}
            }
        }
        "Book"->Choices("Notebook",listOf("No notebook")+db.books,dismiss){save(n.copy(folder=db.books.getOrNull(it-1).orEmpty()))}
        "Delete clip"->Ask("Delete recording?",null,dismiss){
            app.stopPlayer()
            app.putNote(n.copy(clips=n.clips-clip))
            if(app.db.notes.none { clip in it.clips })app.discard(clip)
        }
        "Style"->StyleSheet(n,dismiss){save(it)}
        "Find"->{
            var term by remember { mutableStateOf("") }
            var replacement by remember { mutableStateOf("") }
            val found=if(term=="")-1 else n.body.indexOf(term)
            AlertDialog(onDismissRequest=dismiss,title={Text("Find & replace")},text={
                Column {
                    OutlinedTextField(term,{term=it},label={Text("Find")},singleLine=true)
                    OutlinedTextField(replacement,{replacement=it},label={Text("Replace with")},singleLine=true)
                    if(term!="") Text("${n.body.split(term).size-1} matches")
                }
            },confirmButton={TextButton({
                save(n.copy(body=n.body.replace(term,replacement)));dismiss()
            },enabled=found>=0){Text("Replace all")}},dismissButton={
                if(!n.list) TextButton({dismiss();body=body.copy(selection=TextRange(found,found+term.length));requester.requestFocus()},
                    enabled=found>=0){Text("Select first")}
                else TextButton(dismiss){Text("Cancel")}
            })
        }
    }
}

@Composable fun StyleSheet(n:Note,dismiss:()->Unit,save:(Note)->Unit) {
    ModalBottomSheet(onDismissRequest=dismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal=16.dp).padding(bottom=32.dp)) {
            Text("18 covers",fontSize=22.sp,fontWeight=FontWeight.Bold)
            designs.indices.chunked(3).forEach { group->
                Row { group.forEach { i->
                    Column(Modifier.weight(1f).padding(3.dp).clip(RoundedCornerShape(18.dp)).background(palette[i].first)
                        .clickable { save(n.copy(cover=i,color=i)) }.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Artwork(i,i,Modifier.size(52.dp))
                        Text((if(n.cover==i)"✓ " else "")+designs[i],fontSize=13.sp)
                    }
                } }
            }
            TextButton({save(n.copy(cover=-1))}){Text("Remove cover")}
            Text("Color")
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                palette.forEachIndexed { i,p->
                    Box(Modifier.padding(4.dp).size(42.dp).clip(CircleShape).background(p.second).clickable { save(n.copy(color=i)) },
                        contentAlignment=Alignment.Center){ if(n.color==i)Icon(icons.Check,"Selected",tint=ink) }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                papers.forEachIndexed { i,p-> FilterChip(n.paper==i,{save(n.copy(paper=i))},{Text(p)},Modifier.padding(3.dp)) }
            }
            Button(dismiss,Modifier.fillMaxWidth()){Text("Done")}
        }
    }
}
