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

import androidx.compose.ui.draw.drawBehind

// Same cover IDs, colors and coordinate spaces as the 1.4.1 artwork.
private val highlights = listOf(0xffbba4,0xffe490,0xc6f6d5,0xffcead,0xffd583,0xffbcad,
    0xffc88e,0x9cf3cf,0xffaf95,0xffe48d,0xffe6ab,0xfde093,0xffbfca,0xfff19d,0xffaf94,
    0xffbe85,0xc4f6a1,0xfcadcf).map { Color(it or 0xff000000.toInt()) }
private const val sparkle="M0 -24 Q3 -4 24 0 Q3 4 0 24 Q-3 4 -24 0 Q-3 -4 0 -24"
private fun DrawScope.line(d:String,c:Color,w:Float)=drawPath(curve(d),c,
    style=Stroke(w,cap=StrokeCap.Round,join=StrokeJoin.Round))
private fun DrawScope.dot(x:Number,y:Number,r:Number,c:Color)=drawCircle(c,r.toFloat(),Offset(x.toFloat(),y.toFloat()))
private fun DrawScope.pill(x:Int,y:Int,w:Int,h:Int,r:Int,c:Color)=
    drawRoundRect(c,Offset(x.toFloat(),y.toFloat()),Size(w.toFloat(),h.toFloat()),CornerRadius(r.toFloat()))
private fun DrawScope.spin(count:Int,block:DrawScope.(Int)->Unit) {
    repeat(count) { i-> rotate(360f*i/count,Offset.Zero){block(i)} }
}
private fun DrawScope.flash(x:Float,y:Float,k:Float,c:Color) {
    translate(x,y){scale(k,Offset.Zero){drawPath(curve(sparkle),c)}}
}
private fun DrawScope.burst(k:Int,inner:Int,outer:Int,c:Color) {
    val d=buildString {
        repeat(2*k) { i->
            val r=if(i%2==0)outer else inner
            val a=i*PI/k
            append(if(i==0)"M" else "L")
            append(round(r*cos(a)*100)/100);append(" ");append(round(r*sin(a)*100)/100)
        }
        append("Z")
    }
    drawPath(curve(d),c)
}
private fun DrawScope.motif(k:Int,color:Int) {
    val (base,t)=palette[color]
    val a=highlights[k]
    when(k) {
        0->spin(4){drawPath(curve("M4 -4V-50Q4 -64 18 -59Q52 -49 56 -18Q58 -4 44 -4Z"),if(it%2==1)t else a)}
        1->{
            spin(12){pill(-12,-58,24,47,12,t)}
            dot(0,0,35,t);dot(0,0,25,base);flash(0f,0f,.78f,a)
        }
        2->rotate(-26f,Offset.Zero){repeat(5){pill(it*24-58,-52+abs(2-it)*10,21,104-20*abs(2-it),11,if(it==2)a else t)}}
        3->{
            drawPath(curve("M-58 37V-3A58 58 0 0 1 58 -3V37Q58 53 42 53H-42Q-58 53 -58 37"),t)
            drawPath(curve("M-35 54V-1A35 35 0 0 1 35 -1V54Z"),base)
            pill(-14,-12,28,65,14,a)
        }
        4->{
            spin(6){drawPath(curve("M0 0 Q-4 -64 25 -51 C56 -37 12 -6 0 0"),if(it%2==1)t else a)}
            dot(0,0,13,base);dot(0,0,7,a)
        }
        5->{
            burst(14,44,61,t);dot(0,0,27,base)
            line("M-13 5 Q0 20 13 5",a,4f);dot(-9,-8,3,a);dot(9,-8,3,a)
        }
        6->{
            spin(4){drawPath(curve("M-2 -3 Q-45 -24 -27 -46 C-14 -63 2 -53 2 -39 C9 -56 33 -52 31 -33 Q28 -14 -2 -3Z"),if(it%2==1)a else t)}
            dot(0,0,9,base)
        }
        7->rotate(-24f,Offset.Zero){repeat(4){line("M-51 ${it*23-35} q12 -22 25 0 t25 0 t25 0 t25 0",if(it==1)a else t,12f)}}
        8->{
            spin(2){line("M-7 -25 A26 26 0 0 1 45 -25 V-8 A26 26 0 0 1 19 18 H-8",if(it==1)t else a,16f)}
            dot(0,0,6,t)
        }
        9->{
            spin(2){
                drawPath(curve("M4 -2 Q9 -51 53 -51 Q56 0 4 -2Z"),if(it==1)a else t)
                drawPath(curve("M5 5 Q53 6 50 49 Q7 50 5 5Z"),if(it==1)t else a)
            }
            dot(0,0,8,base)
        }
        10->rotate(35f,Offset.Zero){repeat(3){
            pill(-54,-52+it*36,108,31,15,if(it==1)a else t);dot(if(it==1)-37 else 37,-36+it*36,8,base)
        }}
        11->{spin(8){pill(-7,-59,14,36,7,if(it%2==1)a else t)};flash(0f,0f,1f,t)}
        12->{
            repeat(3){rotate(60f*it,Offset.Zero){
                drawOval(if(it==0)a else t,Offset(-23f,-56f),Size(46f,112f),style=Stroke(6f))
            }}
            dot(0,0,11,a);dot(0,-56,8,a)
        }
        13->{
            spin(3){drawPath(curve("M0 -4 Q-34 -33 -13 -54 Q14 -73 43 -34 Q9 -37 0 -4Z"),if(it==1)a else t)}
            dot(0,0,12,a)
        }
        14->rotate(-18f,Offset.Zero){repeat(9){
            val x=it%3*35-35;val y=it/3*35-35
            if(it%2==1)pill(x-15,y-15,30,30,7,t) else dot(x,y,15,if(it==4)t else a)
        }}
        15->rotate(-10f,Offset.Zero){repeat(4){
            val r=53-14*it
            line("M-$r 39V3 A$r $r 0 0 1 $r 3V39",if(it%2==1)a else t,10f)
        }}
        16->{burst(8,36,62,t);burst(8,23,43,base);burst(8,14,28,a)}
        17->{spin(4){line("M5 -12 L5 -40 Q5 -56 21 -56 Q37 -56 37 -40 V-24",if(it%2==1)t else a,11f)};dot(0,0,10,t)}
    }
}
enum class Format { Stamp, Hero, Banner }

@Composable fun Artwork(index:Int,color:Int,modifier:Modifier,format:Format=Format.Stamp,angle:Float=0f) {
    val k=if(index in 0..17)index else color%4
    val t=palette[color].second
    val a=highlights[k]
    Canvas(modifier) {
        val (w,h)=when(format){Format.Stamp->134f to 134f;Format.Banner->330f to 110f;Format.Hero->300f to 183f}
        val zoom=min(size.width/w,size.height/h)
        translate((size.width-w*zoom)*(if(format==Format.Hero)1f else .5f),(size.height-h*zoom)/2) {
            scale(zoom,Offset.Zero) {
                when(format) {
                    Format.Stamp->translate(67f,67f){rotate(10f,Offset.Zero){motif(k,color)}}
                    Format.Hero->{
                        drawPath(curve("M300 0H154Q130 70 196 99T300 120Z"),t.copy(alpha=.09f))
                        translate(201f,61f){scale(.9f,Offset.Zero){rotate(10f+angle,Offset.Zero){motif(k,color)}}}
                        line("M-4 86q9 -13 18 0t18 0t18 0t18 0t18 0",t.copy(alpha=.48f),5f)
                        flash(123f,54f,.55f,a);flash(110f,85f,.32f,t)
                        repeat(6){dot(127+it%3*9,92+it/3*9,2,t.copy(alpha=.45f))}
                    }
                    Format.Banner->{
                        dot(165,55,77,t.copy(alpha=.12f));dot(165,55,64,t.copy(alpha=.12f))
                        translate(165f,55f){scale(.82f,Offset.Zero){rotate(10f,Offset.Zero){motif(k,color)}}}
                        line("M-8 57q9 -14 18 0t18 0t18 0t18 0",t,5f)
                        flash(86f,35f,.65f,a);flash(102f,77f,.32f,t);flash(231f,31f,.38f,t)
                        repeat(12){dot(241+it%4*10,55+it/4*10,2.6f,if(it%3==0)a else t)}
                        pill(287,22,12,37,6,a);pill(304,39,12,38,6,t);pill(321,23,12,27,6,t)
                    }
                }
            }
        }
    }
}

fun Modifier.paper(n:Note)=drawBehind {
    val unit=1.dp.toPx()
    val l=Color(0x0cffffff)
    val w=size.width;val h=size.height
    fun stripes(step:Float,vertical:Boolean,thick:Boolean=false) {
        var z=0f
        val d=step*unit
        while(z<if(vertical)w else h) {
            val p=z+if(thick)d/4 else 0f
            drawLine(if(thick)Color(0x08ffffff) else l,if(vertical)Offset(p,0f) else Offset(0f,p),
                if(vertical)Offset(p,h) else Offset(w,p),if(thick)d/2 else unit)
            z+=d
        }
    }
    when(n.paper) {
        1->{stripes(22f,true);stripes(22f,false)}
        2->{
            var x=0f
            while(x<w){var y=0f;while(y<h){drawCircle(Color(0x26ffffff),unit,Offset(x,y));y+=16*unit};x+=16*unit}
        }
        3->stripes(28.8f,false)
        4->{var x=0f;while(x<w+h){drawLine(l,Offset(x,0f),Offset(x-h,h),unit);x+=19.799f*unit}}
        5->{
            drawRect(Brush.radialGradient(listOf(Color(0x24fdd1ff),Color.Transparent),Offset(w*.85f,h*.1f),size.maxDimension*.42f))
            drawRect(Brush.radialGradient(listOf(Color(0x22addeff),Color.Transparent),Offset(0f,h*.95f),size.maxDimension*.60f))
        }
        6->{stripes(40f,true,true);stripes(40f,false,true)}
        7->{
            stripes(20.7846f,true)
            val dy=w*.57735f
            var y=0f
            while(y<h+dy){
                drawLine(l,Offset(0f,y),Offset(w,y-dy),unit)
                drawLine(l,Offset(0f,y-dy),Offset(w,y),unit)
                y+=20.7846f*unit
            }
        }
    }
}
