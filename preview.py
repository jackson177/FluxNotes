exec(open('test.py').read().split("snap('FluxNotes-1.3-Home')")[0])
import subprocess
b.wait_for_timeout(400)
out=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','image2pipe','-framerate','30','-i','-','-vcodec','libx264','-crf','16','-pix_fmt','yuv420p','-movflags','+faststart','FluxNotes-1.3-Motion.mp4'],stdin=subprocess.PIPE)
def capture(ms,action='',hold=0):
 b.evaluate('''action=>{
 window.callbacks=new Map();window.ctr=0;
 window.requestAnimationFrame=cb=>{callbacks.set(++window.ctr,cb);return window.ctr}
 window.cancelAnimationFrame=id=>callbacks.delete(id)
 }''',action)
 b.evaluate(action or "true")
 b.evaluate("window.anim=document.getAnimations();anim.forEach(a=>a.pause());window.startTime=performance.now()")
 for i in range(ms*30//1000+1):
  b.evaluate('''ms=>{
 let cbs=[...callbacks.values()];callbacks.clear();cbs.forEach(fn=>fn(startTime+ms))
 anim.forEach(a=>{if(ms>=a.effect.getComputedTiming().endTime){if(a.playState!=="finished")a.finish()}else a.currentTime=ms})
 }''',i*1000/30)
  pic=b.screenshot()
  out.stdin.write(pic)
 for _ in range(hold):out.stdin.write(pic)
 b.evaluate("anim.forEach(a=>{try{a.finish()}catch{}})")
 b.wait_for_timeout(50)
capture(0,hold=18)
capture(550,"slideTo(1)",14)
capture(550,"slideTo(0)",16)
capture(550,"openId(db.notes[0].id)",22)
capture(550,"leave()",20)
capture(550,"openId(db.notes[2].id)",12)
capture(550,"complete(1)",10)
capture(550,"leave()",16)
out.stdin.close();assert out.wait()==0
browser.close()
