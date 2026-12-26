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
import androidx.compose.ui.layout.onSizeChanged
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

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign

val dock=Color(0xff25272a)
val muted=Color(0xffc0c4ca)
val container=Color(0xff2e3033)
val soft=Color(0x13ffffff)
val pillDark=Color(0x9410131d)
val primaryInk=Color(0xff202730)
fun <T> bounce()=spring<T>(dampingRatio=.69f,stiffness=460f)

@Composable fun Glyph(name:String,dimension:Dp=23.dp,tint:Color=LocalContentColor.current,solid:Boolean=false) {
    val path=remember(name){glyphPath(name)}
    Canvas(Modifier.size(dimension)) {
        val factor=size.minDimension/(if(name=="bulb")150f else 24f)
        scale(factor,Offset.Zero) {
            if(name=="bulb")translate(-60f,-60f){drawPath(path,tint)}
            else {
                if(solid || name.startsWith("filled")) drawPath(path,tint)
                if(!name.startsWith("filled"))drawPath(path,tint,style=Stroke(if(name=="more")4f else 2f,
                    cap=StrokeCap.Round,join=StrokeJoin.Round))
            }
        }
    }
}
@Composable fun Modifier.pressable(label:String,enabled:Boolean=true,selected:Boolean?=null,
    hold:(()->Unit)?=null,action:()->Unit):Modifier {
    val source=remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val factor by animateFloatAsState(if(down).93f else 1f,bounce(),label="Press")
    return this.graphicsLayer { scaleX=factor;scaleY=factor }
        .semantics { if(label.isNotEmpty())contentDescription=label;if(selected!=null)this.selected=selected }
        .combinedClickable(source,LocalIndication.current,enabled=enabled,role=Role.Button,onLongClick=hold,onClick=action)
}
@Composable fun RoundTool(name:String,label:String,bg:Color=soft,fg:Color=Color.White,
    size:Dp=43.dp,filled:Boolean=false,action:()->Unit) {
    val surface by animateColorAsState(bg,bounce(),label="Tool tint")
    Box(Modifier.size(size).clip(CircleShape).background(surface).pressable(label,action=action),contentAlignment=Alignment.Center) {
        Glyph(name,minOf(24.dp,size*.60f),fg,filled)
    }
}
fun segment(i:Int,last:Int)=RoundedCornerShape(if(i==0)30.dp else 8.dp,if(i==last)30.dp else 8.dp,
    if(i==last)30.dp else 8.dp,if(i==0)30.dp else 8.dp)

@Composable fun FilterGroup(value:Int,choose:(Int)->Unit) {
    val accent=MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(container).padding(5.dp),
        horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        listOf("All","Notes","Lists","Starred").forEachIndexed { i,label->
            val active=value==i
            val bg by animateColorAsState(if(active)accent else Color(0xff3c3e41),bounce(),label="Filter")
            val zoom by animateFloatAsState(if(active)1f else .975f,bounce(),label="Filter scale")
            Box(Modifier.weight(1f).heightIn(min=41.dp).graphicsLayer { scaleY=zoom }.clip(segment(i,3))
                .background(bg).pressable("",selected=active){choose(i)},contentAlignment=Alignment.Center) {
                Text(label,fontSize=14.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis,
                    color=if(active)primaryInk else Color.White)
            }
        }
    }
}
private fun pillWidth(position:Float)=(64f+16f*abs(sin(position*PI)).toFloat()).dp
internal fun pillCovers(position:Float,index:Int,slotDp:Float):Boolean =
    abs(position-index)*slotDp < minOf(slotDp/2,pillWidth(position).value/2)

@Composable fun Navigation(pager:PagerState,go:(Int)->Unit) {
    val names=listOf("note","folder","search","menu")
    val accent=MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().background(dock).navigationBarsPadding().padding(4.dp,9.dp,4.dp,12.dp)) {
        // Draw from the live pager offset without measuring the bar on every frame.
        Canvas(Modifier.fillMaxWidth().height(33.dp)) {
            val position=pager.currentPage+pager.currentPageOffsetFraction
            val centerX=size.width*(position+.5f)/tabs.size
            val x=if(layoutDirection==LayoutDirection.Rtl) size.width-centerX else centerX
            val width=pillWidth(position).toPx()
            drawRoundRect(accent.copy(alpha=.17f),Offset(x-width/2,0f),
                Size(width,size.height),CornerRadius(size.height/2))
        }
        Row(Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { i,label->
                var slot by remember { mutableFloatStateOf(0f) }
                val density=LocalDensity.current
                val active by remember(pager,density,i) {
                    derivedStateOf {
                        val position=pager.currentPage+pager.currentPageOffsetFraction
                        if(slot==0f) i==pager.settledPage
                        else pillCovers(position,i,slot)
                    }
                }
                val interaction=remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(when {pressed->.92f;active->1.08f;else->1f},bounce(),label="Tab icon")
                Column(Modifier.weight(1f).onSizeChanged { slot=it.width/density.density }.clip(rounded).selectable(i==pager.settledPage,interaction,null,role=Role.Tab){go(i)},
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.testTag(if(active)"solid-$i" else "outline-$i").height(33.dp).graphicsLayer { scaleX=scale;scaleY=scale },contentAlignment=Alignment.Center) {
                        Glyph(if(active)"filled$i" else names[i],23.dp,if(active)accent else muted)
                    }
                    Text(label,Modifier.padding(top=3.dp),color=if(active)Color.White else muted,fontSize=13.sp,
                        fontWeight=FontWeight.Bold,lineHeight=16.sp)
                }
            }
        }
    }
}
