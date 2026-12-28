package uk.co.oddbear.doodle
import android.app.*
import android.os.Bundle
import android.content.*
import android.graphics.*
import android.view.*
import android.widget.*
import androidx.core.content.FileProvider
import java.io.File
class History<T> {
 private val past=ArrayDeque<T>(); private val future=ArrayDeque<T>()
 fun record(v:T){past.addLast(v);if(past.size>2)past.removeFirst();future.clear()}
 fun undo(v:T):T?{if(past.isEmpty())return null;future.addLast(v);return past.removeLast()}
 fun redo(v:T):T?{if(future.isEmpty())return null;past.addLast(v);return future.removeLast()}
}
class MainActivity:Activity(){
 private lateinit var board:Board
 private val draft by lazy{File(filesDir,"draft.png")}
 override fun onCreate(state:Bundle?){super.onCreate(state);board=Board()
 runCatching{android.util.AtomicFile(draft).openRead().use{BitmapFactory.decodeStream(it)}}.getOrNull()?.let{val old=it;val x=(board.image.width-old.width)/2f;val y=(board.image.height-old.height)/2f;Canvas(board.image).drawBitmap(old,null,RectF(x,y,x+old.width,y+old.height),null);old.recycle()}
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff292b30.toInt())}
 fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 val top=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(6),0,dp(6),0);setBackgroundColor(0xff25272b.toInt())}
 fun control(icon:Int,desc:String,action:()->Unit):ImageButton=ImageButton(this).apply{
 setImageResource(icon);imageTintList=android.content.res.ColorStateList.valueOf(0xfff8ecd2.toInt())
 scaleType=ImageView.ScaleType.CENTER_INSIDE;setPadding(dp(12),dp(12),dp(12),dp(12));contentDescription=desc
 val ripple=android.util.TypedValue();if(theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,ripple,true))setBackgroundResource(ripple.resourceId)
 setOnClickListener{action()};if(android.os.Build.VERSION.SDK_INT>=26)tooltipText=desc
 }
 fun addControl(v:View){top.addView(v,LinearLayout.LayoutParams(dp(48),dp(48)))}
 addControl(control(R.drawable.toolbar_undo,"Undo"){board.undo()})
 addControl(control(R.drawable.toolbar_redo,"Redo"){board.redo()})
 addControl(control(R.drawable.toolbar_reset,"Reset view (does not clear drawing)"){board.resetZoom()})
 top.addView(View(this),LinearLayout.LayoutParams(0,1,1f))
 val cog=control(R.drawable.toolbar_settings,"Menu"){}
 addControl(cog);root.addView(top)
 cog.setOnClickListener{PopupMenu(this,cog).apply{
 listOf("Import image","Share drawing","Clear canvas","More OBP apps","About Doodle OBP","Privacy","Support the developer").forEach{menu.add(it)}
 setOnMenuItemClickListener{item->when(item.title.toString()){
 "Import image"->startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="image/*";addCategory(Intent.CATEGORY_OPENABLE)},1)
 "Share drawing"->share()
 "Clear canvas"->AlertDialog.Builder(this@MainActivity).setMessage("Clear drawing?").setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->board.record();board.image=board.blank();board.resetZoom();save()}.show()
 "More OBP apps"->openExternal("https://play.google.com/store/search?q=Odd%20Bear%20Productions&c=apps")
 "About Doodle OBP"->AlertDialog.Builder(this@MainActivity).setTitle("Doodle OBP 1.0").setMessage("A simple, ad-free sketchpad by Odd Bear Productions.\n\nMade for quick ideas, notes and doodles.").setNegativeButton("Close",null).setPositiveButton("Visit Odd Bear"){_,_->openExternal("https://oddbear.co.uk")}.show()
 "Privacy"->AlertDialog.Builder(this@MainActivity).setTitle("Privacy").setMessage("Doodle OBP stores your current sketch on your device. Images you import and drawings you share are handled locally. The app does not send your drawings or personal data to Odd Bear Productions. Sharing opens the Android share sheet; optional tips open PayPal externally. Those services have their own privacy policies. Clearing the canvas or uninstalling removes the saved draft (exported copies remain). Questions: support@oddbear.co.uk.").setPositiveButton("OK",null).show()
 "Support the developer"->AlertDialog.Builder(this@MainActivity).setMessage("Leave an optional tip via PayPal. All features remain free.").setNegativeButton("Cancel",null).setPositiveButton("PayPal"){_,_->runCatching{startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.paypal.com/ncp/payment/79KXD7N5FF9D2")))} }.show()
 };true};show()}}
 val frame=FrameLayout(this);frame.addView(board,FrameLayout.LayoutParams(-1,-1));root.addView(frame,LinearLayout.LayoutParams(-1,0,1f))
 val pot=View(this).apply{contentDescription="Colour and pen size";isFocusable=true;elevation=dp(5).toFloat()}
 fun refreshPot(){pot.background=android.graphics.drawable.GradientDrawable().apply{shape=android.graphics.drawable.GradientDrawable.OVAL;setColor(board.ink);setStroke(dp(3),0xffef9a45.toInt())}}
 refreshPot();frame.addView(pot,FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM or Gravity.END).apply{setMargins(dp(12),dp(12),dp(12),dp(12))})
 pot.setOnClickListener{
 val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(8),dp(12),dp(8));background=android.graphics.drawable.GradientDrawable().apply{setColor(0xff25272b.toInt());cornerRadius=dp(16).toFloat()}}
 val popup=PopupWindow(panel,dp(280),-2,true).apply{setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));isOutsideTouchable=true;elevation=dp(8).toFloat()}
 val colors=listOf(Color.BLACK,Color.WHITE,Color.RED,0xffee8822.toInt(),Color.YELLOW,0xff008844.toInt(),Color.BLUE,0xff9933cc.toInt())
 val swatches=mutableListOf<View>()
 fun refresh(){swatches.forEachIndexed{i,v->v.background=android.graphics.drawable.GradientDrawable().apply{shape=android.graphics.drawable.GradientDrawable.OVAL;setColor(colors[i]);setStroke(dp(if(board.ink==colors[i]) 3 else 1),Color.LTGRAY)}}}
 for(group in 0..1){val line=LinearLayout(this);for(i in group*4..group*4+3){val v=View(this).apply{contentDescription=listOf("Black","Eraser","Red","Orange","Yellow","Green","Blue","Purple")[i];setOnClickListener{board.ink=colors[i];refresh();refreshPot()}};swatches.add(v);line.addView(v,LinearLayout.LayoutParams(dp(44),dp(44)).apply{setMargins(dp(6),dp(4),dp(6),dp(4))})};panel.addView(line)}
 refresh()
 val label=TextView(this).apply{text="Pen size: "+board.thickness.toInt()+" px";setTextColor(Color.WHITE)};panel.addView(label)
 panel.addView(SeekBar(this).apply{max=39;progress=board.thickness.toInt()-1;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){board.thickness=(p+1).toFloat();label.text="Pen size: "+(p+1)+" px"};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){} })})
 popup.showAtLocation(root,Gravity.BOTTOM or Gravity.END,dp(12),dp(70)+root.paddingBottom)
 }
 if(android.os.Build.VERSION.SDK_INT>=35) root.setOnApplyWindowInsetsListener{v,insets->
 val bars=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);insets}
 setContentView(root);root.requestApplyInsets()
 if(android.os.Build.VERSION.SDK_INT>=35)window.insetsController?.setSystemBarsAppearance(0,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS)
 }
 private fun openExternal(url:String){runCatching{startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)))}.onFailure{Toast.makeText(this,"No browser available",Toast.LENGTH_SHORT).show()}}
 private val saveHandler=android.os.Handler(android.os.Looper.getMainLooper())
 private val saveTask=Runnable{saveNow()}
 override fun onPause(){super.onPause();saveHandler.removeCallbacks(saveTask);saveNow()}
 private fun save(){saveHandler.removeCallbacks(saveTask);saveHandler.postDelayed(saveTask,450)}
 private fun saveNow(){if(!::board.isInitialized)return;val atomic=android.util.AtomicFile(draft);var out:java.io.FileOutputStream?=null
 try{val stream=atomic.startWrite();out=stream;check(board.image.compress(Bitmap.CompressFormat.PNG,100,stream));atomic.finishWrite(stream)}
 catch(e:Exception){out?.let{atomic.failWrite(it)};Toast.makeText(this,"Could not save drawing",Toast.LENGTH_SHORT).show()}}

 private fun share(){runCatching{val dir=File(cacheDir,"exports").apply{mkdirs()};dir.listFiles()?.filter{System.currentTimeMillis()-it.lastModified()>86400000L}?.forEach{it.delete()};val f=File(dir,"doodle-"+System.currentTimeMillis()+".png");val crop=board.cropped();try{f.outputStream().use{check(crop.compress(Bitmap.CompressFormat.PNG,100,it))}}finally{if(crop!==board.image)crop.recycle()};val uri=FileProvider.getUriForFile(this,"uk.co.oddbear.doodle.files",f);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="image/png";putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri("Doodle",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Share doodle"))}.onFailure{Toast.makeText(this,"Share failed",Toast.LENGTH_SHORT).show()}}
 override fun onActivityResult(request:Int,result:Int,data:Intent?){super.onActivityResult(request,result,data);if(request==1&&result==RESULT_OK)data?.data?.let{uri->runCatching{val o=BitmapFactory.Options().apply{inJustDecodeBounds=true};contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,o)};var s=1;while(maxOf(o.outWidth,o.outHeight)/s>1600)s*=2;val b=contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=s})}?:error("Invalid image");try{board.record();board.insert(b);board.invalidate();save()}finally{b.recycle()}}.onFailure{Toast.makeText(this,"Import failed",Toast.LENGTH_SHORT).show()}}}
 inner class Board:View(this){
 fun blank()=Bitmap.createBitmap(3072,3072,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE)}
 var image=blank()
 var ink=Color.BLACK;var thickness=5f;private val history=History<Bitmap>();private val area=RectF();private var x0=0f;private var y0=0f;private var active=false;private var zoom=1f;private var panX=0f;private var panY=0f;private var multi=false;private var lastSpan=0f;private var lastX=0f;private var lastY=0f;private var stroke=Path();private var moved=false;private var strokeColor=Color.BLACK;private var strokeSize=5f
 fun insert(b:Bitmap){val cx=((width/2f-area.left)*image.width/area.width()).coerceIn(b.width/2f,image.width-b.width/2f);val cy=((height/2f-area.top)*image.height/area.height()).coerceIn(b.height/2f,image.height-b.height/2f);Canvas(image).drawBitmap(b,null,RectF(cx-b.width/2f,cy-b.height/2f,cx+b.width/2f,cy+b.height/2f),null)}
 fun cropped():Bitmap{var l=image.width;var t=image.height;var r=-1;var b=-1;val row=IntArray(image.width);for(y in 0 until image.height){image.getPixels(row,0,image.width,0,y,image.width,1);for(x in row.indices){if(row[x]!=Color.WHITE){l=minOf(l,x);r=maxOf(r,x);t=minOf(t,y);b=maxOf(b,y)}}};if(r<0)return Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE)};l=maxOf(0,l-24);t=maxOf(0,t-24);r=minOf(image.width-1,r+24);b=minOf(image.height-1,b+24);return Bitmap.createBitmap(image,l,t,r-l+1,b-t+1)}
 fun resetZoom(){zoom=1f;panX=0f;panY=0f;invalidate()}
 fun record(){history.record(image.copy(Bitmap.Config.ARGB_8888,true))}
 fun undo(){history.undo(image)?.let{image=it;invalidate();save()}}
 fun redo(){history.redo(image)?.let{image=it;invalidate();save()}}
 private fun updateArea(){val w=image.width*zoom;val h=image.height*zoom;val limitX=maxOf(0f,(w-width)/2);val limitY=maxOf(0f,(h-height)/2);panX=panX.coerceIn(-limitX,limitX);panY=panY.coerceIn(-limitY,limitY);area.set((width-w)/2+panX,(height-h)/2+panY,(width+w)/2+panX,(height+h)/2+panY)}
 private fun renderStroke(c:Canvas){val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=strokeColor;strokeWidth=strokeSize;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND;style=if(moved)Paint.Style.STROKE else Paint.Style.FILL};if(moved)c.drawPath(stroke,p)else c.drawCircle(x0,y0,strokeSize/2,p)}
 override fun onDraw(c:Canvas){c.drawColor(0xffdddddd.toInt());updateArea();c.drawBitmap(image,null,area,Paint(Paint.FILTER_BITMAP_FLAG));if(active){c.save();c.clipRect(area);c.translate(area.left,area.top);c.scale(zoom,zoom);renderStroke(c);c.restore()}}
 override fun onTouchEvent(e:MotionEvent):Boolean{
 updateArea();if(area.width()<=0||area.height()<=0)return false
 if(e.actionMasked==MotionEvent.ACTION_DOWN){multi=false;lastSpan=0f}
 if(e.pointerCount>=2){
 active=false;multi=true;stroke.reset()
 val cx=(e.getX(0)+e.getX(1))/2;val cy=(e.getY(0)+e.getY(1))/2
 val span=kotlin.math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1))
 if(e.actionMasked==MotionEvent.ACTION_MOVE&&lastSpan>0f&&span>0f){val old=zoom;zoom=(zoom*span/lastSpan).coerceIn(0.15f,6f);val ratio=zoom/old;panX=(panX+width/2f-lastX)*ratio+cx-width/2f;panY=(panY+height/2f-lastY)*ratio+cy-height/2f}
 lastSpan=if(e.actionMasked==MotionEvent.ACTION_POINTER_UP)0f else span;lastX=cx;lastY=cy;invalidate();return true}
 if(multi)return true
 val x=((e.x-area.left)/zoom).coerceIn(0f,image.width.toFloat());val y=((e.y-area.top)/zoom).coerceIn(0f,image.height.toFloat())
 when(e.actionMasked){
 MotionEvent.ACTION_DOWN->{active=area.contains(e.x,e.y);if(active){x0=x;y0=y;strokeColor=ink;strokeSize=thickness;moved=false;stroke.reset();stroke.moveTo(x,y)}}
 MotionEvent.ACTION_MOVE->{if(active){for(i in 0 until e.historySize){stroke.lineTo(((e.getHistoricalX(i)-area.left)/zoom).coerceIn(0f,image.width.toFloat()),((e.getHistoricalY(i)-area.top)/zoom).coerceIn(0f,image.height.toFloat()))};if(e.historySize>0||x!=x0||y!=y0)moved=true;stroke.lineTo(x,y)}}
 MotionEvent.ACTION_UP->{if(active){if(x!=x0||y!=y0){moved=true;stroke.lineTo(x,y)};record();renderStroke(Canvas(image));active=false;stroke.reset();save();performClick()}}
 MotionEvent.ACTION_CANCEL->{active=false;stroke.reset()}
 }
 invalidate();return true}
 override fun performClick():Boolean{super.performClick();return true}
 }
}