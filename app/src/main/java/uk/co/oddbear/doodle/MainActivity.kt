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
 row("Black" to {board.ink=Color.BLACK},"Red" to {board.ink=Color.RED},"Blue" to {board.ink=Color.BLUE},"Green" to {board.ink=0xff008844.toInt()},"Orange" to {board.ink=0xffee8822.toInt()},"Erase" to {board.ink=Color.WHITE})
 root.addView(SeekBar(this).apply{max=39;progress=4;contentDescription="Brush thickness";setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){board.thickness=(p+1).toFloat()};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){} })});setContentView(root)
 }
 override fun onPause(){super.onPause();save()}
 private fun save(){if(::board.isInitialized)runCatching{val tmp=File(filesDir,"draft.tmp");tmp.outputStream().use{board.image.compress(Bitmap.CompressFormat.PNG,100,it)};tmp.renameTo(draft)}}
 private fun share(){runCatching{val dir=File(cacheDir,"exports").apply{mkdirs()};val f=File(dir,"doodle.png");f.outputStream().use{board.image.compress(Bitmap.CompressFormat.PNG,100,it)};val uri=FileProvider.getUriForFile(this,"uk.co.oddbear.doodle.files",f);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="image/png";putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri("Doodle",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Share doodle"))}.onFailure{Toast.makeText(this,"Share failed",Toast.LENGTH_SHORT).show()}}
 override fun onActivityResult(request:Int,result:Int,data:Intent?){super.onActivityResult(request,result,data);if(request==1&&result==RESULT_OK)data?.data?.let{uri->runCatching{val o=BitmapFactory.Options().apply{inJustDecodeBounds=true};contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,o)};var s=1;while(maxOf(o.outWidth,o.outHeight)/s>1600)s*=2;val b=contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=s})}?:error("Invalid image");board.record();board.image=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE);Canvas(this).drawBitmap(b,0f,0f,null)};board.invalidate();save()}.onFailure{Toast.makeText(this,"Import failed",Toast.LENGTH_SHORT).show()}}}
 inner class Board:View(this){
 var image=Bitmap.createBitmap(1080,1600,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.WHITE)}
 var ink=Color.BLACK;var thickness=5f;private val history=History<Bitmap>();private val area=RectF();private var x0=0f;private var y0=0f;private var active=false
 fun record(){history.record(image.copy(Bitmap.Config.ARGB_8888,true))}
 fun undo(){history.undo(image)?.let{image=it;invalidate();save()}}
 fun redo(){history.redo(image)?.let{image=it;invalidate();save()}}
 override fun onDraw(c:Canvas){c.drawColor(0xffdddddd.toInt());val s=minOf(width.toFloat()/image.width,height.toFloat()/image.height);val w=image.width*s;val h=image.height*s;area.set((width-w)/2,(height-h)/2,(width+w)/2,(height+h)/2);c.drawBitmap(image,null,area,Paint(Paint.FILTER_BITMAP_FLAG))}
 override fun onTouchEvent(e:MotionEvent):Boolean{if(area.width()<=0||area.height()<=0)return false;val x=((e.x-area.left)*image.width/area.width()).coerceIn(0f,image.width.toFloat());val y=((e.y-area.top)*image.height/area.height()).coerceIn(0f,image.height.toFloat());val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=ink;strokeWidth=thickness*image.width/area.width();strokeCap=Paint.Cap.ROUND}
 when(e.actionMasked){MotionEvent.ACTION_DOWN->{if(!area.contains(e.x,e.y))return false;record();active=true;x0=x;y0=y;Canvas(image).drawCircle(x,y,p.strokeWidth/2,p)}
 MotionEvent.ACTION_MOVE->{if(active){Canvas(image).drawLine(x0,y0,x,y,p);x0=x;y0=y}}
 MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{active=false;save();performClick()}}
 invalidate();return true}
 override fun performClick():Boolean{super.performClick();return true}
 }
}