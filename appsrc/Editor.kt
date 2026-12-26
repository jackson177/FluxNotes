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
    Column(Modifier.fillMaxSize().background(bg).paper(n).safeDrawingPadding().imePadding()) {
        if(focus) TextButton({focus=false},Modifier.align(Alignment.End)){Text("Done")}
        else Row(Modifier.fillMaxWidth().padding(14.dp,8.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),
            verticalAlignment=Alignment.CenterVertically) {
            RoundTool("back","Back"){exit()}
            Spacer(Modifier.weight(1f))
            RoundTool("pin",if(n.pin)"Unpin" else "Pin",if(n.pin)accent else soft,
                if(n.pin)primaryInk else Color.White,filled=n.pin){save(n.copy(pin=!n.pin))}
            RoundTool("star","Favorite",if(n.star)accent else soft,
                if(n.star)primaryInk else Color.White,filled=n.star){save(n.copy(star=!n.star))}
            RoundTool("more","Options"){dialog="More"}
            RoundTool("check","Done",accent,primaryInk){exit()}
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=18.dp)) {
            if(!focus) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.widthIn(max=168.dp).clip(CircleShape).background(soft).pressable("Notebook"){dialog="Book"}
                    .padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Glyph("folder",17.dp)
                    Text(n.folder.ifBlank { "No notebook" },Modifier.padding(start=6.dp),
                        fontWeight=FontWeight.Bold,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                Spacer(Modifier.weight(1f))
                RoundTool("spark","Writing tools",soft,accent,37.dp){dialog="Tools"}
                Text(if(n.list)"${n.done.count{it}}/${n.tasks().size}" else "${n.body.length} chars",
                    Modifier.clickable {dialog="Tools"}.padding(7.dp),fontSize=12.sp,color=accent)
            }
            AnimatedContent(targetState=if(focus)-1 else n.cover,label="Editor cover",transitionSpec={
                (fadeIn()+scaleIn(bounce(),initialScale=.82f)) togetherWith fadeOut(tween(100))
            }) { k ->
                if(k>=0) Artwork(k,n.color,Modifier.fillMaxWidth().padding(top=12.dp).heightIn(max=127.dp)
                    .aspectRatio(3f).clip(rounded).background(Color(0x08ffffff))
                    .pressable("Change cover"){dialog="Style"},Format.Banner)
                else Spacer(Modifier.height(0.dp))
            }
            BasicTextField(n.title,{save(n.copy(title=it))},Modifier.fillMaxWidth().padding(vertical=12.dp),
                singleLine=true,textStyle=style.copy(fontSize=31.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-1).sp),
                cursorBrush=SolidColor(accent),decorationBox={inner->
                    Box { if(n.title=="") Text("Title",fontSize=29.sp,color=Color.LightGray);inner() }
                })
            if(!focus) {
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    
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
        AnimatedVisibility(visible=!focus,enter=slideInVertically(bounce()){it}+fadeIn(),exit=slideOutVertically{it}+fadeOut()) {
            val names=listOf("undo","redo",if(n.list)"note" else "list","paint","mic","share",if(n.list)"plus" else "edit")
            val labels=listOf("Undo","Redo","Change note type","Color and paper","Voice recording","Share",if(n.list)"Add item" else "Insert")
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=9.dp),
                horizontalArrangement=Arrangement.Center) {
                Row(Modifier.widthIn(max=580.dp).fillMaxWidth().clip(CircleShape)
                    .background(androidx.compose.ui.graphics.lerp(bg,accent,.14f))
                    .border(1.dp,Color(0x18ffffff),CircleShape).padding(7.dp),
                    horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                    names.forEachIndexed { i,name->
                        val enabled=when(i){0->past.isNotEmpty();1->future.isNotEmpty();else->true}
                        val color=when {i==6->accent; i==4 && app.recordingId==n.id->Color(0xffff8383);else->Color(0x0fffffff)}
                        Box(Modifier.weight(1f).height(46.dp).clip(segment(i,6)).background(color)
                            .pressable(labels[i],enabled){
                                when(i){
                                    0->if(past.isNotEmpty()){future.add(n);save(past.removeAt(past.lastIndex),false)}
                                    1->if(future.isNotEmpty()){past.add(n);save(future.removeAt(future.lastIndex),false)}
                                    2->save(n.copy(list=!n.list,done=emptyList()))
                                    3->dialog="Style"
                                    4->app.record(n.id)
                                    5->app.share(n.title+"\n\n"+if(n.list)n.tasks().joinToString("\n"){(if(it.second)"[x] " else "[ ] ")+it.first} else n.body)
                                    6->if(n.list)save(n.withTasks(n.tasks()+("" to false))) else dialog="Insert"
                                }
                            },contentAlignment=Alignment.Center) {
                            Glyph(name,22.dp,if(i==6)primaryInk else Color.White.copy(alpha=if(enabled)1f else .35f))
                        }
                    }
                }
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

private val shades="Slate Lake Lilac Mint Coral Honey Rose Ocean Plum Forest Clay Cobalt Grape Sea-glass Cocoa Olive Graphite Midnight".split(" ")

@Composable fun StyleSheet(n:Note,dismiss:()->Unit,save:(Note)->Unit) {
    var all by rememberSaveable { mutableStateOf(false) }
    val tone=palette[n.color].second
    ModalBottomSheet(onDismissRequest=dismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal=16.dp).padding(bottom=26.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Color & paper",Modifier.weight(1f),fontSize=24.sp,fontWeight=FontWeight.ExtraBold)
                RoundTool("check","Done",tone,primaryInk,action=dismiss)
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Covers",Modifier.weight(1f),fontSize=18.sp,fontWeight=FontWeight.Bold)
                TextButton({all=!all}) {Text(if(all)"Show fewer" else "All 18")}
            }
            val picks=if(all)designs.indices.toList() else (listOf(n.cover).filter { it>=0 }+designs.indices).distinct().take(6)
            Column(Modifier.animateContentSize(bounce())) {
                picks.chunked(3).forEach { group->
                    Row { group.forEach { i->
                        val chosen=n.cover==i
                        val color=if(chosen)n.color else i
                        val rim=palette[color].second
                        val shape=RoundedCornerShape(17.dp)
                        val scale by animateFloatAsState(if(chosen)1.14f else 1f,bounce(),label="Cover pop")
                        Box(Modifier.weight(1f).padding(3.dp).clip(shape).background(palette[color].first)
                            .then(if(chosen)Modifier.border(2.dp,rim,shape) else Modifier)
                            .pressable("",selected=chosen){if(!chosen) save(n.copy(cover=i,color=i))}) {
                            Column(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                Artwork(i,color,Modifier.size(55.dp).graphicsLayer {scaleX=scale;scaleY=scale})
                                Text(designs[i],fontSize=13.sp,color=rim,fontWeight=FontWeight.Bold)
                            }
                            if(chosen) Box(Modifier.align(Alignment.TopEnd).padding(7.dp)){Glyph("check",17.dp,rim)}
                        }
                    } }
                }
            }
            Row(Modifier.heightIn(min=46.dp),verticalAlignment=Alignment.CenterVertically) {
                Text("Color · "+shades[n.color],Modifier.weight(1f),fontSize=17.sp,fontWeight=FontWeight.Bold)
                if(n.cover>=0)TextButton({save(n.copy(cover=-1))}){Text("Remove cover")}
            }
            palette.indices.chunked(6).forEach { group->
                Row { group.forEach { i->
                    val (base,fg)=palette[i]
                    val chosen=n.color==i
                    val radius by animateDpAsState(if(chosen)14.dp else 32.dp,bounce(),label="Swatch")
                    val shape=RoundedCornerShape(radius)
                    Box(Modifier.weight(1f).padding(3.dp).height(46.dp).clip(shape).background(base)
                        .border(if(chosen)2.dp else 1.dp,if(chosen)fg else fg.copy(alpha=.26f),shape)
                        .pressable(shades[i],selected=chosen){save(n.copy(color=i))},contentAlignment=Alignment.Center) {
                        if(chosen)Glyph("check",23.dp,fg)
                    }
                } }
            }
            Text("Paper",Modifier.padding(vertical=12.dp),fontSize=18.sp,fontWeight=FontWeight.Bold)
            papers.indices.chunked(4).forEach { group->
                Row { group.forEach { i->
                    val shape=RoundedCornerShape(16.dp)
                    val active=n.paper==i
                    Box(Modifier.weight(1f).padding(3.dp).height(76.dp).clip(shape)
                        .background(palette[n.color].first).paper(n.copy(paper=i))
                        .border(if(active)2.dp else 1.dp,if(active)tone else soft,shape)
                        .pressable("",selected=active){save(n.copy(paper=i))},contentAlignment=Alignment.BottomCenter) {
                        Text(papers[i],Modifier.padding(bottom=7.dp),fontSize=12.sp,color=tone,fontWeight=FontWeight.Bold)
                        if(active)Box(Modifier.align(Alignment.TopCenter).padding(top=9.dp)){Glyph("check",18.dp,tone)}
                    }
                } }
            }
        }
    }
}
