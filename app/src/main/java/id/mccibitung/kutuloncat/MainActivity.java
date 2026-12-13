package id.mccibitung.kutuloncat;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

import org.osmdroid.config.Configuration;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.tileprovider.tilesource.XYTileSource;

import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class MainActivity extends Activity {
    private static final int YELLOW=0xFFFFD000, DARK=0xFF101010, WHITE=0xFFF5F5F5, GRAY=0xFFB0B0B0;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private MapView mapView; private Marker marker;
    private EditText coords, search; private TextView location, status; private Button jump;
    private double lat=-6.24213, lon=107.13759;
    private android.content.SharedPreferences prefs;
    private int lookupId; private boolean permissionPending;
    private String seenError="";
    private final Runnable refresh=new Runnable(){ public void run(){
        jump.setText(MockService.active?"■  STOP":"➤  LONCAT");
        jump.setBackground(bg(MockService.active?0xFFFF6464:YELLOW,24,0));
        status.setText(MockService.active?"●  SIMULASI AKTIF (MOCK)":"○  SIMULASI NONAKTIF");
        status.setTextColor(MockService.active?YELLOW:GRAY);
        String error=MockService.error;
        if(!error.isEmpty()&&!error.equals(seenError)){seenError=error; toast(error);}
        if(error.isEmpty())seenError="";
        handler.postDelayed(this,500);
    }};
    @Override public void onCreate(Bundle saved){super.onCreate(saved); prefs=getSharedPreferences("local",MODE_PRIVATE);
        getWindow().setStatusBarColor(DARK); getWindow().setNavigationBarColor(DARK); getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        double[] previous=parse(prefs.getString("last","-6.24213,107.13759")); if(previous!=null){lat=previous[0];lon=previous[1];}
        FrameLayout root=new FrameLayout(this); root.setBackgroundColor(DARK); setContentView(root);

        Configuration.getInstance().setUserAgentValue("KutuLoncat/0.0.2 (https://github.com/gitanos69/KutuLoncat)");
        File base=new File(getFilesDir(),"osm");
        base.mkdirs();
        Configuration.getInstance().setOsmdroidBasePath(base);
        Configuration.getInstance().setOsmdroidTileCache(new File(base,"tiles"));
        mapView=new MapView(this);
        mapView.setTileSource(new XYTileSource("OSM",0,19,256,".png",new String[]{"https://tile.openstreetmap.org/"},"OpenStreetMap contributors"));
        mapView.setMultiTouchControls(true);
        root.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
        mapView.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver(){
            public boolean singleTapConfirmedHelper(GeoPoint p){select(p.getLatitude(),p.getLongitude(),false);return true;}
            public boolean longPressHelper(GeoPoint p){select(p.getLatitude(),p.getLongitude(),false);return true;}
        }));
        drawMarker(true);
        LinearLayout top=vertical(); FrameLayout.LayoutParams topP=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP); topP.setMargins(dp(12),dp(8),dp(12),0);root.addView(top,topP);
        LinearLayout brand=horizontal();brand.setGravity(Gravity.CENTER_VERTICAL);brand.setPadding(dp(10),dp(6),dp(4),dp(6));brand.setBackground(bg(DARK,18,0));
        ImageView logo=new ImageView(this);logo.setImageResource(id.mccibitung.kutuloncat.R.drawable.logo);brand.addView(logo,new LinearLayout.LayoutParams(dp(40),dp(40)));
        LinearLayout words=vertical();TextView title=txt("KUTU LONCAT",23,YELLOW,true);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD_ITALIC);words.addView(title);words.addView(txt("PROPERTY OF MC CIBITUNG",9,GRAY,true));brand.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        Button menu=btn("⋮",DARK,WHITE);menu.setTextSize(24);brand.addView(menu,new LinearLayout.LayoutParams(dp(46),dp(46)));menu.setOnClickListener(v->menu(v));top.addView(brand);
        LinearLayout bar=horizontal();bar.setPadding(dp(8),0,dp(3),0);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setBackground(bg(WHITE,24,0));LinearLayout.LayoutParams barP=new LinearLayout.LayoutParams(-1,dp(48));barP.topMargin=dp(8);top.addView(bar,barP);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(DARK);search.setHintTextColor(0xFF555555);search.setHint("Cari alamat, tempat, koordinat…");search.setTextSize(14);search.setBackgroundColor(Color.TRANSPARENT);search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);bar.addView(search,new LinearLayout.LayoutParams(0,-1,1));Button go=btn("⌕",WHITE,DARK);go.setTextSize(27);bar.addView(go,new LinearLayout.LayoutParams(dp(48),-1));go.setOnClickListener(v->search());search.setOnEditorActionListener((v,a,e)->{search();return true;});
        
        TextView credit=txt("© OpenStreetMap contributors",10,DARK,false);
        credit.setBackgroundColor(WHITE);
        credit.setGravity(Gravity.RIGHT);
        top.addView(credit);
        credit.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.openstreetmap.org/copyright"))));
        LinearLayout controls=vertical();FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(dp(48),-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL);cp.rightMargin=dp(12);root.addView(controls,cp);addControl(controls,"▱",()->mapTypes());addControl(controls,"⊙",()->current());addControl(controls,"★",()->saveFavorite());addControl(controls,"+",()->{mapView.getController().zoomIn();});addControl(controls,"−",()->{mapView.getController().zoomOut();});
        LinearLayout panel=vertical();panel.setPadding(dp(12),dp(10),dp(12),dp(9));panel.setBackground(bg(DARK,20,0xFF444444));FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);pp.setMargins(dp(10),0,dp(10),dp(8));root.addView(panel,pp);
        LinearLayout locRow=horizontal();locRow.setGravity(Gravity.CENTER_VERTICAL);location=txt("Lokasi terpilih",14,WHITE,true);location.setMaxLines(2);locRow.addView(location,new LinearLayout.LayoutParams(0,-2,1));Button copy=btn("SALIN",DARK,YELLOW);locRow.addView(copy,new LinearLayout.LayoutParams(dp(72),dp(36)));copy.setOnClickListener(v->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Koordinat",format(lat,lon)));toast("Koordinat disalin");});panel.addView(locRow);
        panel.addView(txt("KOORDINAT (LATITUDE, LONGITUDE)",10,GRAY,true));LinearLayout coordRow=horizontal();coordRow.setGravity(Gravity.CENTER_VERTICAL);coordRow.setBackground(bg(0xFF191919,14,YELLOW));coordRow.setPadding(dp(7),dp(3),dp(3),dp(3));coords=new EditText(this);coords.setSingleLine(true);coords.setTextSize(16);coords.setTextColor(WHITE);coords.setBackgroundColor(Color.TRANSPARENT);coords.setSelectAllOnFocus(true);coords.setText(format(lat,lon));coords.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);coordRow.addView(coords,new LinearLayout.LayoutParams(0,dp(46),1));Button paste=btn("PASTE",YELLOW,DARK);coordRow.addView(paste,new LinearLayout.LayoutParams(dp(86),dp(43)));paste.setOnClickListener(v->paste());coords.setOnEditorActionListener((v,a,e)->{applyInput();hideKeyboard();return true;});panel.addView(coordRow);
        jump=btn("➤  LONCAT",YELLOW,DARK);jump.setTextSize(21);jump.setTypeface(Typeface.DEFAULT,Typeface.BOLD_ITALIC);LinearLayout.LayoutParams jp=new LinearLayout.LayoutParams(-1,dp(48));jp.topMargin=dp(8);panel.addView(jump,jp);jump.setOnClickListener(v->toggle());status=txt("○  SIMULASI NONAKTIF",10,GRAY,true);status.setGravity(Gravity.CENTER);panel.addView(status);
        TextView foot=txt("asr_why v.0.0.2",11,GRAY,false);foot.setGravity(Gravity.CENTER);panel.addView(foot);root.setFocusableInTouchMode(true);root.requestFocus(); handler.post(refresh);
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private TextView txt(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private Button btn(String t,int color,int ink){Button b=new Button(this);b.setText(t);b.setTextColor(ink);b.setTextSize(13);b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(3),0,dp(3),0);b.setBackground(bg(color,12,0));return b;}
    private void addControl(LinearLayout box,String label,Runnable click){Button b=btn(label,DARK,YELLOW);b.setTextSize(23);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(44));p.bottomMargin=dp(5);box.addView(b,p);b.setOnClickListener(v->click.run());}
    private static String format(double a,double b){return String.format(Locale.US,"%.6f,%.6f",a,b);}
    private static double[] parse(String s){if(s==null)return null;String[] a=s.trim().split("[,;\\s]+");if(a.length!=2)return null;try{double x=Double.parseDouble(a[0]),y=Double.parseDouble(a[1]);if(Double.isFinite(x)&&Double.isFinite(y)&&Math.abs(x)<=90&&Math.abs(y)<=180)return new double[]{x,y};}catch(NumberFormatException ignored){}return null;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void hideKeyboard(){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(coords.getWindowToken(),0);coords.clearFocus();search.clearFocus();}

    private void drawMarker(boolean move){
        GeoPoint p=new GeoPoint(lat,lon);
        if(marker==null){
            marker=new Marker(mapView);
            marker.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);
            marker.setTitle("Lokasi terpilih");
            marker.setDraggable(true);
            marker.setOnMarkerDragListener(new Marker.OnMarkerDragListener(){
                public void onMarkerDragStart(Marker m){}
                public void onMarkerDrag(Marker m){}
                public void onMarkerDragEnd(Marker m){select(m.getPosition().getLatitude(),m.getPosition().getLongitude(),false);}
            });
            mapView.getOverlays().add(marker);
        }
        marker.setPosition(p);
        if(move){
            mapView.getController().setZoom(16.0);
            mapView.getController().setCenter(p);
        }
        mapView.invalidate();
    }
    private void select(double a,double b,boolean move){lat=a;lon=b;coords.setText(format(a,b));location.setText("Lokasi terpilih · "+format(a,b));prefs.edit().putString("last",format(a,b)).apply();drawMarker(move);}
    private boolean applyInput(){double[] p=parse(coords.getText().toString());if(p==null){toast("Koordinat tidak valid. Format: -6.24213,107.13759");return false;}select(p[0],p[1],true);return true;}
    private void paste(){android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ClipData data=c.getPrimaryClip();if(data==null||data.getItemCount()==0){toast("Clipboard kosong");return;}double[] p=parse(data.getItemAt(0).coerceToText(this).toString());if(p==null){toast("Clipboard bukan pasangan koordinat yang valid");return;}select(p[0],p[1],true);hideKeyboard();}
    private void search(){String q=search.getText().toString().trim();if(q.isEmpty())return;hideKeyboard();double[] p=parse(q);if(p!=null){select(p[0],p[1],true);return;}if(!Geocoder.isPresent()){toast("Pencarian alamat tidak tersedia di HP ini");return;}int token=++lookupId;worker.execute(()->{try{List<Address> results=new Geocoder(this,new Locale("id","ID")).getFromLocationName(q,8);runOnUiThread(()->{if(isFinishing()||token!=lookupId)return;if(results==null||results.isEmpty()){toast("Alamat tidak ditemukan");return;}String[] labels=new String[results.size()];for(int i=0;i<labels.length;i++){Address a=results.get(i);labels[i]=a.getAddressLine(0)!=null?a.getAddressLine(0):format(a.getLatitude(),a.getLongitude());}new AlertDialog.Builder(this).setTitle("Hasil pencarian").setItems(labels,(d,i)->{Address a=results.get(i);select(a.getLatitude(),a.getLongitude(),true);location.setText(labels[i]);}).show();});}catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&token==lookupId)toast("Pencarian gagal. Cek koneksi internet.");});}});}
    private boolean hasLocation(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private void current(){if(MockService.active){toast("Stop simulasi sebelum mencari GPS asli");return;}if(!hasLocation()){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},2);return;}try{LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);Location best=null;for(String provider:lm.getProviders(true)){Location l=lm.getLastKnownLocation(provider);if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;}if(best!=null)select(best.getLatitude(),best.getLongitude(),true);else toast("GPS belum mendapatkan lokasi. Coba lagi setelah GPS aktif.");}catch(SecurityException e){toast("Izin lokasi diperlukan");}}
    private void toggle(){if(MockService.active){stopService(new Intent(this,MockService.class));return;}if(!applyInput())return;hideKeyboard();if(!hasLocation()){permissionPending=true;requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},1);return;}startMock();}
    private void startMock(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!prefs.getBoolean("notified",false)){prefs.edit().putBoolean("notified",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},3);return;}try{Intent i=new Intent(this,MockService.class).putExtra("lat",lat).putExtra("lon",lon);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);save("history",format(lat,lon));}catch(Exception e){toast("Tidak dapat memulai simulasi. Periksa izin aplikasi.");}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==1&&permissionPending){permissionPending=false;if(hasLocation())startMock();else toast("Izin lokasi dibutuhkan");}else if(r==2&&hasLocation())current();else if(r==3&&hasLocation())startMock();}
    private void menu(View anchor){PopupMenu m=new PopupMenu(this,anchor);String[] names={"Beranda","Favorit","Riwayat","Jenis peta","Database Outlet","Import CSV","Pengaturan","Panduan penggunaan","Donasi (Buat Kopi)"};for(String n:names)m.getMenu().add(n);m.setOnMenuItemClickListener(item->{switch(item.getTitle().toString()){case "Favorit":showList("favorites","Lokasi favorit");break;case "Riwayat":showList("history","Riwayat");break;case "Jenis peta":mapTypes();break;case "Database Outlet":startActivity(new Intent(this,OutletDatabaseActivity.class));break;case "Import CSV":Intent f=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(f,11);break;case "Pengaturan":new AlertDialog.Builder(this).setTitle("Pengaturan").setItems(new String[]{"Opsi pengembang Android","Pengaturan lokasi"},(d,i)->{try{startActivity(new Intent(i==0?Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS:Settings.ACTION_LOCATION_SOURCE_SETTINGS));}catch(Exception e){toast("Buka Pengaturan Android secara manual");}}).show();break;case "Panduan penggunaan":new AlertDialog.Builder(this).setTitle("Panduan simulasi GPS").setMessage("1. Aktifkan Opsi pengembang Android.\n2. Pilih KUTU LONCAT sebagai aplikasi lokasi tiruan.\n3. Pilih titik uji lalu tekan LONCAT.\n4. Tekan STOP untuk mengakhiri.\nGunakan untuk pengujian yang berizin. Aplikasi tidak menyembunyikan status mock atau melewati validasi pihak lain.").setPositiveButton("OK",null).show();break;case "Donasi (Buat Kopi)":new AlertDialog.Builder(this).setTitle("☕ Traktir Developer Kopi").setMessage("Terima kasih sudah mendukung KUTU LONCAT!\nDonasi sukarela. Metode pembayaran belum tersedia.").setPositiveButton("Tutup",null).show();break;}return true;});m.show();}

    private void mapTypes(){
        new AlertDialog.Builder(this).setTitle("Jenis peta")
        .setMessage("OpenStreetMap - Peta jalan")
        .setPositiveButton("OK",null).show();
    }
    private ArrayList<String> list(String key){ArrayList<String> l=new ArrayList<>();try{JSONArray a=new JSONArray(prefs.getString(key,"[]"));for(int i=0;i<a.length();i++)l.add(a.getString(i));}catch(JSONException ignored){}return l;}
    private void persist(String key,List<String> l){prefs.edit().putString(key,new JSONArray(l).toString()).apply();}
    private void save(String key,String value){ArrayList<String> l=list(key);l.remove(value);l.add(0,value);if(l.size()>300)l.remove(l.size()-1);persist(key,l);}
    private void saveFavorite(){if(!applyInput())return;save("favorites",format(lat,lon));toast("Lokasi disimpan ke favorit");}
    private void showList(String key,String title){ArrayList<String> l=list(key);if(l.isEmpty()){toast("Belum ada lokasi");return;}new AlertDialog.Builder(this).setTitle(title).setItems(l.toArray(new String[0]),(d,i)->{double[] p=parse(l.get(i));if(p!=null)select(p[0],p[1],true);}).setNeutralButton("Hapus semua",(d,i)->new AlertDialog.Builder(this).setMessage("Hapus semua "+title.toLowerCase(Locale.ROOT)+"?").setPositiveButton("Hapus",(x,y)->persist(key,Collections.emptyList())).setNegativeButton("Batal",null).show()).setNegativeButton("Tutup",null).show();}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==11&&result==RESULT_OK&&data!=null&&data.getData()!=null){android.net.Uri uri=data.getData();worker.execute(()->{ArrayList<String> imported=new ArrayList<>();try(BufferedReader br=new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri),java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=br.readLine())!=null&&imported.size()<300){double[] p=parse(line.replace("\"","").replace("\uFEFF",""));if(p!=null)imported.add(format(p[0],p[1]));}runOnUiThread(()->{if(isFinishing())return;if(imported.isEmpty()){toast("CSV harus berisi pasangan latitude,longitude per baris");return;}ArrayList<String> all=list("favorites");for(String s:imported)if(!all.contains(s)&&all.size()<300)all.add(s);persist("favorites",all);toast("CSV diproses: "+imported.size()+" koordinat valid");});}catch(Exception e){runOnUiThread(()->toast("File tidak dapat dibaca"));}});}}
    @Override protected void onStart(){super.onStart();} @Override protected void onResume(){super.onResume();if(mapView!=null)mapView.onResume();} @Override protected void onPause(){if(mapView!=null)mapView.onPause();super.onPause();} @Override protected void onStop(){super.onStop();} @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);worker.shutdownNow();if(mapView!=null)mapView.onDetach();super.onDestroy();} @Override public void onLowMemory(){super.onLowMemory();} @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);}
}
