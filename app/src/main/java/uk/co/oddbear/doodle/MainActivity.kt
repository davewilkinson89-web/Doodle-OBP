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
 fun record(v:T){past.addLast(v);if(past.size>6)past.removeFirst();future.clear()}
 fun undo(v:T):T?{if(past.isEmpty())return null;future.addLast(v);return past.removeLast()}
 fun redo(v:T):T?{if(future.isEmpty())return null;past.addLast(v);return future.removeLast()}
}
class MainActivity:Activity(){
 private lateinit var board:Board
 private val draft by lazy{File(filesDir,"draft.png")}
 override fun onCreate(state:Bundle?){super.onCreate(state);board=Board()
 if(draft.exists())BitmapFactory.decodeFile(draft.path)?.let{board.image=it.copy(Bitmap.Config.ARGB_8888,true)}
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xff292b30.toInt())}
 fun row(vararg entries:Pair<String,()->Unit>){val r=LinearLayout(this);for((label,action) in entries)r.addView(Button(this).apply{text=label;isAllCaps=false;setOnClickListener{action()}},LinearLayout.LayoutParams(0,-2,1f));root.addView(r)}
 row("Import" to {startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="image/*";addCategory(Intent.CATEGORY_OPENABLE)},1)},"Undo" to {board.undo()},"Redo" to {board.redo()},"Clear" to {AlertDialog.Builder(this).setMessage("Clear drawing?").setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_->board.record();board.image.eraseColor(Color.WHITE);board.invalidate();save()}.show()},"Share" to {share()})
 root.addView(board,LinearLayout.LayoutParams(-1,0,1f))
 val palette=LinearLayout(this).apply{gravity=Gravity.CENTER;setPadding(8,4,8,4)}
 val colors=listOf(Color.BLACK,Color.WHITE,Color.RED,0xffee8822.toInt(),Color.YELLOW,0xff008844.toInt(),Color.BLUE,0xff9933cc.toInt())
 val swatches=mutableListOf<View>()
 fun refresh(){swatches.forEachIndexed{i,v->v.background=android.graphics.drawable.GradientDrawable().apply{shape=android.graphics.drawable.GradientDrawable.OVAL;setColor(colors[i]);setStroke(if(board.ink==colors[i]) 5 else 1,Color.LTGRAY)}}}
 colors.forEachIndexed{i,color->val v=View(this).apply{contentDescription=listOf("Black","White / erase","Red","Orange","Yellow","Green","Blue","Purple")[i];setOnClickListener{board.ink=color;refresh()}};swatches.add(v);palette.addView(v,LinearLayout.LayoutParams(0,(32*resources.displayMetrics.density).toInt(),1f).apply{setMargins(4,4,4,4)})}
 refresh();root.addView(palette)
 val sizes=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
 val label=TextView(this).apply{text="Pen: 5";setTextColor(Color.WHITE);setPadding(12,0,8,0)}
 sizes.addView(label)
 sizes.addView(SeekBar(this).apply{max=39;progress=4;contentDescription="Brush thickness";setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){board.thickness=(p+1).toFloat();label.text="Pen: "+(p+1)};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){} })},LinearLayout.LayoutParams(0,-2,1f))
 sizes.addView(Button(this).apply{text="Fit";contentDescription="Reset zoom";setOnClickListener{board.resetZoom()}})
 root.addView(sizes);setContentView(root)
 }
 override fun onPause(){super.onPause();save()}
 private fun save(){if(::board.isInitialized)runCatching{val tmp=File(filesDir,"draft.tmp");tmp.outputStream().use{board.image.compress(Bitmap.CompressFormat.PNG,100,it)};tmp.renameTo(draft)}}
 private fun share(){runCatching{val dir=File(cacheDir,"exports").apply{mkdirs()};val f=File(dir,"doodle.png");f.outputStream().use{board.image.compress(Bitmap.CompressFormat.PNG,100,it)};val uri=FileProvider.getUriForFile(this,"uk.co.oddbear.doodle.files",f);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="image/png";putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri("Doodle",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Share doodle"))}.onFailure{Toast.makeText(this,"Share failed",Toast.LENGTH_SHORT).show()}}
 override fun onActivityResult(request:Int,result:Int,data:Intent?){super.onActivityResult(request,result,data);if(request==1&&result==RESULT_OK)data?.data?.let{uri->runCatching{val o=BitmapFactory.Options().apply{inJustDecodeBounds=true};contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,o)};var s=1;while(maxOf(o.outWidth,o.outHeight)/s>1600)s*=2;val b=contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=s})}?:error("Invalid image");board.record();board.image=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE);Canvas(this).drawBitmap(b,0f,0f,null)};board.invalidate();save()}.onFailure{Toast.makeText(this,"Import failed",Toast.LENGTH_SHORT).show()}}}
 inner class Board:View(this){
 var image=Bitmap.createBitmap(1080,1600,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE)}
 var ink=Color.BLACK;var thickness=5f;private val history=History<Bitmap>();private val area=RectF();private var x0=0f;private var y0=0f;private var active=false;private var zoom=1f;private var panX=0f;private var panY=0f;private var multi=false;private var lastSpan=0f;private var lastX=0f;private var lastY=0f;private var pending:Bitmap?=null
 fun resetZoom(){zoom=1f;panX=0f;panY=0f;invalidate()}
 fun record(){history.record(image.copy(Bitmap.Config.ARGB_8888,true))}
 fun undo(){history.undo(image)?.let{image=it;invalidate();save()}}
 fun redo(){history.redo(image)?.let{image=it;invalidate();save()}}
 override fun onDraw(c:Canvas){c.drawColor(0xffdddddd.toInt());val s=minOf(width.toFloat()/image.width,height.toFloat()/image.height);val w=image.width*s*zoom;val h=image.height*s*zoom;panX=panX.coerceIn(-maxOf(0f,(w-width)/2),maxOf(0f,(w-width)/2));panY=panY.coerceIn(-maxOf(0f,(h-height)/2),maxOf(0f,(h-height)/2));area.set((width-w)/2+panX,(height-h)/2+panY,(width+w)/2+panX,(height+h)/2+panY);c.drawBitmap(image,null,area,Paint(Paint.FILTER_BITMAP_FLAG))}
 override fun onTouchEvent(e:MotionEvent):Boolean{if(area.width()<=0||area.height()<=0)return false;if(e.actionMasked==MotionEvent.ACTION_DOWN){multi=false;lastSpan=0f}
 if(e.pointerCount>=2){if(!multi){pending?.let{image=it};pending=null;active=false;multi=true}
 val cx=(e.getX(0)+e.getX(1))/2;val cy=(e.getY(0)+e.getY(1))/2
 val span=kotlin.math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1))
 if(e.actionMasked==MotionEvent.ACTION_MOVE&&lastSpan>0f&&span>0f){val old=zoom;zoom=(zoom*span/lastSpan).coerceIn(1f,6f);val ratio=zoom/old;panX=(panX+width/2f-lastX)*ratio+cx-width/2f;panY=(panY+height/2f-lastY)*ratio+cy-height/2f}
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