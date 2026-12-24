package com.bijit.keytiles;
import android.content.*; import android.graphics.*; import android.inputmethodservice.InputMethodService;
import android.media.*; import android.os.*; import android.util.SparseArray; import android.view.*;
import android.view.inputmethod.*; import android.widget.OverScroller; import java.io.*; import java.util.*;
public class KT extends InputMethodService {
 static final String[] ROWS={"qwertyuiop","asdfghjkl","zxcvbnm"};
 static final String[] TABS="🕘 😀 👋 🐻 🍔 🚗 ⚽ 💡 ❤️ 🏁".split(" ");
 String[] emo=new String[9];HashMap<Integer,List<String>> cache=new HashMap<Integer,List<String>>();
 static final String[] PH={"sweet dreams","i love you","goodnight","love you","miss you","my heart","forever","always","soul"};
 static final int[] PID={3,0,3,0,2,4,1,1,4};
 static final String FLOW="10 11 12 13 14 13 12 11 12 13 15 14 13 12 11 10 12 13 14 15 16 15 14 13 14 12 13 11 12 11 9 10 15 14 13 14 15 17 16 15 14 13 12 13 14 12 11 12 13 12 11 9 8 9 10 11 12 14 13 12 11 9 11 10";
 Board v; SoundPool sp; int[] notes=new int[25],ch=new int[5]; long[] played=new long[5]; String[] flow=FLOW.split(" ");
 SharedPreferences p; boolean music,chords,keys,secret; int step,shift,layer,stream; long lastNote,tapped;

 public void onCreate(){super.onCreate();p=getSharedPreferences("kt",0);music=p.getBoolean("m",false);chords=p.getBoolean("c",true);keys=p.getBoolean("k",false);
  sp=new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()).build();
  for(int i=0;i<25;i++)notes[i]=load("n"+i);for(int i=0;i<5;i++)ch[i]=load("c"+i);
  try{BufferedReader r=new BufferedReader(new InputStreamReader(getResources().openRawResource(getResources().getIdentifier("emoji","raw",getPackageName())),"UTF-8"));
   for(int i=0;i<9;i++)emo[i]=r.readLine();r.close();}catch(IOException e){throw new RuntimeException(e);}}
 List<String> items(int t){if(t==0){String r=p.getString("r","");return r.length()==0?new ArrayList<String>():new ArrayList<String>(Arrays.asList(r.split(" ")));}
  List<String> l=cache.get(t);if(l==null){Paint g=new Paint();l=new ArrayList<String>();for(String e:emo[t-1].split(" "))if(g.hasGlyph(e))l.add(e);cache.put(t,l);}return l;}
 void emoji(String e){InputConnection c=getCurrentInputConnection();if(c==null)return;c.commitText(e,1);tapped=0;if(secret)return;
  List<String> l=items(0);l.remove(e);l.add(0,e);if(l.size()>32)l=l.subList(0,32);p.edit().putString("r",android.text.TextUtils.join(" ",l)).apply();}
 int load(String n){return sp.load(this,getResources().getIdentifier(n,"raw",getPackageName()),1);}
 public View onCreateInputView(){v=new Board(this);return v;}
 public boolean onEvaluateFullscreenMode(){return false;}
 public void onStartInputView(EditorInfo e,boolean r){super.onStartInputView(e,r);
  int c=e.inputType&15,va=e.inputType&0xff0;
  secret=(c==1&&(va==0x80||va==0x90||va==0xe0))||(c==2&&va==0x10)||(e.imeOptions&0x1000000)!=0;
  step=0;layer=c>=2&&c<=4?4:0;shift=0;v.build();caps();}
 public void onFinishInputView(boolean f){super.onFinishInputView(f);sp.autoPause();if(v!=null)v.release();}
 public void onDestroy(){sp.release();super.onDestroy();}
 boolean open(){AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);return music&&!secret&&a.getRingerMode()==2&&a.getMode()==0;}
 String status(){AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);
  return !music?"tap ♪":secret?"private box":a.getRingerMode()!=2?"phone silent":a.getMode()!=0?"in call":a.getStreamVolume(3)==0?"volume is 0":"sound on";}
 void caps(){InputConnection c=getCurrentInputConnection();EditorInfo e=getCurrentInputEditorInfo();
  if(shift!=2&&c!=null&&e!=null)shift=c.getCursorCapsMode(e.inputType)!=0?1:0;v.invalidate();}

 void press(Key k){InputConnection c=getCurrentInputConnection();String s=k.k;
  if(s.equals("♪")){music=!music;p.edit().putBoolean("m",music).apply();if(open())sp.play(notes[10],1,1,1,0,1);}
  else if(s.equals("mode")){keys=!keys;p.edit().putBoolean("k",keys).apply();}
  else if(s.equals("chords")){chords=!chords;p.edit().putBoolean("c",chords).apply();}
  else if(s.equals("⌨"))((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();
  else if(s.equals("⇧")){long now=SystemClock.uptimeMillis();if(shift==2)shift=0;else if(now-tapped<400)shift=2;else shift=1-shift;tapped=shift==0&&now-tapped<400?0:now;}
  else if(s.equals("?123")){layer=1;v.build();}else if(s.equals("ABC")){layer=0;v.build();}else if(s.equals("☺")){layer=2;v.tab(items(0).isEmpty()?1:0);v.build();}
  else if(s.equals("=\\<")){layer=3;v.build();}else if(s.equals("123")){layer=4;v.build();}
  else if(s.startsWith("tab")){v.tab(s.charAt(3)-'0');v.build();}
  else if(c==null)return;
  else if(s.equals("⌫")){sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);caps();}
  else if(s.equals("⏎")){phrase(true);sendKeyChar('\n');caps();}
  else{String t=s.equals("space")?" ":shift>0&&layer==0?s.toUpperCase(Locale.ROOT):s;c.commitText(t,1);tapped=0;
   boolean letter=t.length()==1&&Character.isLetter(t.charAt(0));
   if(letter){sound(t.charAt(0),k);if(shift==1)shift=0;}
   if(" .,!?;:".contains(t)){phrase(false);if(t.equals(" "))caps();}
   if((layer==1||layer==3)&&!s.equals("space")&&!".,".contains(t)&&!Character.isDigit(t.charAt(0))){layer=0;v.build();caps();}}
  v.invalidate();}

 void sound(char x,Key k){if(!open())return;long now=SystemClock.uptimeMillis(),d=now-lastNote;if(d<40)return;lastNote=now;int n=-1;
  if(keys){for(int r=0;r<3;r++){int i=ROWS[r].indexOf(Character.toLowerCase(x));if(i>=0)n=(2-r)*5+i+(Character.isUpperCase(x)?5:0);}}
  else n=Integer.parseInt(flow[step++%64]);
  if(n<0)return;float g=d<150?.7f:1f;sp.play(notes[n],g,g,1,0,1);v.bx=k.r.centerX();v.bt=now;}
 void phrase(boolean enter){if(!open()||!chords)return;CharSequence q=getCurrentInputConnection().getTextBeforeCursor(64,0);if(q==null)return;
  String s=q.toString();if(!enter&&s.length()>0)s=s.substring(0,s.length()-1);
  while(s.length()>0){int cp=s.codePointBefore(s.length());if(cp>=0x1F000||cp==0xFE0F||cp==0x200D||Character.getType(cp)==Character.OTHER_SYMBOL)s=s.substring(0,s.length()-Character.charCount(cp));else break;}
  s=s.toLowerCase(Locale.ROOT);long now=SystemClock.uptimeMillis();
  for(int i=0;i<PH.length;i++){int at=s.length()-PH[i].length();if(at>=0&&s.endsWith(PH[i])&&(at==0||!Character.isLetterOrDigit(s.charAt(at-1)))){
    int id=PID[i];if(now-played[id]<4000)return;played[id]=now;sp.stop(stream);stream=sp.play(ch[id],.8f,.8f,2,0,1);v.st=now;return;}}}

 static class Key{String k;RectF r;boolean black;Key(String k,RectF r,boolean b){this.k=k;this.r=r;black=b;}}

 class Board extends View{
  List<Key> all=new ArrayList<Key>();SparseArray<Key> down=new SparseArray<Key>();Paint q=new Paint(1);Handler h=new Handler();
  float u,bx;long bt,st;int held=-1;
  OverScroller sc;VelocityTracker vt;List<String> list=new ArrayList<String>();int cat=1,gid=-1,pick=-1,slop;float scroll,gx,gy,ly;boolean drag;
  Runnable repeat=new Runnable(){public void run(){sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);h.postDelayed(this,60);}};
  Board(Context c){super(c);setBackgroundColor(Color.BLACK);u=getResources().getDisplayMetrics().density;
   if(getResources().getConfiguration().screenHeightDp<500)u*=.62f;
   sc=new OverScroller(c);slop=ViewConfiguration.get(c).getScaledTouchSlop();}
  void release(){h.removeCallbacks(repeat);held=-1;down.clear();endGrid();invalidate();}
  void endGrid(){gid=-1;pick=-1;drag=false;if(vt!=null){vt.recycle();vt=null;}}
  void tab(int t){cat=t;list=items(t);scroll=0;sc.forceFinished(true);}
  float max(){return Math.max(0,(list.size()+7)/8*44*u-184*u);}
  int index(float x,float y){int i=(int)((y-46*u+scroll)/(44*u))*8+Math.min(7,(int)(x*8/getWidth()));return i>=0&&i<list.size()?i:-1;}
  protected void onMeasure(int w,int ht){setMeasuredDimension(MeasureSpec.getSize(w),(int)(292*u));}
  protected void onSizeChanged(int a,int b,int c,int d){build();}
  void add(String k,float x,float w,float y,float ht,boolean b){float c=getWidth()/10f;all.add(new Key(k,new RectF(x*c,y*u,(x+w)*c,(y+ht)*u),b));}
  void line(String s,float x,float y){for(int i=0;i<s.length();i++)add(""+s.charAt(i),x+i,1,y,54,false);}
  void bottom(String a,String b){add("ABC",0,1.5f,230,54,true);add("123",1.5f,1,230,54,true);add(a,2.5f,1,230,54,true);add("space",3.5f,4,230,54,false);add(b,7.5f,1,230,54,true);add("⏎",8.5f,1.5f,230,54,true);}
  void build(){all.clear();down.clear();endGrid();
   if(layer==2){for(int i=0;i<10;i++)add("tab"+i,i,1,0,44,true);
    add("ABC",0,2,230,54,true);add("space",2,6,230,54,false);add("⌫",8,2,230,54,true);invalidate();return;}
   String[] top={"♪","mode","chords","⌨"};float[] tw={1.5f,2,2.5f,1.5f},tx={0,1.5f,3.5f,8.5f};
   for(int i=0;i<4;i++)add(top[i],tx[i],tw[i],0,44,true);
   if(layer==0){line(ROWS[0],0,68);line(ROWS[1],.5f,122);add("⇧",0,1.5f,176,54,true);line(ROWS[2],1.5f,176);add("⌫",8.5f,1.5f,176,54,true);
    add("?123",0,1.5f,230,54,true);add(",",1.5f,1,230,54,true);add("☺",2.5f,1,230,54,true);add("space",3.5f,4,230,54,false);add(".",7.5f,1,230,54,true);add("⏎",8.5f,1.5f,230,54,true);}
   else if(layer==1){line("1234567890",0,68);line("@#£_&-+()/",0,122);add("=\\<",0,1.5f,176,54,true);line("*\"':;!?",1.5f,176);add("⌫",8.5f,1.5f,176,54,true);bottom(",",".");}
   else if(layer==3){line("~`|•√π÷×¶∆",0,68);line("$₹€¥^°={}\\",0,122);add("?123",0,1.5f,176,54,true);line("%©®™✓[]",1.5f,176);add("⌫",8.5f,1.5f,176,54,true);bottom("<",">");}
   else{String[][] g={{"+","1","2","3","⌫"},{"-","4","5","6","%"},{"*","7","8","9","/"}};
    for(int r=0;r<3;r++)for(int i=0;i<5;i++)add(g[r][i],i*2,2,68+r*54,54,i==0||i==4);
    add("ABC",0,2,230,54,true);add(",",2,1,230,54,true);add("?123",3,1,230,54,true);add("0",4,2,230,54,false);add(".",6,2,230,54,true);add("⏎",8,2,230,54,true);}
   invalidate();}
  void shape(Canvas c,RectF r,int col){float t=4*u,b=10*u;Path a=new Path();a.addRoundRect(r,new float[]{t,t,t,t,b,b,b,b},Path.Direction.CW);q.setStyle(Paint.Style.FILL);q.setColor(col);c.drawPath(a,q);}
  void text(Canvas c,String s,float x,float y,float size){q.setStyle(Paint.Style.FILL);q.setTextSize(size*u);c.drawText(s,x,y-(q.ascent()+q.descent())/2,q);}
  protected void onDraw(Canvas c){q.setTextAlign(Paint.Align.CENTER);
   for(Key k:all){boolean on=down.indexOfValue(k)>=0,lit=(k.k.equals("⇧")&&shift>0)||(k.k.equals("♪")&&music)||(k.k.equals("chords")&&chords),black=k.black&&!lit;
    RectF r=new RectF(k.r);r.inset(2*u,3*u);
    if(k.k.startsWith("tab")){int t=k.k.charAt(3)-'0';if(t==cat)shape(c,r,0xff3a3a3a);q.setColor(Color.WHITE);text(c,TABS[t],r.centerX(),r.centerY(),19);continue;}
    if(on)shape(c,r,black?0xff444444:0xffc9c9c9);else{shape(c,r,black?0xff3a3a3a:0xffa2a4a6);r.bottom-=3*u;shape(c,r,black?0xff1c1c1c:0xfff5f5f5);}
    String s=k.k;if(s.equals("space"))s="KeyTiles";else if(s.equals("mode"))s=keys?"Keys":"Flow";else if(s.equals("chords"))s="Chords";else if(s.equals("☺"))s="😀";
    else if(s.equals("⇧")&&shift==2)s="⇪";else if(layer==0&&shift>0&&s.length()==1&&Character.isLetter(s.charAt(0)))s=s.toUpperCase(Locale.ROOT);
    q.setColor(black?Color.WHITE:0xff111111);text(c,s,r.centerX(),r.centerY(),s.codePointCount(0,s.length())>1?15:22);}
   if(layer==2){if(sc.computeScrollOffset()){scroll=sc.getCurrY();postInvalidateOnAnimation();}
    float cw=getWidth()/8f,ht=44*u;c.save();c.clipRect(0,46*u,getWidth(),230*u);q.setColor(Color.WHITE);
    if(list.isEmpty())text(c,"No recent emojis yet",getWidth()/2f,138*u,15);
    for(int i=(int)(scroll/ht)*8;i<list.size();i++){float x=(i%8)*cw,y=46*u+(i/8)*ht-scroll;if(y>230*u)break;
     if(i==pick){shape(c,new RectF(x,y,x+cw,y+ht),0xff444444);q.setColor(Color.WHITE);}text(c,list.get(i),x+cw/2,y+ht/2,27);}
    c.restore();return;}
   q.setColor(0xffaaaaaa);text(c,status(),getWidth()*.725f,22*u,11);
   long now=SystemClock.uptimeMillis();float a=Math.max(0,1-(now-bt)/250f),w=Math.max(0,1-(now-st)/600f),y=58*u,end=getWidth()-8*u;
   Path l=new Path();l.moveTo(8*u,y);
   if(w>0)l.quadTo(getWidth()/2f,y-16*u*w,end,y);else{if(a>0){l.lineTo(bx-24*u,y);l.quadTo(bx,y-12*u*a,bx+24*u,y);}l.lineTo(end,y);}
   q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(2*u);q.setColor(music&&!secret?Color.WHITE:0x55ffffff);c.drawPath(l,q);
   if(a>0||w>0)postInvalidateOnAnimation();}
  public boolean onTouchEvent(MotionEvent e){int act=e.getActionMasked(),i=e.getActionIndex(),id=e.getPointerId(i);
   if(vt!=null)vt.addMovement(e);
   if(act==0||act==5){float x=e.getX(i),y=e.getY(i);
    if(layer==2&&y>=46*u&&y<230*u){if(gid>=0){if(!drag&&pick>=0)emoji(list.get(pick));endGrid();}
     boolean moving=!sc.isFinished();sc.forceFinished(true);gid=id;gx=x;gy=ly=y;pick=moving?-1:index(x,y);vt=VelocityTracker.obtain();vt.addMovement(e);}
    else for(Key k:new ArrayList<Key>(all))if(k.r.contains(x,y)){
      h.removeCallbacks(repeat);down.put(id,k);press(k);if(k.k.equals("⌫")){held=id;h.postDelayed(repeat,400);}break;}}
   else if(act==2&&gid>=0){int n=e.findPointerIndex(gid);if(n>=0){float x=e.getX(n),y=e.getY(n);
     if(!drag&&(Math.abs(y-gy)>slop||Math.abs(x-gx)>slop*3)){drag=true;pick=-1;ly=y;}
     if(drag){scroll=Math.max(0,Math.min(max(),scroll+ly-y));ly=y;}}}
   else if(act==1||act==6){if(id==gid){if(drag){vt.computeCurrentVelocity(1000);sc.fling(0,(int)scroll,0,(int)-vt.getYVelocity(gid),0,0,0,(int)max());}
      else if(pick>=0)emoji(list.get(pick));endGrid();}
     else{if(id==held){h.removeCallbacks(repeat);held=-1;caps();}down.remove(id);}}
   else if(act==3)release();
   invalidate();return true;}
 }
}
