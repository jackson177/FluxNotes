exec(open('more.py').read().split('drag(280,60)')[0])
b.wait_for_timeout(500)
assert b.evaluate("getComputedStyle(document.querySelector('.bulb')).backgroundColor==='rgba(0, 0, 0, 0)'")
snap('FluxNotes-1.3-Covers')
b.evaluate('db.mono=false;db.notes.forEach(n=>n.pin=true);render()')
assert b.evaluate("getComputedStyle(document.querySelector('.bulb')).backgroundColor==='rgba(0, 0, 0, 0)'")
for i in range(1,6):
 drag(300,65)
 assert b.evaluate('indexPin')==i
 assert b.evaluate("document.querySelectorAll('.hero:not(.peek)').length>=1")
 assert b.evaluate("Array.from(document.querySelector('.rail').visible).length===2")
drag(90,298)
assert b.evaluate('indexPin')==4
b.evaluate("slideTo(3)")
b.wait_for_timeout(90)
b.evaluate("slideTo(4)")
b.wait_for_timeout(550)
assert b.evaluate("document.querySelector('.rail').pos===4")
for x in [292,258,205,169,128,99,132,176,229,262,286]:
 session.send('Input.dispatchTouchEvent',{'type':'touchStart' if x==292 else 'touchMove','touchPoints':[{'x':x,'y':265}]})
 session.send('Input.dispatchTouchEvent',{'type':'touchMove','touchPoints':[{'x':x,'y':265}]})
session.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]})
b.wait_for_timeout(600)
assert b.evaluate('indexPin')==4
b.locator('.hero').nth(4).tap()
b.wait_for_timeout(550)
assert b.evaluate("current===db.notes[4]")
b.evaluate('leave()')
b.wait_for_timeout(500)
assert b.evaluate("indexPin===4 && !document.querySelector('.flight') && !document.querySelector('article')")
assert not errors
print('Six pins, last/first boundaries, interrupted settle, reversed swipe, card return and transparent bulb passed')
browser.close()
