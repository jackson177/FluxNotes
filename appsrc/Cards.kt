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

@Composable fun Artwork(index:Int,color:Int,modifier:Modifier) {
    val accent=palette[color].second
    Canvas(modifier) {
        val r=size.minDimension*.44f
        val c=center
        val stroke=Stroke(r*.14f,cap=StrokeCap.Round)
        fun point(i:Int,count:Int,rad:Float):Offset {
            val a=(i*2*PI/count-PI/2).toFloat()
            return c+Offset(cos(a)*rad,sin(a)*rad)
        }
        fun star(count:Int,depth:Float) {
            val path=Path()
            repeat(count*2) {
                val p=point(it,count*2,if(it%2==0)r else r*depth)
                if(it==0) path.moveTo(p.x,p.y) else path.lineTo(p.x,p.y)
            }
            path.close()
            drawPath(path,accent)
        }
        when(index) {
            0,1,9,15 -> {
                val count=listOf(6,9,4,12)[listOf(0,1,9,15).indexOf(index)]
                repeat(count) { drawCircle(accent,r*(if(count==4).48f else .34f),point(it,count,.56f*r)) }
                drawCircle(palette[color].first,r*.26f)
            }
            2,11,16 -> star(if(index==2)8 else if(index==11)4 else 15,if(index==16).69f else .36f)
            3,7,17 -> repeat(4) {
                val d=r*(1-it*.23f)
                rotate(if(index==17)it*32f else 0f) {
                    drawArc(accent,if(index==3)180f else 25f,if(index==3)180f else 300f,false,
                        c-Offset(d,d),Size(d*2,d*2),style=stroke)
                }
            }
            6 -> {
                val p=Path()
                p.moveTo(c.x,c.y+r*.87f)
                for(k in listOf(-1,1)) {
                    p.moveTo(c.x,c.y+r*.87f)
                    p.cubicTo(c.x+k*r*2,c.y-r*.5f,c.x+k*r*.6f,c.y-r*1.35f,c.x,c.y-r*.45f)
                    p.close()
                }
                drawPath(p,accent)
            }
            8,10,12 -> repeat(if(index==12)3 else 2) {
                rotate(if(index==12)60f*it else -30f) {
                    val x=if(index==12)0f else (it-.5f)*r*.85f
                    drawOval(accent,c+Offset(x-r*.4f,-r*.78f),Size(.8f*r,1.56f*r),
                        style=if(index==10)Fill else stroke)
                }
            }
            14 -> repeat(9) {
                val p=c+Offset((it%3-1)*r*.61f,(it/3-1)*r*.61f)
                drawRoundRect(accent.copy(alpha=if(it%2==0)1f else .45f),p-Offset(.27f*r,.27f*r),
                    Size(.54f*r,.54f*r),CornerRadius(.17f*r))
            }
            else -> {
                val count=if(index==5)12 else if(index==13)3 else 7
                repeat(count) { rotate(if(index==13)0f else it*360f/count) {
                    val y=(it-1)*r*.5f
                    if(index==13) drawLine(accent,c+Offset(-r,y),c+Offset(r,y),stroke.width,StrokeCap.Round)
                    else drawLine(accent,c+Offset(0f,-.4f*r),c+Offset(if(index==4).48f*r else 0f,-r),stroke.width,StrokeCap.Round)
                } }
            }
        }
    }
}

fun Modifier.paper(n:Note)=drawBehind {
    val tint=palette[n.color].second.copy(alpha=.10f)
    val step=22.dp.toPx()
    if(n.paper==5) drawCircle(tint,size.width*.65f,Offset.Zero)
    if(n.paper==0 || n.paper==5) return@drawBehind
    var y=0f
    while(y<size.height) {
        if(n.paper in listOf(1,3,6)) drawLine(tint,Offset(0f,y),Offset(size.width,y),if(n.paper==6) step/2 else 1f)
        if(n.paper==2) {
            var x=0f
            while(x<size.width){drawCircle(tint,1.dp.toPx(),Offset(x,y));x+=step}
        }
        y+=step
    }
    var x= -size.height
    while(x<size.width+size.height) {
        if(n.paper in listOf(1,6)) drawLine(tint,Offset(x,0f),Offset(x,size.height),if(n.paper==6) step/2 else 1f)
        if(n.paper==4 || n.paper==7) drawLine(tint,Offset(x,0f),Offset(x-size.height,size.height))
        if(n.paper==7) drawLine(tint,Offset(x,0f),Offset(x+size.height,size.height))
        x+=step
    }
}

@Composable fun NoteCard(n:Note,hero:Boolean,on:Boolean,hold:()->Unit,click:()->Unit) {
    val (bg,tone)=palette[n.color]
    val tint by animateColorAsState(if(on) tone.copy(alpha=.45f) else bg,label="Selection")
    Column(Modifier.fillMaxWidth().clip(rounded).background(tint).paper(n)
        .combinedClickable(onClick=click,onLongClick=hold).padding(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            if(on) Icon(icons.CheckCircle,"Selected")
            if(hero) Icon(icons.PushPin,"Pinned",tint=tone)
            if(n.clips.isNotEmpty())Icon(icons.Mic,"Audio",tint=tone)
            if(n.star)Icon(icons.Star,"Starred",tint=tone)
            Spacer(Modifier.weight(1f))
            if(hero||n.cover>=0) Artwork(if(n.cover<0)n.color else n.cover,n.color,Modifier.size(if(hero)80.dp else 60.dp))
        }
        Text(n.title.ifBlank { if(n.list)"Checklist" else "Untitled" },fontWeight=FontWeight.Bold,
            fontSize=if(hero)24.sp else 18.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        if(!hero && n.body.isNotBlank()) Text(if(n.list)n.body.lineSequence().take(4).mapIndexed { i,s ->
            (if(n.done.getOrNull(i)==true)"☑ " else "☐ ")+s }.joinToString("\n") else n.body,
            maxLines=4,overflow=TextOverflow.Ellipsis)
        val date=remember(n.time){java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(n.time))}
        Text(listOf(n.folder,date).filter { it!="" }.joinToString(" · "),color=tone,fontSize=12.sp,maxLines=1)
    }
}

@Composable fun NotesPage(app:Main,page:Int,folder:String,area:String,query:String,search:(String)->Unit,
    filter:Int,choose:(Int)->Unit,selected:Set<String>,hold:(Note)->Unit,click:(Note)->Unit) {
    val db=app.db
    val list=remember(db.notes,db.sort,query,folder,area,filter,page) {
        val filtered=db.notes.filter { n ->
            n.state==area && (folder.isEmpty()||n.folder==folder) &&
                (page!=2||query.isBlank()||listOf(n.title,n.body,n.folder).plus(n.labels).any { it.contains(query,true) }) &&
                when(filter){
                    1->!n.list
                    2->n.list
                    3->n.star
                    4->n.pin
                    5->n.clips.isNotEmpty()
                    6->n.list && n.body.split('\n').indices.any { n.done.getOrNull(it)!=true }
                    else->true
                }
        }
        when(db.sort){1->filtered.sortedBy { it.title.lowercase() };2->filtered.sortedBy { it.time };else->filtered.sortedByDescending { it.time }}
    }
    val pins=list.filter { page==0 && area=="" && it.pin }
    val grid=rememberLazyGridState()
    LaunchedEffect(filter,folder,area,query){grid.scrollToItem(0)}
    LazyVerticalGrid(if(db.list) GridCells.Fixed(1) else GridCells.Adaptive(148.dp),state=grid,
        contentPadding=PaddingValues(start=14.dp,end=14.dp,bottom=96.dp),
        horizontalArrangement=Arrangement.spacedBy(9.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item(span={GridItemSpan(maxLineSpan)}) {
            Column {
                if(page==2) OutlinedTextField(query,search,Modifier.fillMaxWidth(),placeholder={Text("Search notes and tags")},
                    leadingIcon={Icon(icons.Search,null)},singleLine=true,shape=CircleShape)
                else Surface(onClick={choose(-1)},shape=CircleShape,color=Color(0xff36383b)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Icon(icons.Search,null);Text("Search notes")
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    listOf("All","Notes","Lists","Starred","Pinned","Audio","Unfinished").forEachIndexed { i,label->
                        FilterChip(filter==i,{choose(i)},{Text(label)},shape=CircleShape)
                    }
                }
                if(page==2) Row(Modifier.horizontalScroll(rememberScrollState())) {
                    db.notes.flatMap { it.labels }.distinct().forEach { tag-> TextButton({search(tag)}){Text("#"+tag)} }
                }
            }
        }
        if(pins.isNotEmpty()) item(span={GridItemSpan(maxLineSpan)}) {
            val rail=rememberPagerState { pins.size }
            Column {
                HorizontalPager(state=rail,pageSpacing=10.dp,contentPadding=PaddingValues(end=if(pins.size>1)42.dp else 0.dp)) { i ->
                    val n=pins[i]
                    NoteCard(n,true,n.id in selected,{hold(n)},{click(n)})
                }
                if(pins.size>1) Text("${rail.currentPage+1} / ${pins.size}",Modifier.align(Alignment.CenterHorizontally),fontSize=12.sp)
            }
        }
        item(span={GridItemSpan(maxLineSpan)}) {
            Text(if(list.isEmpty()) "No matching notes" else if(pins.isEmpty()) "${list.size} notes" else "Other notes",
                fontWeight=FontWeight.Bold,fontSize=19.sp)
        }
        items(list.filterNot { page==0 && area=="" && it.pin },key={it.id}) { n ->
            Box(Modifier.animateItem()) { NoteCard(n,false,n.id in selected,{hold(n)},{click(n)}) }
        }
    }
}
