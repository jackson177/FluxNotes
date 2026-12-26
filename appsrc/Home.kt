@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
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
import androidx.compose.ui.input.nestedscroll.*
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
    val font=remember {
        FontFamily(listOf(500,600,700,800,900).map { weight->
            Font("font.ttf",app.assets,weight=FontWeight(weight),
                variationSettings=FontVariation.Settings(FontVariation.weight(weight)))
        })
    }
    val colors=darkColorScheme(primary=accent,secondaryContainer=accent,onSecondaryContainer=ink,
        background=ink,surface=panel,onPrimary=ink,primaryContainer=accent,onPrimaryContainer=ink)
    MaterialTheme(colorScheme=colors,typography=Typography(bodyLarge=androidx.compose.ui.text.TextStyle(fontFamily=font,fontWeight=FontWeight.Medium,fontSize=16.sp),labelLarge=androidx.compose.ui.text.TextStyle(fontFamily=font,fontWeight=FontWeight.Bold,fontSize=16.sp))) {
        CompositionLocalProvider(LocalContentColor provides Color.White,LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=font)) {
            var editing by rememberSaveable { mutableStateOf(start) }
            val note=db.notes.find { it.id==editing }
            Box(Modifier.fillMaxSize().background(ink)) {
                // Do not sort the entire library behind every keystroke.
                val screens=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                val scene=updateTransition(note!=null,label="Note scene")
                val depth=scene.animateFloat(transitionSpec={ tween(265,easing=FastOutSlowInEasing) },
                    label="Library depth") { if(it) 1f else 0f }
                // Keep the library in place until the editor covers it completely.
                if(!scene.currentState || !scene.targetState) screens.SaveableStateProvider("tabs") {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        scaleX=1f-.032f*depth.value
                        scaleY=scaleX
                        alpha=1f-.24f*depth.value
                    }.statusBarsPadding().displayCutoutPadding().imePadding()) { Home(app) { editing=it } }
                }
                val pivot=TransformOrigin(.5f,.67f)
                scene.AnimatedVisibility(visible={it},
                    enter=fadeIn(tween(160))+slideInVertically(tween(285,easing=FastOutSlowInEasing)){it/22}+
                        scaleIn(tween(285,easing=FastOutSlowInEasing),.94f,pivot),
                    exit=fadeOut(tween(165,55))+slideOutVertically(tween(225)){it/22}+
                        scaleOut(tween(225),.94f,pivot)) {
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

// Keep Scaffold's FAB slot constant. Only the two surfaces inside it move.
@Composable private fun CreateButton(compact:Boolean,menu:Boolean,create:()->Unit,templates:()->Unit) {
    val fraction by animateFloatAsState(if(compact)0f else 1f,
        spring(dampingRatio=1f,stiffness=620f,visibilityThreshold=.002f),label="Create width")
    val angle by animateFloatAsState(if(menu)180f else 0f,bounce(),label="Template arrow")
    val color=MaterialTheme.colorScheme.primary
    val outer=(18f+6f*fraction).dp
    val inner=(18f-12f*fraction).dp
    val labelWidth=with(LocalDensity.current){ (92f*fontScale.coerceIn(1f,1.6f)).dp }
    Box(Modifier.width(116.dp+labelWidth).height(56.dp).testTag("create-group"),contentAlignment=Alignment.CenterEnd) {
        if(fraction>0f) {
            Surface(onClick=templates,enabled=!compact,shape=RoundedCornerShape(6.dp,24.dp,24.dp,6.dp),
                color=color,modifier=Modifier.size(56.dp).graphicsLayer { alpha=fraction }) {
                Box(contentAlignment=Alignment.Center) {
                    Icon(icons.ExpandMore,"Templates",Modifier.graphicsLayer { rotationZ=angle })
                }
            }
        }
        Surface(onClick=create,color=color,shape=RoundedCornerShape(outer,inner,inner,outer),
            modifier=Modifier.offset(x=(-60).dp*fraction).width(56.dp+labelWidth*fraction)
                .height(56.dp).testTag("create-note")) {
            Box(contentAlignment=Alignment.CenterStart) {
                Box(Modifier.size(56.dp),contentAlignment=Alignment.Center) {
                    Icon(icons.Add,if(compact)"New note" else null)
                }
                if(fraction>0f) Text("New note",Modifier.offset(x=56.dp).wrapContentWidth(Alignment.Start,unbounded=true).width(labelWidth)
                    .graphicsLayer { alpha=((fraction-.5f)*2f).coerceIn(0f,1f) },
                    fontWeight=FontWeight.ExtraBold,fontSize=17.sp,maxLines=1,softWrap=false)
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
    var compact by rememberSaveable(tab,filter,area,folder) { mutableStateOf(false) }
    val threshold=with(LocalDensity.current){6.dp.toPx()}
    val scroll=remember(tab,filter,area,folder,threshold) {
        object:NestedScrollConnection {
            var travel=0f
            override fun onPreScroll(available:Offset,source:NestedScrollSource):Offset {
                if(source==NestedScrollSource.UserInput && available.y>0f) {
                    travel=0f
                    compact=false
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource):Offset {
                if(source==NestedScrollSource.UserInput && consumed.y<0f && !compact) {
                    travel-=consumed.y
                    if(travel>=threshold) compact=true
                }
                return Offset.Zero
            }
        }
    }
    val keyboard=LocalFocusManager.current
    fun go(i:Int) {
        keyboard.clearFocus()
        if(db.haptics) app.window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        folder="";area="";selected=emptySet();filter=0
        scope.launch { pager.animateScrollToPage(i,animationSpec=spring(dampingRatio=.85f,stiffness=410f)) }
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
    Scaffold(containerColor=ink,contentWindowInsets=WindowInsets(0,0,0,0),bottomBar={
        Navigation(pager,::go)
    },floatingActionButton={
        AnimatedVisibility(visible=tab==0 && area=="" && selected.isEmpty(),
            enter=fadeIn()+scaleIn(animationSpec=bounce(),initialScale=.84f),exit=fadeOut()+scaleOut(targetScale=.84f)) {
            CreateButton(compact,dialog=="Create",{create(Note(folder=folder))},{dialog="Create"})
        }
    }) { inset ->
        Column(Modifier.padding(inset)) {
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically) {
                if(selected.isNotEmpty() || folder!="" || area!="") Action(icons.Close,"Close"){go(0)}
                else if(tab==0) {
                    Glyph("bulb",38.dp,if(db.mono) MaterialTheme.colorScheme.primary else Color(0xffffcb38))
                    Spacer(Modifier.width(9.dp))
                }
                val heading=when {
                    selected.isNotEmpty()->"${selected.size} selected"
                    tab==0 -> area.ifEmpty { folder.ifEmpty { "flux notes" } }
                    tab==1 -> "Notebooks"
                    else -> tabs[tab]
                }
                AnimatedContent(targetState=heading,modifier=Modifier.weight(1f),label="Section title",
                    transitionSpec={
                        (fadeIn(tween(190,70))+slideInVertically(tween(260)){it/3}) togetherWith
                            (fadeOut(tween(120))+slideOutVertically(tween(140)){-it/3})
                    }) { title->
                        Text(title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Black,fontSize=29.sp,letterSpacing=(-1.15).sp)
                    }
                if(selected.isNotEmpty()) Action(icons.MoreVert,"Actions"){dialog="Selection"}
                else {
                    if(tab==0||tab==2) {
                        RoundTool(if(db.list)"grid" else "menu","Change layout",container,muted){app.change(db.copy(list=!db.list))}
                        Spacer(Modifier.width(11.dp))
                    }
                    Avatar(app){dialog="Profile"}
                }
            }
            HorizontalPager(state=pager,modifier=Modifier.fillMaxSize(),verticalAlignment=Alignment.Top) { page ->
                Box(Modifier.fillMaxSize().then(if(page==0) Modifier.nestedScroll(scroll) else Modifier).graphicsLayer {
                    val strength=1f-abs(pager.getOffsetDistanceInPages(page)).coerceIn(0f,1f)
                    alpha=.45f+.55f*strength
                    scaleX=.96f+.04f*strength;scaleY=scaleX
                }) {
                    when(page) {
                        1 -> Books(app) { go(0);folder=it }
                        3 -> Settings(app,{dialog="Profile"}) { go(0);area=it }
                        else -> NotesPage(app,page,if(page==0)folder else "",if(page==0)area else "",
                            query,{query=it},pager.settledPage==2 && !pager.isScrollInProgress,{dialog="Sort"},{selected=setOf(it.id);dialog="Selection"},filter,{if(it<0) go(2) else filter=it},selected,{select(it)}) {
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
