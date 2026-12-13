package id.mccibitung.kutuloncat;

import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;

final class DatabaseImport {
 static byte[] read(InputStream in) throws IOException {
  if(in==null) throw new IOException("File tidak terbaca");
  ByteArrayOutputStream o=new ByteArrayOutputStream(); byte[] b=new byte[8192]; int n;
  while((n=in.read(b))!=-1){if(o.size()+n>12000000)throw new IOException("File terlalu besar");o.write(b,0,n);}return o.toByteArray();
 }
 static String norm(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
 static int[] header(List<String> r){int[] h={-1,-1,-1,-1}; for(int i=0;i<r.size();i++){
  String k=norm(r.get(i));
  if(Arrays.asList("namatoko","namaoutlet","outletname","storename","nama","outlet","toko","retailername","namaretailer","shopname","name").contains(k))h[0]=i;
  if(Arrays.asList("longitude","long","lon","lng","outletlongitude","bujur").contains(k))h[1]=i;
  if(Arrays.asList("latitude","lat","outletlatitude","lintang").contains(k))h[2]=i;
  if(Arrays.asList("longlat","latlong","koordinat","coordinates","longitudelatitude","latitudelongitude","longlatgabungan").contains(k))h[3]=i;
 }return h;}
 static String cell(List<String> r,int i){return i>=0&&i<r.size()?r.get(i).trim():"";}
 static int headerRow(List<List<String>> all){for(int i=0;i<Math.min(30,all.size());i++){int[] h=header(all.get(i));if(h[0]>=0&&((h[1]>=0&&h[2]>=0)||h[3]>=0))return i;}return -1;}
 static JSONArray convert(List<List<String>> all) throws Exception {
  int start=headerRow(all);if(start<0)throw new IOException("Kolom nama dan koordinat tidak ditemukan");int[] h=header(all.get(start));JSONArray result=new JSONArray();
  for(int i=start+1;i<all.size();i++){
   List<String> r=all.get(i);String name=cell(r,h[0]);if(name.isEmpty())continue;
   try{String lo=cell(r,h[1]).replace(',','.'),la=cell(r,h[2]).replace(',','.');
    if((lo.isEmpty()||la.isEmpty())&&h[3]>=0){String v=cell(r,h[3]).replace("(","").replace(")","");String[] xy=v.contains(";")?v.split(";"):v.split("\\s*,\\s*|\\s+");if(xy.length!=2)throw new Exception();double a=Double.parseDouble(xy[0].trim().replace(',','.')),b=Double.parseDouble(xy[1].trim().replace(',','.'));String key=norm(cell(all.get(start),h[3]));boolean latFirst;if(key.startsWith("lat"))latFirst=true;else if(key.startsWith("long"))latFirst=false;else if(Math.abs(a)>90)latFirst=false;else if(Math.abs(b)>90)latFirst=true;else throw new Exception();lo=Double.toString(latFirst?b:a);la=Double.toString(latFirst?a:b);}
    double x=Double.parseDouble(lo),y=Double.parseDouble(la);if(!Double.isFinite(x)||!Double.isFinite(y)||Math.abs(x)>180||Math.abs(y)>90)throw new Exception();JSONObject o=new JSONObject();o.put("nama",name);o.put("long",x);o.put("lat",y);o.put("status","Belum input");result.put(o);
   }catch(Exception e){throw new IOException("Koordinat tidak valid pada baris data "+(i+1)+": "+name);}
  }if(result.length()==0)throw new IOException("Tidak ada outlet");return result;
 }
 static List<List<String>> csv(String raw,char sep) throws IOException {List<List<String>> a=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder b=new StringBuilder();boolean q=false;for(int i=0;i<raw.length();i++){char c=raw.charAt(i);if(c=='"'){if(q&&i+1<raw.length()&&raw.charAt(i+1)=='"'){b.append(c);i++;}else q=!q;}else if(!q&&c==sep){row.add(b.toString());b.setLength(0);}else if(!q&&(c=='\r'||c=='\n')){if(c=='\r'&&i+1<raw.length()&&raw.charAt(i+1)=='\n')i++;row.add(b.toString());a.add(row);row=new ArrayList<>();b.setLength(0);}else b.append(c);}if(q)throw new IOException("Kutip CSV belum ditutup");if(b.length()>0||!row.isEmpty()){row.add(b.toString());a.add(row);}return a;}
 static XmlPullParser xml(byte[] b) throws Exception {XmlPullParser p=Xml.newPullParser();p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);p.setInput(new ByteArrayInputStream(b),null);return p;}
 static List<String> strings(byte[] b) throws Exception {List<String> a=new ArrayList<>();if(b==null)return a;XmlPullParser p=xml(b);StringBuilder s=null;for(int e=p.getEventType();e!=XmlPullParser.END_DOCUMENT;e=p.next()){if(e==XmlPullParser.START_TAG){if(p.getName().equals("si"))s=new StringBuilder();else if(p.getName().equals("t")&&s!=null)s.append(p.nextText());}else if(e==XmlPullParser.END_TAG&&p.getName().equals("si")&&s!=null){a.add(s.toString());s=null;}}return a;}
 static int col(String ref,int fallback){if(ref==null)return fallback;int n=0;for(char c:ref.toUpperCase(Locale.ROOT).toCharArray()){if(c<'A'||c>'Z')break;n=n*26+c-'A'+1;if(n>16384)return 16384;}return n==0?fallback:n-1;}
 static List<List<String>> sheet(byte[] b,List<String> shared) throws Exception {List<List<String>> a=new ArrayList<>();List<String> row=null;XmlPullParser p=xml(b);for(int e=p.getEventType();e!=XmlPullParser.END_DOCUMENT;e=p.next()){if(e==XmlPullParser.START_TAG){if(p.getName().equals("row"))row=new ArrayList<>();else if(p.getName().equals("c")&&row!=null){int c=col(p.getAttributeValue(null,"r"),row.size());String type=p.getAttributeValue(null,"t");int depth=p.getDepth();StringBuilder v=new StringBuilder();while(p.next()!=XmlPullParser.END_DOCUMENT){if(p.getEventType()==XmlPullParser.END_TAG&&p.getDepth()==depth)break;if(p.getEventType()==XmlPullParser.START_TAG&&(p.getName().equals("v")||p.getName().equals("t")))v.append(p.nextText());}String s=v.toString();if("s".equals(type)&&!s.isEmpty())s=shared.get(Integer.parseInt(s));if(c<1024){while(row.size()<=c)row.add("");row.set(c,s);}}}else if(e==XmlPullParser.END_TAG&&p.getName().equals("row")&&row!=null){a.add(row);row=null;if(a.size()>20000)throw new IOException("Terlalu banyak baris");}}return a;}
 static JSONArray load(byte[] data) throws Exception {
  if(data.length<2)throw new IOException("File kosong");if(data[0]==80&&data[1]==75){Map<String,byte[]> files=new TreeMap<>();long total=0;try(ZipInputStream z=new ZipInputStream(new ByteArrayInputStream(data))){ZipEntry e;byte[] buf=new byte[8192];while((e=z.getNextEntry())!=null){String n=e.getName();boolean keep=n.equals("xl/sharedStrings.xml")||n.matches("xl/worksheets/sheet[0-9]+\\.xml");ByteArrayOutputStream o=new ByteArrayOutputStream();int k;while((k=z.read(buf))!=-1){total+=k;if(total>30000000)throw new IOException("Excel terlalu besar");if(keep)o.write(buf,0,k);}if(keep)files.put(n,o.toByteArray());z.closeEntry();}}List<String> shared=strings(files.get("xl/sharedStrings.xml"));for(Map.Entry<String,byte[]> e:files.entrySet()){if(!e.getKey().startsWith("xl/worksheets/"))continue;List<List<String>> a=sheet(e.getValue(),shared);if(headerRow(a)>=0)return convert(a);}throw new IOException("Sheet database tidak ditemukan");}
  if((data[0]&255)==208&&(data[1]&255)==207)throw new IOException("Simpan XLS sebagai XLSX terlebih dahulu");String raw=new String(data,(data[0]&255)==255&&(data[1]&255)==254?StandardCharsets.UTF_16LE:(data[0]&255)==254&&(data[1]&255)==255?StandardCharsets.UTF_16BE:StandardCharsets.UTF_8).replaceFirst("^\uFEFF","");for(char sep:new char[]{';',',','\t'}){List<List<String>> a=csv(raw,sep);if(headerRow(a)>=0)return convert(a);}throw new IOException("Header CSV tidak dikenali");
 }
}
