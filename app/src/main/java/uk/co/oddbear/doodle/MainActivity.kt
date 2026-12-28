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
 if(draft.exists())BitmapFactory.decodeFile(draft.path)?.let{val old=it;Canvas(board.image).drawBitmap(old,(board.image.width-old.width)/2f,(board.image.height-old.height)/2f,null);old.recycle()}
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff292b30.toInt())}
 fun row(vararg entries:Pair<String,()->Unit>){val r=LinearLayout(this);for((label,action) in entries)r.addView(Button(this).apply{text=label;isAllCaps=false;setOnClickListener{action()}},LinearLayout.LayoutParams(0,-2,1f));root.addView(r)}
 val top=LinearLayout(this)
 fun control(label:String,desc:String,action:()->Unit){top.addView(Button(this).apply{text=label;contentDescription=desc;setOnClickListener{action()}},LinearLayout.LayoutParams(0,-2,1f))}
 control("↶","Undo"){board.undo()};control("↷","Redo"){board.redo()};top.addView(object:Button(this){
 init{contentDescription="Reset view (does not clear drawing)";isAllCaps=false;setOnClickListener{board.resetZoom()}}
 override fun onDraw(c:Canvas){super.onDraw(c);val d=resources.displayMetrics.density;val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=currentTextColor;style=Paint.Style.STROKE;strokeWidth=1.7f*d;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND};val x=width/2f;val y=height/2f;val a=8*d;val b=3.5f*d
 for(sx in listOf(-1,1))for(sy in listOf(-1,1)){val path=Path();path.moveTo(x+sx*b,y+sy*a);path.lineTo(x+sx*a,y+sy*a);path.lineTo(x+sx*a,y+sy*b);c.drawPath(path,p)}
 c.drawCircle(x,y,2*d,p)}
 },LinearLayout.LayoutParams(0,-2,1f))
 val cog=Button(this).apply{text="⚙";contentDescription="Menu"}
 top.addView(cog,LinearLayout.LayoutParams(0,-2,1f));root.addView(top)
 cog.setOnClickListener{PopupMenu(this,cog).apply{
 listOf("Import image","Share drawing","Clear","Privacy","Support the developer").forEach{menu.add(it)}
 setOnMenuItemClickListener{item->when(item.title.toString()){
 "Import image"->startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="image/*";addCategory(Intent.CATEGORY_OPENABLE)},1)
 "Share drawing"->share()
 "Clear"->AlertDialog.Builder(this@MainActivity).setMessage("Clear drawing?").setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->board.record();board.image=board.blank();board.resetZoom();save()}.show()
 "Privacy"->AlertDialog.Builder(this@MainActivity).setTitle("Privacy").setMessage("Doodle OBP stores your current sketch on your device. Images you import and drawings you share are handled locally. The app does not send your drawings or personal data to Odd Bear Productions. Sharing opens the Android share sheet; optional tips open PayPal externally. Those services have their own privacy policies. Clearing the canvas or uninstalling removes the saved draft (exported copies remain). Questions: support@oddbear.co.uk.").setPositiveButton("OK",null).show()
 "Support the developer"->AlertDialog.Builder(this@MainActivity).setMessage("Leave an optional tip via PayPal. All features remain free.").setNegativeButton("Cancel",null).setPositiveButton("PayPal"){_,_->runCatching{startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.paypal.com/ncp/payment/79KXD7N5FF9D2")))} }.show()
 };true};show()}}
 val frame=FrameLayout(this);frame.addView(board,FrameLayout.LayoutParams(-1,-1));root.addView(frame,LinearLayout.LayoutParams(-1,0,1f))
 fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 val pot=View(this).apply{contentDescription="Colour and pen size"}
 fun refreshPot(){pot.background=android.graphics.drawable.GradientDrawable().apply{shape=android.graphics.drawable.GradientDrawable.OVAL;setColor(board.ink);setStroke(dp(3),Color.GRAY)}}
 refreshPot();frame.addView(pot,FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM or Gravity.RIGHT).apply{setMargins(dp(12),dp(12),dp(12),dp(12))})
 pot.setOnClickListener{
 val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(8),dp(12),dp(8));setBackgroundColor(0xff292b30.toInt())}
 val popup=PopupWindow(panel,dp(280),-2,true).apply{setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0xff292b30.toInt()));isOutsideTouchable=true}
 val colors=listOf(Color.BLACK,Color.WHITE,Color.RED,0xffee8822.toInt(),Color.YELLOW,0xff008844.toInt(),Color.BLUE,0xff9933cc.toInt())
 val swatches=mutableListOf<View>()
 fun refresh(){swatches.forEachIndexed{i,v->v.background=android.graphics.drawable.GradientDrawable().apply{shape=android.graphics.drawable.GradientDrawable.OVAL;setColor(colors[i]);setStroke(dp(if(board.ink==colors[i]) 3 else 1),Color.LTGRAY)}}}
 for(group in 0..1){val line=LinearLayout(this);for(i in group*4..group*4+3){val v=View(this).apply{contentDescription=listOf("Black","Eraser","Red","Orange","Yellow","Green","Blue","Purple")[i];setOnClickListener{board.ink=colors[i];refresh();refreshPot()}};swatches.add(v);line.addView(v,LinearLayout.LayoutParams(dp(44),dp(44)).apply{setMargins(dp(6),dp(4),dp(6),dp(4))})};panel.addView(line)}
 refresh()
 val label=TextView(this).apply{text="Pen size: "+board.thickness.toInt()+" px";setTextColor(Color.WHITE)};panel.addView(label)
 panel.addView(SeekBar(this).apply{max=39;progress=board.thickness.toInt()-1;setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){board.thickness=(p+1).toFloat();label.text="Pen size: "+(p+1)+" px"};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){} })})
 popup.showAsDropDown(pot,dp(-232),-pot.height-dp(190))
 }
 if(android.os.Build.VERSION.SDK_INT>=35) root.setOnApplyWindowInsetsListener{v,insets->
 val bars=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);insets}
 setContentView(root);root.requestApplyInsets()
 }
 override fun onPause(){super.onPause();save()}
 private fun save(){if(::board.isInitialized)runCatching{val tmp=File(filesDir,"draft.tmp");tmp.outputStream().use{board.image.compress(Bitmap.CompressFormat.PNG,100,it)};tmp.renameTo(draft)}}
 private fun share(){runCatching{val dir=File(cacheDir,"exports").apply{mkdirs()};val f=File(dir,"doodle.png");f.outputStream().use{board.cropped().compress(Bitmap.CompressFormat.PNG,100,it)};val uri=FileProvider.getUriForFile(this,"uk.co.oddbear.doodle.files",f);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="image/png";putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri("Doodle",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Share doodle"))}.onFailure{Toast.makeText(this,"Share failed",Toast.LENGTH_SHORT).show()}}
 override fun onActivityResult(request:Int,result:Int,data:Intent?){super.onActivityResult(request,result,data);if(request==1&&result==RESULT_OK)data?.data?.let{uri->runCatching{val o=BitmapFactory.Options().apply{inJustDecodeBounds=true};contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,o)};var s=1;while(maxOf(o.outWidth,o.outHeight)/s>1600)s*=2;val b=contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=s})}?:error("Invalid image");board.record();board.insert(b);board.invalidate();save()}.onFailure{Toast.makeText(this,"Import failed",Toast.LENGTH_SHORT).show()}}}
 inner class Board:View(this){
 fun blank()=Bitmap.createBitmap(3072,3072,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE)}
 var image=blank()
 var ink=Color.BLACK;var thickness=5f;private val history=History<Bitmap>();private val area=RectF();private var x0=0f;private var y0=0f;private var active=false;private var zoom=1f;private var panX=0f;private var panY=0f;private var multi=false;private var lastSpan=0f;private var lastX=0f;private var lastY=0f;private var pending:Bitmap?=null
 fun insert(b:Bitmap){val cx=((width/2f-area.left)*image.width/area.width()).coerceIn(b.width/2f,image.width-b.width/2f);val cy=((height/2f-area.top)*image.height/area.height()).coerceIn(b.height/2f,image.height-b.height/2f);Canvas(image).drawBitmap(b,cx-b.width/2f,cy-b.height/2f,null)}
 fun cropped():Bitmap{var l=image.width;var t=image.height;var r=-1;var b=-1;val row=IntArray(image.width);for(y in 0 until image.height){image.getPixels(row,0,image.width,0,y,image.width,1);for(x in row.indices){if(row[x]!=Color.WHITE){l=minOf(l,x);r=maxOf(r,x);t=minOf(t,y);b=maxOf(b,y)}}};if(r<0)return Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE)};l=maxOf(0,l-24);t=maxOf(0,t-24);r=minOf(image.width-1,r+24);b=minOf(image.height-1,b+24);return Bitmap.createBitmap(image,l,t,r-l+1,b-t+1)}
 fun resetZoom(){zoom=1f;panX=0f;panY=0f;invalidate()}
 fun record(){history.record(image.copy(Bitmap.Config.ARGB_8888,true))}
 fun undo(){history.undo(image)?.let{image=it;invalidate();save()}}
 fun redo(){history.redo(image)?.let{image=it;invalidate();save()}}
 override fun onDraw(c:Canvas){c.drawColor(0xffdddddd.toInt());val s=1f;val w=image.width*s*zoom;val h=image.height*s*zoom;panX=panX.coerceIn(-maxOf(0f,(w-width)/2),maxOf(0f,(w-width)/2));panY=panY.coerceIn(-maxOf(0f,(h-height)/2),maxOf(0f,(h-height)/2));area.set((width-w)/2+panX,(height-h)/2+panY,(width+w)/2+panX,(height+h)/2+panY);c.drawBitmap(image,null,area,Paint(Paint.FILTER_BITMAP_FLAG))}
 override fun onTouchEvent(e:MotionEvent):Boolean{if(area.width()<=0||area.height()<=0)return false;if(e.actionMasked==MotionEvent.ACTION_DOWN){multi=false;lastSpan=0f}
 if(e.pointerCount>=2){if(!multi){pending?.let{image=it};pending=null;active=false;multi=true}
 val cx=(e.getX(0)+e.getX(1))/2;val cy=(e.getY(0)+e.getY(1))/2
 val span=kotlin.math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1))
 if(e.actionMasked==MotionEvent.ACTION_MOVE&&lastSpan>0f&&span>0f){val old=zoom;zoom=(zoom*span/lastSpan).coerceIn(0.15f,6f);val ratio=zoom/old;panX=(panX+width/2f-lastX)*ratio+cx-width/2f;panY=(panY+height/2f-lastY)*ratio+cy-height/2f}
 lastSpan=span;lastX=cx;lastY=cy;invalidate();return true}
 if(multi)return true
 val x=((e.x-area.left)*image.width/area.width()).coerceIn(0f,image.width.toFloat());val y=((e.y-area.top)*image.height/area.height()).coerceIn(0f,image.height.toFloat());val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=ink;strokeWidth=thickness*image.width/area.width()*zoom;strokeCap=Paint.Cap.ROUND}
 when(e.actionMasked){MotionEvent.ACTION_DOWN->{if(!area.contains(e.x,e.y))return false;pending=image.copy(Bitmap.Config.ARGB_8888,true);active=true;x0=x;y0=y;Canvas(image).drawCircle(x,y,p.strokeWidth/2,p)}
 MotionEvent.ACTION_MOVE->{if(active){Canvas(image).drawLine(x0,y0,x,y,p);x0=x;y0=y}}
 MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{if(active){pending?.let{history.record(it)};pending=null;active=false;save();performClick()}}}
 invalidate();return true}
 override fun performClick():Boolean{super.performClick();return true}
 }
}