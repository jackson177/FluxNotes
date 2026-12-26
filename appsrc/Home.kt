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

val ink = Color(0xff1c1c1e)
val panel = Color(0xff292b2e)
val rounded = RoundedCornerShape(26.dp)
val icons = Icons.Rounded
val tabs = listOf("Notes","Books","Search","Menu")
val glyphs = listOf(Icons.AutoMirrored.Rounded.StickyNote2,icons.AutoStories,icons.Search,icons.Menu)

@Composable fun Action(icon:ImageVector,name:String,click:()->Unit) {
    IconButton(onClick=click) { Icon(icon,name) }
}
@Composable fun Choices(title:String,options:List<String>,close:()->Unit,choose:(Int)->Unit) {
    ModalBottomSheet(onDismissRequest=close) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=24.dp)) {
            Text(title,style=MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            options.forEachIndexed { i,label ->
                Surface(onClick={ close();choose(i) },shape=RoundedCornerShape(16.dp),
                    color=MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier=Modifier.fillMaxWidth().padding(vertical=2.dp)) {
                    Text(label,Modifier.padding(17.dp),fontSize=18.sp)
                }
            }
        }
    }
}
@Composable fun Ask(title:String,initial:String?,close:()->Unit,accept:(String)->Unit) {
    var value by remember { mutableStateOf(initial.orEmpty()) }
    AlertDialog(onDismissRequest=close,title={Text(title)},text={
        if(initial!=null) OutlinedTextField(value,{value=it},singleLine=true)
    },confirmButton={TextButton({close();accept(value.trim())}){Text(if(initial==null)"Confirm" else "Save")}},
        dismissButton={TextButton(close){Text("Cancel")}})
}

@Composable fun Flux(app:Main,start:String?) {
    val db=app.db
    val accent=when(db.theme) {
        1 -> if(android.os.Build.VERSION.SDK_INT>=31) dynamicDarkColorScheme(app).primary else Color(0xffbbd1ff)
        2 -> Color(0xffcabafa)
        3 -> Color(0xff95dfc8)
        4 -> Color(0xffffc4ab)
        else -> Color(0xffc1cad6)
    }
    val font=remember { FontFamily(Font("font.ttf",app.assets)) }
    val colors=darkColorScheme(primary=accent,secondaryContainer=accent,onSecondaryContainer=ink,
        background=ink,surface=panel,onPrimary=ink,primaryContainer=accent,onPrimaryContainer=ink)
    MaterialTheme(colorScheme=colors) {
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=font)) {
            var editing by rememberSaveable { mutableStateOf(start) }
            val note=db.notes.find { it.id==editing }
            Box(Modifier.fillMaxSize().background(ink).safeDrawingPadding()) {
                // Do not sort the entire library behind every keystroke.
                val screens=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                if(note==null) screens.SaveableStateProvider("tabs") {
                    Home(app) { editing=it }
                }
                AnimatedVisibility(note!=null,enter=fadeIn(tween(180))+slideInVertically(tween(310)){it/6},
                    exit=fadeOut(tween(150))+slideOutVertically(tween(200)){it/8}) {
                    val last=remember { mutableStateOf(note) }
                    if(note!=null) SideEffect {last.value=note}
                    val shown=note ?: last.value ?: return@AnimatedVisibility
                    key(shown.id) { Editor(app,shown) { editing=null } }
                }
            }
            app.pending?.let { incoming ->
                Ask("Import ${incoming.notes.size} new notes? Existing notes stay unchanged.",null,{app.pending=null}) {
                    app.change(app.db.merge(incoming))
                }
            }
        }
    }
}

@Composable fun Home(app:Main,open:(String)->Unit) {
    val db=app.db
    val pager=rememberPagerState { tabs.size }
    val scope=rememberCoroutineScope()
    var folder by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(setOf<String>()) }
    val tab=pager.currentPage
    val keyboard=LocalFocusManager.current
    fun go(i:Int) {
        keyboard.clearFocus()
        if(db.haptics) app.window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        folder="";area="";selected=emptySet();filter=0
        scope.launch { pager.animateScrollToPage(i,animationSpec=tween(340,easing=FastOutSlowInEasing)) }
    }
    LaunchedEffect(pager.settledPage) { keyboard.clearFocus();selected=emptySet(); if(pager.settledPage!=0){area="";folder=""} }
    BackHandler(tab!=0 || folder!="" || area!="" || selected.isNotEmpty() || filter!=0) {
        if(selected.isNotEmpty()) selected=emptySet() else go(0)
    }
    fun create(n:Note) { app.newDraft=n.id;app.putNote(n);open(n.id) }
    fun batch(transform:(Note)->Note) {
        app.change(db.copy(notes=db.notes.map { if(it.id in selected) transform(it).copy(demo=false) else it }))
        selected=emptySet()
    }
    fun select(n:Note) { selected=if(n.id in selected) selected-n.id else selected+n.id }
    Scaffold(containerColor=ink,bottomBar={
        val progress=pager.currentPage+pager.currentPageOffsetFraction
        Box(Modifier.fillMaxWidth().background(panel).padding(vertical=8.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val slot=maxWidth/4
                val stretch=sin(PI*(progress-progress.toInt())).toFloat()
                val pill=64.dp+12.dp*stretch
                Box(Modifier.offset(x=slot*(progress+.5f)-pill/2).size(pill,32.dp)
                    .clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
            Row {
                tabs.forEachIndexed { i,t ->
                    val amount=(1f-abs(progress-i)).coerceIn(0f,1f)
                    Column(Modifier.weight(1f).clip(rounded).clickable { go(i) },
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.height(32.dp),contentAlignment=Alignment.Center) {
                            Icon(glyphs[i],null,Modifier.size((21+amount*3).dp),
                                tint=androidx.compose.ui.graphics.lerp(Color.White,ink,amount))
                        }
                        Text(t,fontSize=13.sp,fontWeight=if(tab==i) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    },floatingActionButton={
        AnimatedVisibility(visible=tab==0 && area=="" && selected.isEmpty(),
            enter=fadeIn()+scaleIn(initialScale=.84f),exit=fadeOut()+scaleOut(targetScale=.84f)) {
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                ExtendedFloatingActionButton(onClick={create(Note(folder=folder))},icon={Icon(icons.Add,null)},
                    text={Text("New note")},shape=RoundedCornerShape(24.dp,6.dp,6.dp,24.dp))
                FloatingActionButton(onClick={dialog="Create"},shape=RoundedCornerShape(6.dp,24.dp,24.dp,6.dp)) {
                    Icon(icons.ExpandMore,"Templates")
                }
            }
        }
    }) { inset ->
        Column(Modifier.padding(inset)) {
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                if(selected.isNotEmpty() || folder!="" || area!="") Action(icons.Close,"Close"){go(0)}
                else Icon(icons.Lightbulb,null,Modifier.padding(8.dp),tint=if(db.mono) MaterialTheme.colorScheme.primary else Color(0xffffcb38))
                val heading=when {
                    selected.isNotEmpty()->"${selected.size} selected"
                    tab==0 -> area.ifEmpty { folder.ifEmpty { "flux notes" } }
                    else -> tabs[tab]
                }
                AnimatedContent(targetState=heading,modifier=Modifier.weight(1f),label="Section title",
                    transitionSpec={
                        (fadeIn(tween(190,70))+slideInVertically(tween(260)){it/3}) togetherWith
                            (fadeOut(tween(120))+slideOutVertically(tween(140)){-it/3})
                    }) { title->
                        Text(title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Bold,fontSize=26.sp)
                    }
                if(selected.isNotEmpty()) Action(icons.MoreVert,"Actions"){dialog="Selection"}
                else {
                    if(tab==0||tab==2) {
                        Action(if(db.list) icons.GridView else Icons.AutoMirrored.Rounded.ViewList,"Change layout"){app.change(db.copy(list=!db.list))}
                        Action(Icons.AutoMirrored.Rounded.Sort,"Sort"){dialog="Sort"}
                    }
                    Avatar(app){dialog="Profile"}
                }
            }
            HorizontalPager(state=pager,modifier=Modifier.fillMaxSize(),verticalAlignment=Alignment.Top) { page ->
                Box(Modifier.fillMaxSize().graphicsLayer {
                    val strength=1f-abs(pager.getOffsetDistanceInPages(page)).coerceIn(0f,1f)
                    alpha=.45f+.55f*strength
                    scaleX=.96f+.04f*strength;scaleY=scaleX
                }) {
                    when(page) {
                        1 -> Books(app) { go(0);folder=it }
                        3 -> Settings(app,{dialog="Profile"}) { go(0);area=it }
                        else -> NotesPage(app,page,if(page==0)folder else "",if(page==0)area else "",
                            query,{query=it},filter,{if(it<0) go(2) else filter=it},selected,{select(it)}) {
                            if(selected.isNotEmpty() || it.state!="") select(it) else open(it.id)
                        }
                    }
                }
            }
        }
    }
    val close={dialog=""}
    when(dialog) {
        "Profile"->Profile(app,close)
        "Sort"->Choices("Sort by",listOf("Last edited","Title","Oldest first"),close){app.change(db.copy(sort=it))}
        "Create"->Choices("New note",listOf("Blank note","Checklist","Journal","Meeting notes","Packing list","Voice note"),close) {
            val n=when(it) {
                1->Note(list=true,color=3)
                2->Note(title=java.time.LocalDate.now().toString(),body="Today I noticed…\n\nOne thing I enjoyed…\n\nTomorrow…",color=2)
                3->Note(title="Meeting notes",body="Attendees\n\nAgenda\n\nDecisions\n\nNext steps",color=1)
                4->Note(title="Packing list",body="ID and tickets\nCharger\nToiletries\nHeadphones",list=true,color=5)
                else->Note()
            }.copy(folder=folder)
            create(n)
            if(it==5) app.record(n.id)
        }
        "Selection" -> Choices("Selected notes",when(area) {
            "Trash"->listOf("Restore","Delete permanently")
            "Archive"->listOf("Restore","Move to trash")
            else->listOf("Pin or unpin","Star or unstar","Move to notebook","Archive","Move to trash","Duplicate")
        },close) { i->
            when {
                area!="" && i==0->batch { it.copy(state="") }
                area=="Trash"->dialog="Erase"
                area=="Archive" || i==4->batch { it.copy(state="Trash") }
                i==0->batch { it.copy(pin=!it.pin) }
                i==1->batch { it.copy(star=!it.star) }
                i==2->dialog="Move"
                i==3->batch { it.copy(state="Archive") }
                else->{
                    val copies=db.notes.filter { it.id in selected }.map { it.copy(id=id(),demo=false,keep="",time=System.currentTimeMillis()) }
                    app.change(db.copy(notes=copies+db.notes));selected=emptySet()
                }
            }
        }
        "Move"->Choices("Move to",listOf("No notebook")+db.books,close){i->batch { it.copy(folder=db.books.getOrNull(i-1).orEmpty()) }}
        "Erase"->Ask("Permanently delete ${selected.size} notes and their recordings?",null,close){
            val remain=db.notes.filterNot { it.id in selected }
            app.change(db.copy(notes=remain))
            (db.notes.flatMap { it.clips }.toSet()-remain.flatMap { it.clips }.toSet()).forEach { app.discard(it) }
            selected=emptySet()
        }
    }
}
