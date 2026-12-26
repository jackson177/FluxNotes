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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.drawBehind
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

import androidx.compose.foundation.gestures.*
import androidx.compose.ui.text.style.TextDecoration
import kotlinx.coroutines.Job
import androidx.compose.ui.semantics.*
val designs="Petals Bloom Pulse Arch Twirl Sunny Hearts Ripple Links Clover Switch Spark Orbit Breeze Mosaic Groove Burst Loop".split(" ")
val papers="Plain Grid Dots Ruled Diagonal Glow Gingham Isometric".split(" ")
val palette=listOf(
Color(0xff323438) to Color(0xffc7cdd7),
Color(0xff27354b) to Color(0xffb9d3ff),
Color(0xff38304a) to Color(0xffdfc4ff),
Color(0xff243e38) to Color(0xffa6e2cd),
Color(0xff49332f) to Color(0xffffc2ae),
Color(0xff453c28) to Color(0xfff4d48d),
Color(0xff502e3d) to Color(0xffffb4cd),
Color(0xff1e414e) to Color(0xff91e2fb),
Color(0xff472941) to Color(0xffffaee8),
Color(0xff263e2a) to Color(0xffb6e795),
Color(0xff553425) to Color(0xffffb589),
Color(0xff222e57) to Color(0xffb7c9ff),
Color(0xff372756) to Color(0xffd6b6ff),
Color(0xff184440) to Color(0xff97e9d8),
Color(0xff412f27) to Color(0xffeec8ad),
Color(0xff383d22) to Color(0xffdee691),
Color(0xff292b2d) to Color(0xffdddfe4),
Color(0xff141820) to Color(0xffb3c9ed)
)

private val dayFormat=java.time.format.DateTimeFormatter.ofPattern("MMM d")
@Composable private fun Note.caption():String {
    val locale=LocalConfiguration.current.locales[0]
    return remember(folder,time,locale) {
        folder.ifEmpty { "Notes" }+" · "+dayFormat.withLocale(locale)
            .format(java.time.Instant.ofEpochMilli(time).atZone(java.time.ZoneId.systemDefault()))
    }
}

@Composable private fun Hero(n:Note,width:Dp,visible:Float,angle:Float,options:()->Unit) {
    val accent=palette[n.color].second
    Box(Modifier.width(width).fillMaxHeight()) {
        Artwork(n.cover,n.color,Modifier.fillMaxSize(),Format.Hero,angle)
        if(visible>0f) Column(Modifier.fillMaxSize().graphicsLayer { alpha=visible }.padding(15.dp),
            verticalArrangement=Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Row(Modifier.clip(CircleShape).background(pillDark).height(35.dp).padding(horizontal=13.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    Glyph("pin",16.dp,Color.White)
                    Text("Pinned",fontSize=13.sp,fontWeight=FontWeight.Bold)
                }
                RoundTool("more","Note actions",pillDark,size=35.dp,action=options)
            }
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(n.title.ifBlank { "Untitled" },maxLines=1,overflow=TextOverflow.Ellipsis,
                        fontSize=25.sp,fontWeight=FontWeight.ExtraBold,lineHeight=28.sp,letterSpacing=(-.8).sp)
                    Text(n.caption(),color=accent,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold)
                }
                Box(Modifier.size(42.dp).clip(CircleShape).background(accent),contentAlignment=Alignment.Center) {
                    Glyph("arrow",24.dp,primaryInk)
                }
            }
        }
    }
}

@Composable private fun Deck(pins:List<Note>,options:(Note)->Unit,hold:(Note)->Unit,open:(Note)->Unit) {
    val last=pins.lastIndex
    val scope=rememberCoroutineScope()
    var settled by rememberSaveable { mutableIntStateOf(0) }
    var x by remember(last) { mutableFloatStateOf(settled.coerceIn(0,last).toFloat()) }
    var motion by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(last){onDispose { motion?.cancel() }}
    fun slide(index:Int,speed:Float=0f) {
        motion?.cancel()
        settled=index.coerceIn(0,last)
        motion=scope.launch {
            animate(x,settled.toFloat(),initialVelocity=speed.coerceIn(-4f,4f),
                animationSpec=spring(dampingRatio=.82f,stiffness=300f)) { v,_->x=v.coerceIn(0f,last.toFloat()) }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val railWidth=maxWidth
        val height=if(maxWidth>=640.dp)215.dp else 183.dp
        val peek=minOf(62.dp,maxWidth*.165f)
        val gap=9.dp
        val step=peek+gap
        val wide=if(last>0)maxWidth-step else maxWidth
        val stride=with(LocalDensity.current){wide.toPx()}.coerceAtLeast(1f)
        val drag=rememberDraggableState { delta->x=(x-delta/stride).coerceIn(0f,last.toFloat()) }
        val active=floor(x).toInt().coerceIn(0,last)
        val f=x-active
        Box(Modifier.fillMaxWidth().height(height).clipToBounds()
            .draggable(drag,Orientation.Horizontal,enabled=last>0,onDragStarted={motion?.cancel()},
                onDragStopped={v->
                    val speed= -v/stride
                    val dest=when{
                        speed> .55f -> floor(x+.03f).toInt()+1
                        speed< -.55f -> ceil(x-.03f).toInt()-1
                        else -> x.roundToInt()
                    }
                    slide(dest,speed)
                })) {
            for(j in max(0,active-1)..min(last,active+2)) {
                var left=0.dp
                var width=wide
                when {
                    last==0->Unit
                    active==last->if(j==last) left=step else width=peek
                    j<active->continue
                    active==last-1->{
                        val cut=(wide-peek)*f
                        if(j==active)width=wide-cut else { left=wide+gap-cut;width=peek+cut }
                    }
                    j==active->width=wide*(1-f)
                    j==active+1->{left=(wide+gap)*(1-f);width=peek+(wide-peek)*f}
                    else->{left=railWidth+gap-step*f;width=peek}
                }
                if(width<1.dp || left>=railWidth)continue
                val p=if(last==0)1f else ((width-peek)/(wide-peek)).coerceIn(0f,1f)
                val n=pins[j]
                key(n.id) {
                    Box(Modifier.absoluteOffset(x=left).width(width).fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp+18.dp*(1-p))).background(palette[n.color].first)
                        .pressable(if(p<.5f)"Preview "+n.title else "",hold={hold(n)}) {
                            if(p<.5f)slide(j) else open(n)
                        }) {
                        Box(Modifier.fillMaxSize().wrapContentWidth(Alignment.Start,unbounded=true)
                            .absoluteOffset(x=(width-wide)*.76f)) {
                            Hero(n,wide,((p-.47f)*2.3f).coerceIn(0f,1f),(j-x)*30f){options(n)}
                        }
                    }
                }
            }
        }
    }
    if(last>0) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.Center) {
        pins.indices.forEach { i->
            val on=x.roundToInt()==i
            val length by animateDpAsState(if(on)20.dp else 6.dp,bounce(),label="Page dot")
            val tint by animateColorAsState(if(on)MaterialTheme.colorScheme.primary else Color(0xff55575a),label="Page")
            Box(Modifier.height(23.dp).clickable {slide(i)}.padding(horizontal=3.dp),contentAlignment=Alignment.Center) {
                Box(Modifier.size(length,6.dp).clip(CircleShape).background(tint).semantics {contentDescription="Pinned note ${i+1}"})
            }
        }
    }
}

@Composable private fun NoteCard(n:Note,on:Boolean,shape:Shape,compact:Boolean,hold:()->Unit,star:()->Unit,click:()->Unit) {
    val (bg,tone)=palette[n.color]
    val zoom by animateFloatAsState(if(on).96f else 1f,bounce(),label="Select")
    val form=if(on) RoundedCornerShape(40.dp) else shape
    Column(Modifier.fillMaxWidth().graphicsLayer { scaleX=zoom;scaleY=zoom }
        .clip(form).background(bg).paper(n).then(if(on)Modifier.border(3.dp,tone,form) else Modifier)
        .pressable("",hold=hold,action=click).heightIn(min=if(compact)0.dp else 204.dp).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(if(n.cover>=0)70.dp else 32.dp)) {
            if(n.cover>=0) Artwork(n.cover,n.color,Modifier.align(Alignment.Center).size(70.dp))
            if(n.cover<0 || on) Box(Modifier.size(32.dp).clip(if(n.list)RoundedCornerShape(10.dp) else CircleShape)
                .background(Color(0x18ffffff)),contentAlignment=Alignment.Center){
                Glyph(when {on->"check";n.clips.isNotEmpty()->"mic";n.list->"list";else->"note"},19.dp,tone)
            }
            Row(Modifier.align(Alignment.TopEnd),verticalAlignment=Alignment.CenterVertically) {
                if(n.pin)Glyph("pin",16.dp,tone)
                RoundTool("star",if(n.star)"Unstar" else "Star",Color.Transparent,tone,32.dp,n.star,star)
            }
        }
        Text(n.title.ifBlank { "Untitled" },fontWeight=FontWeight.ExtraBold,fontSize=19.sp,
            lineHeight=22.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        if(n.list) Column {
            n.body.lineSequence().take(3).forEachIndexed { i,s->
                val done=n.done.getOrNull(i)==true
                val c=Color.White.copy(alpha=if(done).52f else .9f)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Glyph(if(done)"yes" else "box",15.dp,c)
                    Text(s.take(180),Modifier.padding(start=5.dp),fontSize=14.sp,lineHeight=21.sp,color=c,
                        textDecoration=if(done)TextDecoration.LineThrough else null,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
        } else if(n.body.isNotBlank()) Text(remember(n.body){n.body.take(512)},color=Color(0xffe2e3e9),fontSize=14.sp,lineHeight=20.sp,
            maxLines=3,overflow=TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f,fill=true))
        Text(n.caption(),color=tone,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold)
    }
}
@Composable fun NotesPage(app:Main,page:Int,folder:String,area:String,query:String,search:(String)->Unit,
    searchActive:Boolean,sort:()->Unit,options:(Note)->Unit,filter:Int,choose:(Int)->Unit,selected:Set<String>,hold:(Note)->Unit,click:(Note)->Unit) {
    val db=app.db
    var quick by rememberSaveable { mutableIntStateOf(0) }
    var tagFilter by rememberSaveable { mutableStateOf("") }
    val list=remember(db.notes,db.sort,query,folder,area,filter,page,quick,tagFilter) {
        val words=query.trim().split(Regex("\\s+"))
        val filtered=db.notes.filter { n ->
            n.state==area && (folder.isEmpty()||n.folder==folder) &&
                (page!=2 || ((tagFilter=="" || tagFilter in n.labels) &&
                    words.all { word-> (listOf(n.title,n.body,n.folder)+n.labels).any { it.contains(word,true) } } &&
                    when(quick) {
                        1->n.pin
                        2->n.clips.isNotEmpty()
                        3->n.list && n.body.split('\n').withIndex().any { (i,text)->text.isNotBlank() && n.done.getOrNull(i)!=true }
                        else->true
                    })) &&
                when(filter){
                    1->!n.list
                    2->n.list
                    3->n.star
                    else->true
                }
        }
        when(db.sort){1->filtered.sortedBy { it.title.lowercase() };2->filtered.sortedBy { it.time };else->filtered.sortedByDescending { it.time }}
    }
    val showPins=page==0 && area=="" && folder=="" && filter==0 && selected.isEmpty()
    val (pins,rest)=remember(list,showPins) {
        if(showPins) list.partition { it.pin } else emptyList<Note>() to list
    }
    val grid=rememberLazyGridState()
    val columns=if(db.list)1 else if(LocalConfiguration.current.screenWidthDp>=680)3 else 2
    // Re-entering from the editor restores the saved grid position.
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(filter,quick,folder,area,query,tagFilter) {
        if(ready && grid.canScrollBackward)grid.animateScrollToItem(0)
        ready=true
    }
    LazyVerticalGrid(GridCells.Fixed(columns),state=grid,modifier=Modifier.testTag("grid-$page"),
        contentPadding=PaddingValues(start=16.dp,end=16.dp,bottom=104.dp),
        horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(if(db.list)3.dp else 7.dp)) {
        item(key="search",contentType="search",span={GridItemSpan(maxLineSpan)}) {
            Column(verticalArrangement=Arrangement.spacedBy(12.dp),modifier=Modifier.padding(bottom=6.dp)) {
                Row(Modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(Color(0xff36383b))
                    .then(if(page==0) Modifier.clickable { choose(-1) } else Modifier).padding(6.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp,44.dp).clip(segment(0,1)).background(MaterialTheme.colorScheme.primary),
                        contentAlignment=Alignment.Center){Glyph("search",24.dp,primaryInk)}
                    Spacer(Modifier.width(12.dp))
                    if(page==2) {
                        val request=remember { androidx.compose.ui.focus.FocusRequester() }
                        LaunchedEffect(searchActive){if(searchActive) request.requestFocus()}
                        androidx.compose.foundation.text.BasicTextField(query,search,Modifier.weight(1f).focusRequester(request),
                            singleLine=true,cursorBrush=SolidColor(Color.White),textStyle=LocalTextStyle.current.copy(color=Color.White,fontSize=16.sp),
                            decorationBox={inner-> Box {if(query=="")Text("Search notes",color=muted);inner()} })
                    } else Text("Search notes",Modifier.weight(1f),fontSize=16.sp,color=muted,fontWeight=FontWeight.Bold)
                    if(page==2 && query.isNotEmpty())RoundTool("x","Clear",Color.Transparent){search("")}
                    RoundTool("filter","Sort by",Color.Transparent,muted,action=sort)
                }
                FilterGroup(filter,choose)
                if(page==2) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    listOf("Pinned","Voice","Unfinished").forEachIndexed { i,label->
                        FilterChip(quick==i+1,{quick=if(quick==i+1)0 else i+1},{Text(label)},shape=CircleShape)
                    }
                    db.notes.flatMap { it.labels }.distinct().forEach { tag-> FilterChip(tagFilter==tag,{tagFilter=if(tagFilter==tag)"" else tag},{Text("#"+tag)},shape=CircleShape) }
                }
            }
        }
        if(pins.isNotEmpty()) item(key="shelf",contentType="shelf",span={GridItemSpan(maxLineSpan)}) {
            Column(Modifier.animateItem()){Deck(pins,options,hold,click)}
        }
        item(key="heading",contentType="heading",span={GridItemSpan(maxLineSpan)}) {
            Row(Modifier.fillMaxWidth().animateItem().heightIn(min=36.dp),verticalAlignment=Alignment.CenterVertically) {
                val label=when {
                    list.isEmpty()->"No matching notes"
                    page==2->"Results"
                    pins.isNotEmpty()->"Recent notes"
                    else->listOf("All notes","Text notes","Checklists","Starred","Pinned","Voice","Unfinished")[filter]
                }
                Text(label,Modifier.weight(1f),fontWeight=FontWeight.ExtraBold,fontSize=20.sp,letterSpacing=(-.4).sp)
                Row(Modifier.clip(CircleShape).clickable(onClick=sort).padding(6.dp),verticalAlignment=Alignment.CenterVertically) {
                    Glyph("sort",20.dp,muted)
                    Text(listOf("Edited","Title","Oldest")[db.sort],Modifier.padding(start=5.dp),color=muted,fontWeight=FontWeight.Bold,fontSize=14.sp)
                }
            }
        }
        itemsIndexed(rest,contentType={_,n->n.list},key={_,note->"note-"+note.id}) { i,n ->
            val first=if(i==0)25.dp else 7.dp
            val end=if(i==rest.lastIndex)25.dp else 7.dp
            val form=if(db.list)RoundedCornerShape(first,first,end,end) else RoundedCornerShape(24.dp)
            Box(Modifier.animateItem(fadeInSpec=null,placementSpec=bounce(),fadeOutSpec=null)) {
                NoteCard(n,n.id in selected,form,db.list,{hold(n)},{app.putNote(n.copy(star=!n.star,demo=false))},{click(n)})
            }
        }
    }
}
