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

@Composable fun Avatar(app:Main,click:()->Unit) {
    val photo=remember(app.portrait) { runCatching {
        require(app.portrait.isNotEmpty())
        val bytes=android.util.Base64.decode(app.portrait,0)
        android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.asImageBitmap()
    }.getOrNull() }
    val ring by animateColorAsState(MaterialTheme.colorScheme.primary,tween(200),label="Profile accent")
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel="Profile",onClick=click)
        .border(2.dp,ring,CircleShape).padding(4.dp).clip(CircleShape).background(Color(0xff43464b)),
        contentAlignment=Alignment.Center) {
        if(photo!=null) Image(photo,"Profile",Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
        else Text("F",color=Color.White,fontWeight=FontWeight.Bold,fontSize=20.sp)
    }
}
@Composable fun Profile(app:Main,close:()->Unit) {
    Choices("Profile & header",listOf("Choose picture","Remove picture","Themed bulb · "+if(app.db.mono)"On" else "Off"),close) {
        when(it) {
            0->app.pick(3)
            1->{app.store.edit().remove("photo").apply();app.photoChanged()}
            else->app.change(app.db.copy(mono=!app.db.mono))
        }
    }
}
@Composable fun Setting(title:String,detail:String="",click:()->Unit) {
    Surface(onClick=click,shape=RoundedCornerShape(18.dp),color=panel,modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title,fontSize=18.sp,fontWeight=FontWeight.Bold)
            if(detail!="")Text(detail,color=MaterialTheme.colorScheme.primary,fontSize=14.sp)
        }
    }
}
private fun noteCount(n:Int)=if(n==1) "1 note" else "$n notes"
@Composable fun Books(app:Main,open:(String)->Unit) {
    val db=app.db
    var target by remember { mutableStateOf("") }
    var dialog by remember { mutableStateOf("") }
    val close={dialog=""}
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Button({target="";dialog="Name"}) {Text("New notebook")}
        db.books.forEach { name ->
            Row(verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)){Setting(name,noteCount(db.notes.count { it.folder==name && it.state=="" })){open(name)}}
                Action(icons.MoreVert,"Manage $name"){target=name;dialog="Manage"}
            }
        }
    }
    when(dialog){
        "Manage"->Choices(target,listOf("Rename","Remove notebook"),close){dialog=if(it==0)"Name" else "Remove"}
        "Remove"->Ask("Remove $target and keep its notes?",null,close){app.change(db.rename(target,""))}
        "Name"->Ask("Notebook name",target,close){
            if(it.isBlank()||it in db.books) app.message("Choose a unique name")
            else app.change(if(target=="") db.copy(books=db.books+it) else db.rename(target,it))
        }
    }
}
@Composable fun Settings(app:Main,profile:()->Unit,open:(String)->Unit) {
    val db=app.db
    val themes=listOf("Flux silver","Wallpaper","Lavender","Mint","Peach")
    var dialog by remember { mutableStateOf("") }
    val close={dialog=""}
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        for(area in listOf("Archive","Trash")) Setting(area,noteCount(db.notes.count { it.state==area })){open(area)}
        Text("Appearance",Modifier.padding(8.dp))
        Setting("Profile & header",click=profile)
        Setting("Palette",themes[db.theme]){dialog="Theme"}
        Setting("Tint editor controls",if(db.tint)"On" else "Off"){app.change(db.copy(tint=!db.tint))}
        Setting("Haptic feedback",if(db.haptics)"On" else "Off"){app.change(db.copy(haptics=!db.haptics))}
        Text("On this device",Modifier.padding(8.dp))
        Setting("Import Google Keep","Choose a Takeout ZIP or a Keep JSON file"){app.pick(4)}
        Setting("Import backup","Keep existing notes and add missing ones"){app.file(false)}
        Setting("Export backup","Unencrypted ZIP including voice notes, history and trash"){app.backup()}
        if(db.notes.any { it.demo }) Setting("Remove examples"){dialog="Remove"}
        Text("Flux Notes 2.1 · Stored locally",Modifier.padding(12.dp))
    }
    when(dialog){
        "Theme"->Choices("Palette",themes,close){app.change(db.copy(theme=it))}
        "Remove"->Ask("Remove unedited examples?",null,close){app.change(db.copy(notes=db.notes.filterNot { it.demo }))}
    }
}
