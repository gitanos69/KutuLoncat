package id.mccibitung.kutuloncat;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import java.io.*;
import java.util.*;

public class OutletDatabaseActivity extends Activity {
 private static final int Y=0xffffd43b, BG=0xff171717, PANEL=0xff292929, WHITE=Color.WHITE, MUTED=0xffbbbbbb;
 private SharedPreferences prefs; private JSONArray rows=new JSONArray(); private int idx; private boolean importing;
 private LinearLayout root; private TextView name,coords,progress,status; private MapView map; private Marker marker; private Button go,prev,next,done,skip,stop,find,load;
 private boolean routeOpened=false;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("outlet_database",MODE_PRIVATE);try{rows=new JSONArray(prefs.getString("rows","[]"));}catch(Exception ignored){}idx=Math.max(0,Math.min(rows.length()-1,prefs.getInt("idx",0)));draw();refresh();}
 private GradientDrawable bg(int c,int radius){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(radius));return d;}
 private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private void addRow(LinearLayout l){root.addView(l,new LinearLayout.LayoutParams(-1,-2));}
 private Button button(LinearLayout l,String label,int color,int ink,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextSize(14);b.setTextColor(ink);b.setTypeface(null,Typeface.BOLD);b.setPadding(dp(4),0,dp(4),0);b.setMinHeight(0);b.setMinimumHeight(0);b.setBackground(bg(color,8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(40),1);p.setMargins(dp(3),dp(3),dp(3),dp(3));l.addView(b,p);b.setOnClickListener(v->action.run());return b;}
 private void draw(){
  root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);root.setPadding(dp(10),dp(6),dp(10),dp(5));setContentView(root);
  TextView title=text("KUTU LONCAT",22,Y,true);title.setGravity(Gravity.CENTER);root.addView(title);
  TextView sub=text("DATABASE OUTLET • MC CIBITUNG",11,MUTED,false);sub.setGravity(Gravity.CENTER);root.addView(sub);
  LinearLayout top=row();load=button(top,"IMPORT EXCEL",PANEL,WHITE,()->pick());find=button(top,"CARI OUTLET",PANEL,WHITE,()->search());addRow(top);
  FrameLayout mapFrame=new FrameLayout(this);mapFrame.setBackground(bg(PANEL,12));mapFrame.setClipToOutline(true);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,0,1);mp.setMargins(dp(3),dp(3),dp(3),dp(5));root.addView(mapFrame,mp);
  map=new MapView(this);map.setTileSource(TileSourceFactory.MAPNIK);map.setMultiTouchControls(true);map.getController().setZoom(14.0);map.getController().setCenter(new GeoPoint(-6.26,107.10));mapFrame.addView(map,new FrameLayout.LayoutParams(-1,-1));
  TextView attribution=text("© OpenStreetMap contributors",10,0xff333333,false);attribution.setBackgroundColor(0xddffffff);attribution.setPadding(dp(4),dp(2),dp(4),dp(2));FrameLayout.LayoutParams ap=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);mapFrame.addView(attribution,ap);attribution.setOnClickListener(v->openUrl("https://www.openstreetmap.org/copyright"));
  LinearLayout zoom=new LinearLayout(this);zoom.setOrientation(1);FrameLayout.LayoutParams zp=new FrameLayout.LayoutParams(dp(43),-2,Gravity.TOP|Gravity.END);zp.setMargins(dp(4),dp(8),dp(8),dp(4));mapFrame.addView(zoom,zp);
  for(String label:new String[]{"+","−","◎"}){Button b=new Button(this);b.setText(label);b.setTextSize(20);b.setTextColor(Color.BLACK);b.setBackground(bg(0xfffafafa,8));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(40));p.bottomMargin=dp(5);zoom.addView(b,p);b.setOnClickListener(v->{if(label.equals("+"))map.getController().zoomIn();else if(label.equals("−"))map.getController().zoomOut();else center();});}
  progress=text("0 / 0",12,Y,true);root.addView(progress);name=text("Belum ada database",20,WHITE,true);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);root.addView(name);coords=text("Import Excel berisi nama dan koordinat",12,MUTED,false);coords.setSingleLine(true);root.addView(coords);status=text("",12,MUTED,false);root.addView(status);
  LinearLayout main=row();go=button(main,"▶ BUKA RUTE",Y,0xff111111,()->navigate());addRow(main);
  LinearLayout nav=row();prev=button(nav,"‹ PREV",PANEL,WHITE,()->move(-1));next=button(nav,"NEXT ›",PANEL,WHITE,()->move(1));addRow(nav);
  LinearLayout actions=row();done=button(actions,"✓ SELESAI",0xff245b35,WHITE,()->mark("Selesai"));skip=button(actions,"SKIP",PANEL,WHITE,()->mark("Bermasalah"));stop=button(actions,"RESET TUJUAN",0xffa32e2e,WHITE,()->{routeOpened=false;refreshStatus();toast("Tujuan aktif direset. Tutup navigasi di aplikasi Maps jika masih berjalan.");});addRow(actions);
  TextView foot=text("asr_why v.0.0.2",10,MUTED,false);foot.setGravity(Gravity.CENTER);root.addView(foot);
 }
 private JSONObject selected(){return rows.optJSONObject(idx);}
 private void center(){JSONObject o=selected();if(o==null)return;map.getController().setZoom(17.0);map.getController().animateTo(new GeoPoint(o.optDouble("lat"),o.optDouble("long")));}
 private void refreshStatus(){JSONObject o=selected();status.setText(o==null?"": "Status: "+o.optString("status","Belum input")+(routeOpened?"  •  Tujuan dibuka di Maps":""));stop.setEnabled(routeOpened);}
 private void refresh(){int completed=0,problem=0;for(int i=0;i<rows.length();i++){JSONObject o=rows.optJSONObject(i);if(o==null)continue;if("Selesai".equals(o.optString("status")))completed++;else if("Bermasalah".equals(o.optString("status")))problem++;}JSONObject o=selected();progress.setText((o==null?0:idx+1)+" / "+rows.length()+"  •  Selesai "+completed+"  •  Skip "+problem);boolean has=o!=null;for(Button b:new Button[]{go,done,skip,find})b.setEnabled(has);prev.setEnabled(has&&idx>0);next.setEnabled(has&&idx<rows.length()-1);if(marker!=null){map.getOverlays().remove(marker);marker=null;}if(!has){name.setText("Belum ada database");coords.setText("Import Excel berisi nama dan koordinat");}else{name.setText(o.optString("nama"));coords.setText(String.format(Locale.US,"Lat %.7f  |  Long %.7f",o.optDouble("lat"),o.optDouble("long")));marker=new Marker(map);marker.setPosition(new GeoPoint(o.optDouble("lat"),o.optDouble("long")));marker.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);marker.setTitle(o.optString("nama"));map.getOverlays().add(marker);center();}map.invalidate();refreshStatus();}
 private void persist(){prefs.edit().putString("rows",rows.toString()).putInt("idx",idx).apply();}
 private void move(int delta){if(rows.length()==0)return;idx=Math.max(0,Math.min(rows.length()-1,idx+delta));routeOpened=false;persist();refresh();}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private boolean openUrl(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));return true;}catch(ActivityNotFoundException e){toast("Tidak ada aplikasi pembuka link");return false;}}
 private void navigate(){JSONObject o=selected();if(o==null)return;String dest=o.optDouble("lat")+","+o.optDouble("long");routeOpened=true;refreshStatus();String url="https://www.google.com/maps/dir/?api=1&destination="+Uri.encode(dest)+"&travelmode=driving";if(!openUrl(url)){routeOpened=false;refreshStatus();}}
 private void mark(String value){JSONObject o=selected();if(o==null)return;int selectedIndex=idx;AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(value.equals("Selesai")?"Konfirmasi selesai":"Lewati outlet").setNegativeButton("Batal",null);if(value.equals("Selesai")){b.setMessage("Tandai "+o.optString("nama")+" selesai setelah pekerjaan benar-benar dilakukan?").setPositiveButton("Ya",(d,w)->saveStatus(selectedIndex,value,""));}else{EditText why=new EditText(this);why.setHint("Alasan (opsional)");b.setView(why).setPositiveButton("Skip",(d,w)->saveStatus(selectedIndex,value,why.getText().toString()));}b.show();}
 private void saveStatus(int i,String s,String reason){JSONObject o=rows.optJSONObject(i);if(o==null)return;try{o.put("status",s);o.put("alasan",reason);idx=Math.min(rows.length()-1,i+1);routeOpened=false;persist();refresh();}catch(JSONException e){toast("Progres gagal disimpan");}}
 private void search(){if(rows.length()==0)return;LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(dp(12),dp(8),dp(12),dp(8));EditText q=new EditText(this);q.setHint("Nama toko");q.setSingleLine(true);layout.addView(q);ListView list=new ListView(this);layout.addView(list,new LinearLayout.LayoutParams(-1,dp(320)));ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,labels);list.setAdapter(adapter);Runnable update=()->{labels.clear();ids.clear();String key=q.getText().toString().trim().toLowerCase(Locale.ROOT);for(int i=0;i<rows.length();i++){JSONObject o=rows.optJSONObject(i);if(o!=null&&o.optString("nama").toLowerCase(Locale.ROOT).contains(key)){labels.add(o.optString("nama")+" • "+o.optString("status"));ids.add(i);}}adapter.notifyDataSetChanged();};AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Cari outlet").setView(layout).setNegativeButton("Tutup",null).create();q.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){update.run();}public void afterTextChanged(Editable e){}});list.setOnItemClickListener((a,v,i,id)->{idx=ids.get(i);routeOpened=false;persist();refresh();dialog.dismiss();});update.run();dialog.show();}
 private void pick(){if(importing)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,10);}
 private String key(JSONObject o){return o.optString("nama").trim().toLowerCase(Locale.ROOT)+"|"+o.optDouble("long")+"|"+o.optDouble("lat");}
 private void confirm(JSONArray fresh){Map<String,JSONObject> old=new HashMap<>();Set<String> duplicate=new HashSet<>();for(int i=0;i<rows.length();i++){JSONObject o=rows.optJSONObject(i);if(o!=null&&old.put(key(o),o)!=null)duplicate.add(key(o));}Map<String,Integer> counts=new HashMap<>();for(int i=0;i<fresh.length();i++){String k=key(fresh.optJSONObject(i));counts.put(k,counts.containsKey(k)?counts.get(k)+1:1);}int preserved=0;for(int i=0;i<fresh.length();i++){JSONObject o=fresh.optJSONObject(i);String k=key(o);JSONObject p=old.get(k);if(p!=null&&!duplicate.contains(k)&&counts.get(k)==1){try{o.put("status",p.optString("status","Belum input"));o.put("alasan",p.optString("alasan"));preserved++;}catch(JSONException ignored){}}}new AlertDialog.Builder(this).setTitle("Import database").setMessage(fresh.length()+" outlet terbaca. "+preserved+" outlet cocok dengan database lama. Progres lainnya akan diganti.").setNegativeButton("Batal",null).setPositiveButton("Import",(d,w)->{rows=fresh;idx=0;routeOpened=false;persist();refresh();}).show();}
 @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=10||res!=RESULT_OK||data==null||data.getData()==null)return;Uri u=data.getData();importing=true;load.setEnabled(false);toast("Membaca database…");new Thread(()->{try(InputStream in=getContentResolver().openInputStream(u)){JSONArray fresh=DatabaseImport.load(DatabaseImport.read(in));runOnUiThread(()->{if(isFinishing()||isDestroyed())return;importing=false;load.setEnabled(true);confirm(fresh);});}catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;importing=false;load.setEnabled(true);toast("Import gagal: "+e.getMessage());});}}).start();}
 @Override public void onResume(){super.onResume();if(map!=null)map.onResume();}
 @Override public void onPause(){if(map!=null)map.onPause();super.onPause();}
 @Override protected void onDestroy(){if(map!=null)map.onDetach();super.onDestroy();}
}
