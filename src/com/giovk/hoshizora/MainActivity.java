package com.giovk.hoshizora;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    static class Arc { String name,cat,rarity,effect,source; int max; }
    final List<Arc> all=new ArrayList<>(), shown=new ArrayList<>();
    final String[] cats={"Tutte","Warframe","Primarie","Secondarie","Melee","Kitgun","Zaw","Operatore","Amp","Tektolyst Artifact"};
    final String[] states={"Tutti","Mancanti","In corso","Completi"};
    SharedPreferences prefs; BaseAdapter adapter; TextView progress,heroNumber,menuHero,menuDetails; EditText search;
    TextView catLabel,stateLabel; int catIdx=0,stateIdx=0; ProgressBar bar; View drawer,scrim;
    View homeView,checklistView; TextView onlineMembers,totalMembers,discordUpdated; String currentSection="home";
    static final int REQ_EXPORT=1701,REQ_IMPORT=1702;
    GradientDrawable card(int fill,int stroke,int radius){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));if(stroke!=0)g.setStroke(dp(1),stroke);return g;}
    // Branch 1.7.0-b: vetro a strati (pannelli semitrasparenti con riflesso in alto)
    GradientDrawable glass(int fill,int stroke,int radius){
        int top=Color.argb(Math.min(255,Color.alpha(fill)+28),Math.min(255,Color.red(fill)+22),Math.min(255,Color.green(fill)+22),Math.min(255,Color.blue(fill)+22));
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,fill});
        g.setCornerRadius(dp(radius)); if(stroke!=0)g.setStroke(dp(1),stroke); return g;
    }
    // Branch 1.7.0-b: luce ambiente diffusa Hoshizora (alone dorato + luce stellare, nessun finestrino)
    class AmbientView extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        AmbientView(Context c){super(c);}
        protected void onDraw(Canvas canvas){
            int w=getWidth(),h=getHeight(); if(w==0||h==0)return;
            paint.setShader(new RadialGradient(w*0.88f,h*0.04f,w*0.85f,Color.argb(88,245,183,49),Color.TRANSPARENT,Shader.TileMode.CLAMP));
            canvas.drawRect(0,0,w,h,paint);
            paint.setShader(new RadialGradient(w*0.06f,h*0.92f,w*0.9f,Color.argb(72,70,110,220),Color.TRANSPARENT,Shader.TileMode.CLAMP));
            canvas.drawRect(0,0,w,h,paint);
            paint.setShader(new RadialGradient(w*0.5f,h*0.42f,w*0.75f,Color.argb(36,180,200,255),Color.TRANSPARENT,Shader.TileMode.CLAMP));
            canvas.drawRect(0,0,w,h,paint);
            paint.setShader(null);
        }
    }
    final int GOLD=Color.rgb(245,183,49),NAVY=Color.rgb(8,14,36),MUTED=Color.rgb(190,200,228);
    final int GLASS=Color.argb(158,14,24,54),GLASS2=Color.argb(184,22,36,76),GLASS_DONE=Color.argb(168,16,52,44);
    final int STROKE_GOLD=Color.argb(128,245,183,49),STROKE_SOFT=Color.argb(96,150,175,235),STROKE_DONE=Color.argb(160,120,255,170),GREEN=Color.rgb(120,255,170);
    String appVersion(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "1.0.0-c";}}
    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    int need(int max){return max==3?10:21;}
    int rank(Arc a,int copies){
        int[] t=a.max==3?new int[]{1,3,6,10}:new int[]{1,3,6,10,15,21};
        int r=-1; for(int i=0;i<t.length;i++) if(copies>=t[i]) r=i; return r;
    }
    int copies(Arc a){return prefs.getInt(a.name,0);}
    void setCopies(Arc a,int c){prefs.edit().putInt(a.name,Math.max(0,Math.min(need(a.max),c))).apply(); refresh();}
    void load(){
        try{
            InputStream in=getAssets().open("arcanes.json"); ByteArrayOutputStream b=new ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n;
            while((n=in.read(buf))>0)b.write(buf,0,n);
            JSONArray arr=new JSONArray(b.toString("UTF-8"));
            for(int i=0;i<arr.length();i++){JSONObject o=arr.getJSONObject(i);Arc a=new Arc();a.name=o.getString("name");a.cat=o.getString("cat");a.max=o.getInt("max");a.rarity=o.optString("rarity");a.effect=o.optString("effect");a.source=o.optString("source");all.add(a);}
        }catch(Exception e){Toast.makeText(this,"Errore catalogo: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
    void refresh(){
        String q=search==null?"":search.getText().toString().trim().toLowerCase(Locale.ROOT);
        String cat=cats[catIdx];
        int st=stateIdx;
        shown.clear();
        for(Arc a:all){
            int c=copies(a);
            if(!cat.equals("Tutte")&&!a.cat.equals(cat))continue;
            if(st==1&&c>0)continue; if(st==2&&(c==0||c>=need(a.max)))continue; if(st==3&&c<need(a.max))continue;
            if(!q.isEmpty()&&!a.name.toLowerCase(Locale.ROOT).contains(q))continue;
            shown.add(a);
        }
        int complete=0,owned=0,totalNeed=0,have=0;
        for(Arc a:all){int c=copies(a);totalNeed+=need(a.max);have+=Math.min(c,need(a.max));if(c>0)owned++;if(c>=need(a.max))complete++;}
        int pct=totalNeed==0?0:(int)Math.round(100.0*have/totalNeed);
        if(bar!=null)bar.setProgress(pct);
        if(heroNumber!=null)heroNumber.setText(complete+"/"+all.size());
        if(menuHero!=null)menuHero.setText(complete+"/"+all.size());
        if(menuDetails!=null)menuDetails.setText("Posseduti "+owned+"  •  Copie "+have+"/"+totalNeed+" ("+pct+"%)");
        progress.setText("Posseduti "+owned+"  •  Copie "+have+"/"+totalNeed+" ("+pct+"%)  •  Mostrati "+shown.size()+"\nSalvataggio locale automatico");
        adapter.notifyDataSetChanged();
    }
    TextView tv(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
    Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextSize(16);b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(NAVY);b.setBackground(card(GOLD,0,16));b.setMinWidth(dp(48));b.setMinHeight(dp(48));b.setPadding(dp(16),0,dp(16),0);return b;}
    Button btnGlass(String s){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(GOLD);b.setBackground(glass(GLASS2,STROKE_GOLD,16));b.setMinWidth(dp(48));b.setMinHeight(dp(48));b.setPadding(dp(16),0,dp(16),0);return b;}

    String catIt(String c){if(c.equals("Melee"))return "Corpo a corpo";if(c.equals("Tektolyst Artifact"))return "Artefatto Tektolyst";return c;}
    String[] catsIt(){String[] r=new String[cats.length];for(int i=0;i<cats.length;i++)r[i]=catIt(cats[i]);return r;}
    interface SelectorCallback{void onPick(int pos);}
    // Filtro chiuso: riga di vetro con etichetta e freccia singola.
    LinearLayout filterRow(String initial,TextView[] labelOut){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16),dp(8),dp(16),dp(8));row.setMinimumHeight(dp(48));row.setBackground(glass(GLASS2,STROKE_GOLD,16));
        TextView t=tv(initial,16,Color.WHITE,true);t.setSingleLine(true);labelOut[0]=t;
        row.addView(t,new LinearLayout.LayoutParams(0,-2,1f));
        TextView arrow=tv("▾",16,GOLD,true);arrow.setGravity(Gravity.CENTER);
        row.addView(arrow,new LinearLayout.LayoutParams(-2,-2));
        return row;
    }
    // Filtro aperto: pannello di vetro Hoshizora, scelta segnata con ✦ oro.
    void showSelector(String title,final String[] items,int selected,final SelectorCallback cb){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.argb(242,28,42,88),Color.argb(242,8,14,36)});
        bg.setCornerRadius(dp(24));bg.setStroke(dp(1),STROKE_GOLD);box.setBackground(bg);box.setPadding(dp(24),dp(24),dp(24),dp(24));
        TextView star=tv("✦  H O S H I Z O R A  ✦",12,GOLD,true);star.setGravity(Gravity.CENTER);star.setLetterSpacing(0.16f);box.addView(star);
        TextView t=tv(title,20,GOLD,true);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,dp(16));box.addView(t);
        LinearLayout options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv=new ScrollView(this);sv.addView(options);
        box.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
        final AlertDialog dlg=new AlertDialog.Builder(this).setView(box).create();
        for(int k=0;k<items.length;k++){
            final int pos=k; boolean sel=pos==selected;
            Button o=new Button(this);o.setText((sel?"✦  ":"      ")+items[pos]);o.setTextSize(16);
            o.setTypeface(sel?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);o.setTextColor(sel?GOLD:Color.WHITE);
            o.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);o.setPadding(dp(16),0,dp(16),0);
            o.setMinWidth(0);o.setMinHeight(dp(48));o.setBackground(glass(sel?GLASS2:GLASS,sel?STROKE_GOLD:STROKE_SOFT,16));
            o.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();cb.onPick(pos);}});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.setMargins(0,0,0,dp(8));options.addView(o,lp);
        }
        Button close=btn("CHIUDI");close.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();}});
        LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,dp(48));clp.setMargins(0,dp(8),0,0);box.addView(close,clp);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){
            public void onDismiss(android.content.DialogInterface d){updateDialogShowing=false;}
        });
        dlg.show();
        Window w=dlg.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.92),(int)(getResources().getDisplayMetrics().heightPixels*(items.length>5?0.82:0.56)));}
    }
    void addMenuSection(LinearLayout panel,String label){
        TextView t=tv(label,12,GOLD,true);t.setLetterSpacing(0.16f);t.setPadding(0,dp(16),0,dp(8));panel.addView(t);
    }
    void addMenuRow(LinearLayout panel,String icon,String label,boolean accent,View.OnClickListener click){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(glass(accent?GLASS2:GLASS,accent?STROKE_GOLD:STROKE_SOFT,16));
        row.setPadding(dp(16),dp(8),dp(16),dp(8));row.setMinimumHeight(dp(48));
        TextView ic=tv(icon,16,GOLD,true);ic.setGravity(Gravity.CENTER);row.addView(ic,new LinearLayout.LayoutParams(dp(24),-2));
        TextView lb=tv(label,16,Color.WHITE,accent);lb.setPadding(dp(8),0,0,0);row.addView(lb,new LinearLayout.LayoutParams(0,-2,1f));
        TextView chev=tv("›",20,MUTED,false);chev.setGravity(Gravity.CENTER);row.addView(chev,new LinearLayout.LayoutParams(-2,-2));
        row.setOnClickListener(click);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.setMargins(0,0,0,dp(8));panel.addView(row,lp);
    }
    void showDialog(String title,String subtitle,String body){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.argb(238,28,42,88),Color.argb(238,8,14,36)});
        bg.setCornerRadius(dp(24));bg.setStroke(dp(1),STROKE_GOLD);box.setBackground(bg);box.setPadding(dp(24),dp(24),dp(24),dp(24));
        TextView star=tv("✦  H O S H I Z O R A  ✦",12,GOLD,true);star.setGravity(Gravity.CENTER);box.addView(star);
        TextView t=tv(title,20,GOLD,true);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,0);box.addView(t);
        if(subtitle!=null&&!subtitle.isEmpty()){TextView st=tv(subtitle,12,MUTED,false);st.setGravity(Gravity.CENTER);st.setPadding(0,dp(8),0,0);box.addView(st);}
        ScrollView sv=new ScrollView(this);TextView b=tv(body,16,Color.WHITE,false);b.setLineSpacing(dp(8),1f);b.setPadding(0,dp(16),0,dp(8));sv.addView(b);
        box.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
        final AlertDialog dlg=new AlertDialog.Builder(this).setView(box).create();
        Button close=btn("CHIUDI");close.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();}});
        LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,dp(48));clp.setMargins(0,dp(16),0,0);box.addView(close,clp);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){
            public void onDismiss(android.content.DialogInterface d){updateDialogShowing=false;}
        });
        dlg.show();
        Window w=dlg.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.92), (int)(getResources().getDisplayMetrics().heightPixels*0.82));}
    }

    void openUrl(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(Exception e){Toast.makeText(this,"Impossibile aprire il link",Toast.LENGTH_LONG).show();}
    }
    void showSection(String section){
        currentSection=section;
        if(homeView!=null)homeView.setVisibility(section.equals("home")?View.VISIBLE:View.GONE);
        if(checklistView!=null)checklistView.setVisibility(section.equals("arcani")?View.VISIBLE:View.GONE);
        toggleDrawer(false);
        if(section.equals("arcani"))refresh();
    }
    String formatCount(int value){
        return java.text.NumberFormat.getIntegerInstance(Locale.ITALY).format(value);
    }
    void setDiscordCounts(int online,int total,String updatedText){
        if(onlineMembers!=null)onlineMembers.setText(online>=0?formatCount(online):"—");
        if(totalMembers!=null)totalMembers.setText(total>=0?formatCount(total):"—");
        if(discordUpdated!=null)discordUpdated.setText(updatedText);
    }
    void fetchDiscordCounts(){
        int cachedOnline=prefs.getInt("discord_online",-1);
        int cachedTotal=prefs.getInt("discord_total",-1);
        if(cachedOnline>=0||cachedTotal>=0)setDiscordCounts(cachedOnline,cachedTotal,"Ultimo dato salvato • aggiorno da Discord…");
        else setDiscordCounts(-1,-1,"Carico i dati da Discord…");
        new Thread(new Runnable(){public void run(){
            try{
                java.net.URL url=new java.net.URL("https://discord.com/api/v10/invites/buufpFS?with_counts=true");
                java.net.HttpURLConnection conn=(java.net.HttpURLConnection)url.openConnection();
                conn.setConnectTimeout(8000);conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept","application/json");
                conn.setRequestProperty("User-Agent","Hoshizora-Android");
                int status=conn.getResponseCode();
                InputStream in=status>=200&&status<300?conn.getInputStream():conn.getErrorStream();
                if(in==null)throw new IOException("Discord non risponde");
                ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))>0)b.write(buf,0,n);
                in.close();
                if(status<200||status>=300)throw new IOException("Discord HTTP "+status);
                JSONObject invite=new JSONObject(b.toString("UTF-8"));
                final int online=invite.optInt("approximate_presence_count",-1);
                final int total=invite.optInt("approximate_member_count",-1);
                if(online<0&&total<0)throw new IOException("Conteggi Discord non disponibili");
                prefs.edit().putInt("discord_online",online).putInt("discord_total",total).putLong("discord_updated",System.currentTimeMillis()).apply();
                runOnUiThread(new Runnable(){public void run(){
                    String time=new java.text.SimpleDateFormat("HH:mm",Locale.ITALY).format(new java.util.Date());
                    setDiscordCounts(online,total,"Dati approssimativi Discord • aggiornati alle "+time);
                }});
            }catch(final Exception e){
                runOnUiThread(new Runnable(){public void run(){
                    int online=prefs.getInt("discord_online",-1);
                    int total=prefs.getInt("discord_total",-1);
                    if(online>=0||total>=0)setDiscordCounts(online,total,"Non riesco ad aggiornare ora • mostro l’ultimo dato salvato");
                    else setDiscordCounts(-1,-1,"Dati Discord non disponibili ora • riprova tra poco");
                }});
            }
        }}).start();
    }
    LinearLayout homeCard(LinearLayout parent,String title,String body){
        LinearLayout cardBox=new LinearLayout(this);cardBox.setOrientation(LinearLayout.VERTICAL);
        cardBox.setBackground(glass(GLASS,STROKE_SOFT,24));cardBox.setPadding(dp(16),dp(16),dp(16),dp(16));
        TextView t=tv(title,20,GOLD,true);cardBox.addView(t);
        if(body!=null&&!body.isEmpty()){
            TextView b=tv(body,16,Color.WHITE,false);b.setLineSpacing(dp(8),1f);b.setPadding(0,dp(8),0,0);cardBox.addView(b);
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(16),0,0);parent.addView(cardBox,lp);
        return cardBox;
    }
    void addHomeButton(LinearLayout parent,String label,boolean primary,View.OnClickListener click){
        Button b=primary?btn(label):btnGlass(label);
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.setMargins(0,dp(16),0,0);parent.addView(b,lp);
    }
    void showInfo(Arc a){
        int cc=copies(a),rr=rank(a,cc);
        String sub=catIt(a.cat)+(a.rarity.isEmpty()?"":"  •  "+a.rarity)+"  •  "+(rr<0?"Non posseduto":"Rango "+rr+"/"+a.max)+"  •  Copie "+cc+"/"+need(a.max);
        String body="✦ EFFETTO (rango massimo)\n"+(a.effect.isEmpty()?"—":a.effect)+"\n\n✦ DOVE SI PRENDE\n"+(a.source.isEmpty()?"—":a.source)+"\n\n✦ COPIE PER IL MASSIMO\n"+need(a.max)+" copie totali per il rango "+a.max+".";
        showDialog(a.name,sub,body);
    }
    void showTutorial(){
        showDialog("Tutorial","Checklist Arcani Hoshizora",
        "✦ CERCA E FILTRA\nUsa la ricerca per nome, il primo menu per il tipo (Warframe, Primarie, Secondarie, Corpo a corpo, Kitgun, Zaw, Operatore, Amp, Artefatto Tektolyst) e il secondo per lo stato: Mancanti, In corso, Completi.\n\n✦ SEGNA LE COPIE\nCon − e + cambi le copie possedute, con MAX imposti il massimo e con 0 azzeri. Il rango si calcola da solo dalle copie.\n\n✦ INFO ARCANO\nTocca il tasto INFO (o la scheda) per vedere effetto a rango massimo e dove si prende.\n\n✦ SALVATAGGIO\nTutto si salva automaticamente sul telefono: chiudi e riapri senza perdere nulla, anche aggiornando l'app.\n\n✦ IMPORTA ED ESPORTA\nDal menu laterale puoi esportare i dati in un file JSON per conservarli o passarli su un altro telefono, e importarli di nuovo. Prima di importare l'app chiede conferma perché i dati attuali vengono sostituiti.");
    }


    String exportJson(){
        try{
            JSONObject root=new JSONObject();
            root.put("app","Hoshizora Checklist Arcani Warframe");
            root.put("format",1);
            root.put("version",appVersion());
            root.put("exported_at",new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ",Locale.ROOT).format(new java.util.Date()));
            JSONObject cp=new JSONObject();
            for(Arc a:all) cp.put(a.name,copies(a));
            root.put("copies",cp);
            return root.toString(2);
        }catch(Exception e){return "{}";}
    }
    void startExport(){
        toggleDrawer(false);
        final String[] choices={"Salva file JSON","Condividi JSON"};
        new AlertDialog.Builder(this).setTitle("Esporta dati").setItems(choices,new android.content.DialogInterface.OnClickListener(){
            public void onClick(android.content.DialogInterface d,int which){
                if(which==0){
                    Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("application/json");
                    i.putExtra(Intent.EXTRA_TITLE,"hoshizora-checklist-arcani.json");
                    try{startActivityForResult(i,REQ_EXPORT);}catch(Exception e){Toast.makeText(MainActivity.this,"Nessuna app per salvare il file",Toast.LENGTH_LONG).show();}
                }else{
                    Intent i=new Intent(Intent.ACTION_SEND);
                    i.setType("application/json");
                    i.putExtra(Intent.EXTRA_SUBJECT,"Hoshizora Checklist Arcani - dati");
                    i.putExtra(Intent.EXTRA_TEXT,exportJson());
                    try{startActivity(Intent.createChooser(i,"Condividi dati checklist"));}catch(Exception e){Toast.makeText(MainActivity.this,"Condivisione non disponibile",Toast.LENGTH_LONG).show();}
                }
            }
        }).show();
    }
    void startImport(){
        toggleDrawer(false);
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","application/octet-stream"});
        try{startActivityForResult(i,REQ_IMPORT);}catch(Exception e){Toast.makeText(MainActivity.this,"Nessuna app per scegliere il file",Toast.LENGTH_LONG).show();}
    }
    String readUri(Uri uri) throws Exception{
        InputStream in=getContentResolver().openInputStream(uri);
        if(in==null) throw new IOException("File non leggibile");
        ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
        while((n=in.read(buf))>0){b.write(buf,0,n);if(b.size()>2000000)throw new IOException("File troppo grande");}
        in.close();return b.toString("UTF-8");
    }
    void confirmImport(String text){
        try{
            JSONObject root=new JSONObject(text);
            JSONObject cp=root.has("copies")?root.getJSONObject("copies"):root;
            final Map<String,Integer> incoming=new HashMap<>();
            int recognized=0,totalCopies=0,complete=0;
            for(Arc a:all){
                if(cp.has(a.name)){
                    int c=Math.max(0,Math.min(need(a.max),cp.optInt(a.name,0)));
                    incoming.put(a.name,c);recognized++;totalCopies+=c;if(c>=need(a.max))complete++;
                }
            }
            if(recognized==0){Toast.makeText(this,"File non valido: nessun arcano riconosciuto",Toast.LENGTH_LONG).show();return;}
            String msg="Il file contiene "+recognized+" arcani riconosciuti su "+all.size()+", "+totalCopies+" copie totali e "+complete+" arcani completi.\n\nImportando, i dati attuali verranno sostituiti. Gli arcani non presenti nel file verranno impostati a 0. Continuare?";
            new AlertDialog.Builder(this).setTitle("Conferma importazione").setMessage(msg)
              .setNegativeButton("Annulla",null)
              .setPositiveButton("Importa",new android.content.DialogInterface.OnClickListener(){
                public void onClick(android.content.DialogInterface d,int which){
                    SharedPreferences.Editor ed=prefs.edit();
                    for(Arc a:all) ed.putInt(a.name,incoming.containsKey(a.name)?incoming.get(a.name):0);
                    ed.apply();refresh();
                    Toast.makeText(MainActivity.this,"Dati importati correttamente",Toast.LENGTH_LONG).show();
                }
              }).show();
        }catch(Exception e){Toast.makeText(this,"File JSON non valido",Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(requestCode==REQ_EXPORT){
            try{
                OutputStream out=getContentResolver().openOutputStream(uri,"wt");
                if(out==null)throw new IOException("File non scrivibile");
                out.write(exportJson().getBytes("UTF-8"));out.close();
                Toast.makeText(this,"Dati esportati correttamente",Toast.LENGTH_LONG).show();
            }catch(Exception e){Toast.makeText(this,"Esportazione fallita: "+e.getMessage(),Toast.LENGTH_LONG).show();}
        }else if(requestCode==REQ_IMPORT){
            try{confirmImport(readUri(uri));}
            catch(Exception e){Toast.makeText(this,"Importazione fallita: "+e.getMessage(),Toast.LENGTH_LONG).show();}
        }
    }
    void toggleDrawer(boolean open){
        if(drawer==null)return;
        drawer.setVisibility(open?View.VISIBLE:View.GONE);
        scrim.setVisibility(open?View.VISIBLE:View.GONE);
    }
    // --- Aggiornamenti da GitHub Releases ---
    // Repository pubblico: a ogni apertura controlla l'ultima release; il popup
    // appare solo se la versione pubblicata è più recente di quella installata.
    static final String GITHUB_OWNER="Giovk";
    static final String GITHUB_REPO="Hoshizora-Hub";
    boolean updateDialogShowing=false;
    boolean hadExistingInstallData=false;
    int[] parseVersion(String v){
        try{
            String clean=v.trim(); if(clean.startsWith("v"))clean=clean.substring(1);
            int dash=clean.indexOf('-'); if(dash>=0)clean=clean.substring(0,dash);
            String[] parts=clean.split("\\."); int[] out=new int[3];
            for(int i=0;i<3&&i<parts.length;i++)out[i]=Integer.parseInt(parts[i]);
            return out;
        }catch(Exception e){return new int[]{0,0,0};}
    }
    boolean isNewer(String candidate,String current){
        int[] a=parseVersion(candidate),b=parseVersion(current);
        for(int i=0;i<3;i++){if(a[i]!=b[i])return a[i]>b[i];}
        return false;
    }
    void checkUpdates(final boolean manual){
        if(GITHUB_OWNER.isEmpty()){
            if(manual)Toast.makeText(this,"Aggiornamenti GitHub non ancora collegati",Toast.LENGTH_LONG).show();
            return;
        }
        if(manual)Toast.makeText(this,"Controllo aggiornamenti…",Toast.LENGTH_SHORT).show();
        new Thread(new Runnable(){public void run(){
            try{
                java.net.URL url=new java.net.URL("https://api.github.com/repos/"+GITHUB_OWNER+"/"+GITHUB_REPO+"/releases/latest");
                java.net.HttpURLConnection conn=(java.net.HttpURLConnection)url.openConnection();
                conn.setConnectTimeout(8000);conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept","application/vnd.github+json");
                conn.setRequestProperty("User-Agent","Hoshizora-Android");
                InputStream in=conn.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))>0)b.write(buf,0,n);
                in.close();
                JSONObject rel=new JSONObject(b.toString("UTF-8"));
                final String tag=rel.optString("tag_name","");
                final String notes=rel.optString("body","");
                String apkUrl="",apkName="";
                JSONArray assets=rel.optJSONArray("assets");
                if(assets!=null)for(int i=0;i<assets.length();i++){
                    JSONObject asset=assets.getJSONObject(i);String name=asset.optString("name","");
                    if(name.toLowerCase(Locale.ROOT).endsWith(".apk")){apkUrl=asset.optString("browser_download_url","");apkName=name;break;}
                }
                final String fApkUrl=apkUrl,fApkName=apkName;
                runOnUiThread(new Runnable(){public void run(){
                    if(!tag.isEmpty()&&isNewer(tag,appVersion())&&!fApkUrl.isEmpty()){
                        showUpdateDialog(tag,notes,fApkUrl,fApkName);
                    }else if(manual){
                        Toast.makeText(MainActivity.this,"Sei già alla versione più recente ("+appVersion()+")",Toast.LENGTH_LONG).show();
                    }
                }});
            }catch(final Exception e){
                if(manual)runOnUiThread(new Runnable(){public void run(){
                    Toast.makeText(MainActivity.this,"Controllo aggiornamenti non riuscito",Toast.LENGTH_LONG).show();
                }});
            }
        }}).start();
    }

    boolean canInstallUpdates(){
        return android.os.Build.VERSION.SDK_INT<26||getPackageManager().canRequestPackageInstalls();
    }
    String updateGuideText(){
        String permission=canInstallUpdates()
            ? "✓ L'autorizzazione è già attiva su questo telefono: puoi procedere direttamente con l'aggiornamento."
            : "⚠ Su questo telefono l'autorizzazione non è ancora attiva: quando provi ad aggiornare, Hoshizora ti manda nelle impostazioni Android per darla. Dopo averla data, riavvia Hoshizora (chiudila e riaprila) oppure, senza riavviarla, cerca di nuovo l'aggiornamento dal menu con «Controlla aggiornamenti»: poi procedi con l'aggiornamento.";
        return "✦ 1. AUTORIZZAZIONE A INSTALLARE ALTRE APP\nPer aggiornarsi da sola, Hoshizora deve avere l'autorizzazione Android che permette a un'app di installarne altre. Va data una volta sola, nelle impostazioni del telefono, alla voce per Hoshizora.\n\n"+permission+"\n\n✦ 2. VERIFICA DELL'APP DURANTE L'AGGIORNAMENTO\nDurante l'installazione Google Play Protect potrebbe chiedere di verificare l'app, con la finestra «Analisi dell'app consigliata»: è il controllo normale per le app fuori dal Play Store. Premi «Analizza l'app» e lascia che il controllo finisca: poi l'aggiornamento si installa.\n\n✦ 3. DOPO L'AGGIORNAMENTO\nAlla prima apertura della nuova versione Hoshizora ti ringrazia. I tuoi dati restano salvati.";
    }
    void showUpdateGuide(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.argb(238,28,42,88),Color.argb(238,8,14,36)});
        bg.setCornerRadius(dp(24));bg.setStroke(dp(1),STROKE_GOLD);box.setBackground(bg);box.setPadding(dp(24),dp(24),dp(24),dp(24));
        TextView star=tv("✦  H O S H I Z O R A  ✦",12,GOLD,true);star.setGravity(Gravity.CENTER);box.addView(star);
        TextView t=tv("Come aggiornare l'app",20,GOLD,true);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,0);box.addView(t);
        TextView st=tv("Autorizzazioni e verifica dell'app",12,MUTED,false);st.setGravity(Gravity.CENTER);st.setPadding(0,dp(8),0,0);box.addView(st);
        ScrollView sv=new ScrollView(this);TextView b=tv(updateGuideText(),16,Color.WHITE,false);b.setLineSpacing(dp(8),1f);b.setPadding(0,dp(16),0,dp(8));sv.addView(b);
        box.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
        final AlertDialog dlg=new AlertDialog.Builder(this).setView(box).create();
        if(!canInstallUpdates()){
            Button settings=btn("APRI LE AUTORIZZAZIONI");
            settings.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
                prefs.edit().putBoolean("awaiting_install_permission",true).apply();
                dlg.dismiss();
                try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}catch(Exception e){}
            }});
            LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,dp(48));slp.setMargins(0,dp(16),0,0);box.addView(settings,slp);
        }
        Button close=btnGlass("CHIUDI");close.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();}});
        LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,dp(48));clp.setMargins(0,dp(8),0,0);box.addView(close,clp);
        dlg.show();
        Window w=dlg.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.92),(int)(getResources().getDisplayMetrics().heightPixels*0.82));}
    }
    void showRestartAfterPermission(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.argb(242,28,42,88),Color.argb(242,8,14,36)});
        bg.setCornerRadius(dp(24));bg.setStroke(dp(1),STROKE_GOLD);box.setBackground(bg);box.setPadding(dp(24),dp(24),dp(24),dp(24));
        TextView star=tv("✦  H O S H I Z O R A  ✦",12,GOLD,true);star.setGravity(Gravity.CENTER);star.setLetterSpacing(0.16f);box.addView(star);
        TextView t=tv("Autorizzazione data ✓",20,GOLD,true);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,0);box.addView(t);
        TextView body=tv("Ora puoi riavviare Hoshizora (chiuderla e riaprirla): l'aggiornamento ti verrà riproposto all'apertura.\n\nOppure, senza riavviare l'app, puoi cercare di nuovo l'aggiornamento dal menu con «Controlla aggiornamenti» e procedere da lì.\n\nDurante l'installazione, se Google Play Protect chiede la verifica dell'app («Analisi dell'app consigliata»), premi «Analizza l'app».",16,Color.WHITE,false);
        body.setLineSpacing(dp(8),1f);body.setPadding(0,dp(16),0,dp(8));box.addView(body);
        final AlertDialog dlg=new AlertDialog.Builder(this).setView(box).create();
        Button restart=btn("RIAVVIA HOSHIZORA");
        restart.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
            try{
                Intent launch=getPackageManager().getLaunchIntentForPackage(getPackageName());
                Intent again=Intent.makeRestartActivityTask(launch.getComponent());
                startActivity(again);Runtime.getRuntime().exit(0);
            }catch(Exception e){dlg.dismiss();Toast.makeText(MainActivity.this,"Chiudi e riapri Hoshizora",Toast.LENGTH_LONG).show();}
        }});
        LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,dp(48));rlp.setMargins(0,dp(16),0,0);box.addView(restart,rlp);
        Button checkNow=btnGlass("CERCA AGGIORNAMENTO DAL MENU");
        checkNow.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();checkUpdates(true);}});
        LinearLayout.LayoutParams cnlp=new LinearLayout.LayoutParams(-1,dp(48));cnlp.setMargins(0,dp(8),0,0);box.addView(checkNow,cnlp);
        Button later=btnGlass("LA RIAVVIO IO DOPO");
        later.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();}});
        LinearLayout.LayoutParams llp=new LinearLayout.LayoutParams(-1,dp(48));llp.setMargins(0,dp(8),0,0);box.addView(later,llp);
        dlg.show();
        Window w=dlg.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.92),-2);}
    }
    boolean maybeShowRestartAfterPermission(){
        if(prefs!=null&&prefs.getBoolean("awaiting_install_permission",false)&&canInstallUpdates()){
            prefs.edit().putBoolean("awaiting_install_permission",false).apply();
            showRestartAfterPermission();
            return true;
        }
        return false;
    }
    void showUpdateDialog(final String tag,String notes,final String apkUrl,final String apkName){
        if(updateDialogShowing||isFinishing())return;
        updateDialogShowing=true;
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.argb(242,28,42,88),Color.argb(242,8,14,36)});
        bg.setCornerRadius(dp(24));bg.setStroke(dp(1),STROKE_GOLD);box.setBackground(bg);box.setPadding(dp(24),dp(24),dp(24),dp(24));
        TextView star=tv("✦  H O S H I Z O R A  ✦",12,GOLD,true);star.setGravity(Gravity.CENTER);star.setLetterSpacing(0.16f);box.addView(star);
        TextView t=tv("Vuoi aggiornare Hoshizora?",20,GOLD,true);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,0);box.addView(t);
        TextView st=tv("Versione "+tag.replace("v","")+"  •  hai la "+appVersion(),12,MUTED,false);st.setGravity(Gravity.CENTER);st.setPadding(0,dp(8),0,0);box.addView(st);
        ScrollView sv=new ScrollView(this);
        String warn=canInstallUpdates()
            ? "\n\n⚠ PRIMA DI AGGIORNARE\nL'autorizzazione a installare altre app è già attiva ✓. Durante l'installazione Google Play Protect potrebbe chiedere la verifica dell'app («Analisi dell'app consigliata»): premi «Analizza l'app» e lascia finire il controllo."
            : "\n\n⚠ PRIMA DI AGGIORNARE\nPer aggiornare, Hoshizora deve avere l'autorizzazione Android che permette a un'app di installarne altre, e su questo telefono non è ancora attiva: toccando SÌ, AGGIORNA ti mando nelle impostazioni per darla. Dopo averla data, riavvia Hoshizora (chiudila e riaprila) oppure cerca di nuovo l'aggiornamento dal menu con «Controlla aggiornamenti», senza riavviare l'app: poi procedi con l'aggiornamento.\nDurante l'installazione Google Play Protect potrebbe anche chiedere la verifica dell'app («Analisi dell'app consigliata»): premi «Analizza l'app» e lascia finire il controllo.";
        TextView body=tv((notes==null||notes.trim().isEmpty()?"Nuova versione di Hoshizora pronta da installare. I tuoi dati restano salvati.":notes.trim())+warn,16,Color.WHITE,false);
        body.setLineSpacing(dp(8),1f);body.setPadding(0,dp(16),0,dp(8));sv.addView(body);
        box.addView(sv,new LinearLayout.LayoutParams(-1,0,1f));
        final AlertDialog dlg=new AlertDialog.Builder(this).setView(box).create();
        Button update=btn("SÌ, AGGIORNA");
        update.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();downloadUpdate(apkUrl,apkName);}});
        LinearLayout.LayoutParams ulp=new LinearLayout.LayoutParams(-1,dp(48));ulp.setMargins(0,dp(16),0,0);box.addView(update,ulp);
        Button later=btnGlass("NO, NON ORA");
        later.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();}});
        LinearLayout.LayoutParams llp=new LinearLayout.LayoutParams(-1,dp(48));llp.setMargins(0,dp(8),0,0);box.addView(later,llp);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){
            public void onDismiss(android.content.DialogInterface d){updateDialogShowing=false;}
        });
        dlg.show();
        Window w=dlg.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.92),(int)(getResources().getDisplayMetrics().heightPixels*0.72));}
    }
    void downloadUpdate(final String apkUrl,final String apkName){
        if(!canInstallUpdates()){
            prefs.edit().putBoolean("awaiting_install_permission",true).apply();
            Toast.makeText(this,"Dai a Hoshizora l'autorizzazione a installare altre app, poi riavviala o cerca l'aggiornamento dal menu",Toast.LENGTH_LONG).show();
            try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}catch(Exception e){}
            return;
        }
        Toast.makeText(this,"Scarico e installo l'aggiornamento…",Toast.LENGTH_LONG).show();
        new Thread(new Runnable(){public void run(){
            File apkFile=null;
            try{
                File dir=new File(getCacheDir(),"updates"); if(!dir.exists())dir.mkdirs();
                apkFile=new File(dir,apkName==null||apkName.isEmpty()?"hoshizora-update.apk":apkName);
                java.net.HttpURLConnection conn=(java.net.HttpURLConnection)new java.net.URL(apkUrl).openConnection();
                conn.setInstanceFollowRedirects(true);conn.setConnectTimeout(15000);conn.setReadTimeout(30000);
                conn.setRequestProperty("User-Agent","Hoshizora-Android");
                InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(apkFile);
                byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
                out.flush();out.close();in.close();
                installUpdate(apkFile);
            }catch(final Exception e){
                runOnUiThread(new Runnable(){public void run(){
                    Toast.makeText(MainActivity.this,"Aggiornamento non riuscito, riprova più tardi",Toast.LENGTH_LONG).show();
                }});
            }
        }}).start();
    }
    void installUpdate(File apkFile)throws Exception{
        android.content.pm.PackageInstaller installer=getPackageManager().getPackageInstaller();
        android.content.pm.PackageInstaller.SessionParams params=new android.content.pm.PackageInstaller.SessionParams(
            android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(getPackageName());
        if(android.os.Build.VERSION.SDK_INT>=31){
            params.setRequireUserAction(android.content.pm.PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        }
        if(android.os.Build.VERSION.SDK_INT>=34){
            try{params.setRequestUpdateOwnership(true);}catch(Exception ignored){}
        }
        int sessionId=installer.createSession(params);
        android.content.pm.PackageInstaller.Session session=installer.openSession(sessionId);
        InputStream in=new FileInputStream(apkFile);
        OutputStream out=session.openWrite("hoshizora-update.apk",0,apkFile.length());
        byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
        session.fsync(out);out.close();in.close();
        final String action=getPackageName()+".UPDATE_INSTALL_RESULT";
        android.content.BroadcastReceiver receiver=new android.content.BroadcastReceiver(){
            public void onReceive(Context context,Intent intent){
                int status=intent.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS,-999);
                if(status==android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION){
                    Intent confirm=(Intent)intent.getParcelableExtra(Intent.EXTRA_INTENT);
                    if(confirm!=null){confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(confirm);}
                    return;
                }
                try{unregisterReceiver(this);}catch(Exception ignored){}
                if(status==android.content.pm.PackageInstaller.STATUS_SUCCESS){
                    Toast.makeText(MainActivity.this,"Hoshizora aggiornato",Toast.LENGTH_LONG).show();
                }else if(status!=android.content.pm.PackageInstaller.STATUS_FAILURE_ABORTED){
                    Toast.makeText(MainActivity.this,"Installazione aggiornamento non riuscita",Toast.LENGTH_LONG).show();
                }
            }
        };
        android.content.IntentFilter filter=new android.content.IntentFilter(action);
        if(android.os.Build.VERSION.SDK_INT>=33)registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver,filter);
        Intent result=new Intent(action);result.setPackage(getPackageName());
        int flags=android.app.PendingIntent.FLAG_UPDATE_CURRENT;
        if(android.os.Build.VERSION.SDK_INT>=31)flags|=android.app.PendingIntent.FLAG_MUTABLE;
        android.app.PendingIntent pending=android.app.PendingIntent.getBroadcast(this,sessionId,result,flags);
        session.commit(pending.getIntentSender());
        session.close();
    }
    boolean maybeShowUpdateThanks(){
        String current=appVersion();
        String last=prefs.getString("last_seen_version","");
        boolean updated=(!last.isEmpty()&&isNewer(current,last))||(last.isEmpty()&&hadExistingInstallData);
        prefs.edit().putString("last_seen_version",current).apply();
        if(!updated)return false;
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.argb(242,28,42,88),Color.argb(242,8,14,36)});
        bg.setCornerRadius(dp(24));bg.setStroke(dp(1),STROKE_GOLD);box.setBackground(bg);box.setPadding(dp(24),dp(24),dp(24),dp(24));
        TextView star=tv("✦  H O S H I Z O R A  ✦",12,GOLD,true);star.setGravity(Gravity.CENTER);star.setLetterSpacing(0.16f);box.addView(star);
        TextView t=tv("Grazie per aver aggiornato!",21,GOLD,true);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(10),0,0);box.addView(t);
        TextView body=tv("Grazie per aver aggiornato Hoshizora alla versione "+current+".\n\nI tuoi dati sono rimasti salvati. Verso le stelle, insieme 🌠",16,Color.WHITE,false);
        body.setGravity(Gravity.CENTER);body.setLineSpacing(dp(8),1f);body.setPadding(0,dp(16),0,dp(8));box.addView(body);
        final AlertDialog dlg=new AlertDialog.Builder(this).setView(box).create();
        Button ok=btn("PREGO, INIZIAMO");
        ok.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dlg.dismiss();}});
        LinearLayout.LayoutParams olp=new LinearLayout.LayoutParams(-1,dp(48));olp.setMargins(0,dp(16),0,0);box.addView(ok,olp);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener(){
            public void onDismiss(android.content.DialogInterface d){checkUpdates(false);}
        });
        dlg.show();
        Window w=dlg.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.92),-2);}
        return true;
    }
    void showReleaseNotes(){
        showDialog("Note di rilascio","Hoshizora • branch c",
        "✦ v"+appVersion()+" — 01/01/2027\n• Nasce l’app Hoshizora tutta in Java.\n• Home hub con informazioni del Discord: membri online e membri totali aggiornati da Discord, senza token dentro l’app.\n• Checklist Arcani spostata nel menu laterale, con i 179 arcani, ricerca, filtri, copie, rango, importa ed esporta.\n• Sezioni clan Warframe, eventi e giveaway, video e social.\n• App separata dalla Checklist Arcani: può convivere con la branch b sul telefono.\n• A ogni apertura Hoshizora controlla GitHub Releases: se c’è una nuova versione appare un popup che chiede se vuoi aggiornare; se sei già aggiornato non appare nulla.\n• Alla prima apertura dopo un aggiornamento, Hoshizora ti ringrazia con un popup dedicato.\n• Dopo aver scelto SÌ, AGGIORNA, Hoshizora scarica e installa da sola la nuova versione quando Android lo consente, senza chiederti di reinstallarla.\n• Nella home resta solo il Linktree per i social, senza pulsanti separati TikTok e Instagram.\n• La Checklist Arcani sta solo nel menu laterale: tolta la scheda dalla home.\n• Prima di ogni aggiornamento l’app avvisa dell’autorizzazione a installare altre app (con riavvio dopo averla data) e della verifica Play Protect; nel menu trovi «Come aggiornare l’app» per rileggerlo; dopo l’autorizzazione puoi anche cercare di nuovo l’aggiornamento dal menu invece di riavviare l’app.\n• Nel menu Checklist Arcani e Tutorial Arcani stanno nella loro sezione «ARCANI».\n• Versione Apple prevista più avanti.");
    }
    @Override protected void onResume(){super.onResume();maybeShowRestartAfterPermission();}
    @Override public void onBackPressed(){if(drawer!=null&&drawer.getVisibility()==View.VISIBLE){toggleDrawer(false);}else if(!currentSection.equals("home")){showSection("home");}else super.onBackPressed();}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved); prefs=getSharedPreferences("checklist_arcani",MODE_PRIVATE);
        hadExistingInstallData=!prefs.getAll().isEmpty();
        // Migrazione catalogo: le copie sono salvate per nome arcano nello stesso file,
        // quindi l'aggiornamento conserva tutti i dati; le voci rimosse restano orfane e ignorate.
        if(prefs.getInt("_catalog_version",0)<179){prefs.edit().putInt("_catalog_version",179).apply();}
        load();
        // Branch c — app Hoshizora tutta Java: home hub Discord, Arcani nel menu.
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setPadding(dp(16),dp(16),dp(16),dp(8));
        LinearLayout topBar=new LinearLayout(this);topBar.setOrientation(LinearLayout.HORIZONTAL);topBar.setGravity(Gravity.CENTER_VERTICAL);
        Button burger=btnGlass("☰");burger.setTextSize(20);burger.setPadding(0,0,0,0);burger.setContentDescription("Apri menu");
        burger.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toggleDrawer(true);}});
        topBar.addView(burger,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView star=tv("✦  H O S H I Z O R A  ✦",12,GOLD,true);star.setGravity(Gravity.CENTER);star.setLetterSpacing(0.16f);
        topBar.addView(star,new LinearLayout.LayoutParams(0,-2,1f));
        View spacer=new View(this);topBar.addView(spacer,new LinearLayout.LayoutParams(dp(48),dp(48)));
        shell.addView(topBar);
        FrameLayout content=new FrameLayout(this);
        shell.addView(content,new LinearLayout.LayoutParams(-1,0,1f));

        // HOME — informazioni Discord Hoshizora.
        ScrollView homeScroll=new ScrollView(this);homeScroll.setFillViewport(true);
        LinearLayout home=new LinearLayout(this);home.setOrientation(LinearLayout.VERTICAL);home.setPadding(0,dp(16),0,dp(24));
        TextView homeTitle=tv("Hoshizora",40,Color.WHITE,true);homeTitle.setGravity(Gravity.CENTER);home.addView(homeTitle);
        TextView homeSubtitle=tv("Verso le stelle, insieme",16,GOLD,true);homeSubtitle.setGravity(Gravity.CENTER);homeSubtitle.setPadding(0,dp(8),0,0);home.addView(homeSubtitle);
        TextView homeIntro=tv("La community italiana di Warframe dove collaborare, chiedere aiuto e non restare esclusi.",16,MUTED,false);
        homeIntro.setGravity(Gravity.CENTER);homeIntro.setLineSpacing(dp(8),1f);homeIntro.setPadding(dp(8),dp(16),dp(8),0);home.addView(homeIntro);

        LinearLayout discordCard=homeCard(home,"Discord Hoshizora","");
        LinearLayout counts=new LinearLayout(this);counts.setOrientation(LinearLayout.HORIZONTAL);counts.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout onlineBox=new LinearLayout(this);onlineBox.setOrientation(LinearLayout.VERTICAL);onlineBox.setGravity(Gravity.CENTER);
        onlineMembers=tv("—",40,GREEN,true);onlineMembers.setGravity(Gravity.CENTER);onlineBox.addView(onlineMembers);
        TextView onlineLabel=tv("MEMBRI ONLINE",12,MUTED,true);onlineLabel.setGravity(Gravity.CENTER);onlineLabel.setLetterSpacing(0.12f);onlineBox.addView(onlineLabel);
        counts.addView(onlineBox,new LinearLayout.LayoutParams(0,-2,1f));
        View countDivider=new View(this);countDivider.setBackgroundColor(STROKE_GOLD);
        counts.addView(countDivider,new LinearLayout.LayoutParams(dp(1),dp(72)));
        LinearLayout totalBox=new LinearLayout(this);totalBox.setOrientation(LinearLayout.VERTICAL);totalBox.setGravity(Gravity.CENTER);
        totalMembers=tv("—",40,Color.WHITE,true);totalMembers.setGravity(Gravity.CENTER);totalBox.addView(totalMembers);
        TextView totalLabel=tv("MEMBRI TOTALI",12,MUTED,true);totalLabel.setGravity(Gravity.CENTER);totalLabel.setLetterSpacing(0.12f);totalBox.addView(totalLabel);
        counts.addView(totalBox,new LinearLayout.LayoutParams(0,-2,1f));
        discordCard.addView(counts);
        discordUpdated=tv("Carico i dati da Discord…",12,MUTED,false);discordUpdated.setGravity(Gravity.CENTER);discordUpdated.setPadding(0,dp(16),0,0);discordCard.addView(discordUpdated);
        addHomeButton(discordCard,"ENTRA NEL DISCORD",true,new View.OnClickListener(){public void onClick(View v){openUrl("https://discord.gg/buufpFS");}});
        addHomeButton(discordCard,"AGGIORNA MEMBRI",false,new View.OnClickListener(){public void onClick(View v){fetchDiscordCounts();}});

        LinearLayout clanCard=homeCard(home,"Clan Warframe","Clan Hoshizora aperto a novizi e veterani collaborativi. Ricerche completate, a parte i colori del dojo: nuovi solo di nome, pronti ad accogliere chi cerca compagnia e aiuto.");
        addHomeButton(clanCard,"COME ENTRARE NEL CLAN",false,new View.OnClickListener(){public void onClick(View v){
            showDialog("Clan Hoshizora","Come entrare","✦ ENTRA NEL DISCORD\nApri il server Hoshizora dal pulsante in home.\n\n✦ RICHIEDI L’ISCRIZIONE\nNel canale dedicato al clan lascia il tuo nickname in gioco e uno screenshot del profilo, così lo staff può verificarti.\n\n✦ COLLABORA\nHoshizora nasce per aiutarsi a vicenda: veterani e novizi sono benvenuti, nessuno deve restare escluso o isolato.");
        }});

        LinearLayout eventsCard=homeCard(home,"Eventi e giveaway","Il giveaway Kullervo Prime si è chiuso il 31 dicembre 2026. Il prossimo evento verrà annunciato sul Discord e sui social Hoshizora.");
        addHomeButton(eventsCard,"VEDI GLI ANNUNCI SU DISCORD",false,new View.OnClickListener(){public void onClick(View v){openUrl("https://discord.gg/buufpFS");}});

        LinearLayout socialCard=homeCard(home,"Video e social","Guide, reset settimanale, farm reliquie e la serie Storia di Warframe: trovi tutti i canali Hoshizora nel Linktree.");
        addHomeButton(socialCard,"LINKTREE HOSHIZORA",false,new View.OnClickListener(){public void onClick(View v){openUrl("https://linktr.ee/Hoshizora_Community");}});

        homeScroll.addView(home);
        homeView=homeScroll;
        content.addView(homeView,new FrameLayout.LayoutParams(-1,-1));

        // CHECKLIST ARCANI — sezione raggiunta dal menu.
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(0,dp(8),0,0);
        TextView title=tv("Checklist Arcani",20,GOLD,true);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(8),0,0);root.addView(title);
        TextView subtitle=tv("Warframe • 179 arcani",12,MUTED,false);subtitle.setGravity(Gravity.CENTER);subtitle.setPadding(0,dp(8),0,0);root.addView(subtitle);

        // 1) Gerarchia visiva: il numero che serve per primo, in grande.
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setBackground(glass(GLASS,STROKE_GOLD,24));hero.setPadding(dp(16),dp(16),dp(16),dp(16));
        TextView heroLabel=tv("ARCANI COMPLETI",12,GOLD,true);heroLabel.setGravity(Gravity.CENTER);heroLabel.setLetterSpacing(0.16f);hero.addView(heroLabel);
        heroNumber=tv("0/179",40,Color.WHITE,true);heroNumber.setGravity(Gravity.CENTER);heroNumber.setPadding(0,dp(8),0,0);hero.addView(heroNumber);
        progress=tv("",12,MUTED,false);progress.setGravity(Gravity.CENTER);progress.setPadding(0,dp(8),0,0);hero.addView(progress);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);
        bar.setProgressTintList(ColorStateList.valueOf(GOLD));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(Color.argb(96,255,255,255)));
        LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(-1,dp(8));blp.setMargins(0,dp(16),0,0);hero.addView(bar,blp);
        LinearLayout.LayoutParams hlp=new LinearLayout.LayoutParams(-1,-2);hlp.setMargins(0,dp(16),0,0);root.addView(hero,hlp);

        search=new EditText(this);search.setHint("Cerca arcano…");search.setHintTextColor(MUTED);search.setTextColor(Color.WHITE);search.setBackground(glass(GLASS,STROKE_SOFT,16));search.setPadding(dp(16),dp(8),dp(16),dp(8));search.setMinHeight(dp(48));search.setTextSize(16);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2);slp.setMargins(0,dp(16),0,0);root.addView(search,slp);
        LinearLayout filters=new LinearLayout(this);filters.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] catOut=new TextView[1],stateOut=new TextView[1];
        LinearLayout catRow=filterRow(catsIt()[catIdx],catOut);catLabel=catOut[0];
        LinearLayout stateRow=filterRow(states[stateIdx],stateOut);stateLabel=stateOut[0];
        catRow.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
            showSelector("Tipo di arcano",catsIt(),catIdx,new SelectorCallback(){public void onPick(int pos){catIdx=pos;catLabel.setText(catsIt()[pos]);refresh();}});
        }});
        stateRow.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
            showSelector("Stato",states,stateIdx,new SelectorCallback(){public void onPick(int pos){stateIdx=pos;stateLabel.setText(states[pos]);refresh();}});
        }});
        LinearLayout.LayoutParams f1=new LinearLayout.LayoutParams(0,-2,1.4f);f1.setMargins(0,0,dp(8),0);LinearLayout.LayoutParams f2=new LinearLayout.LayoutParams(0,-2,1f);f2.setMargins(dp(8),0,0,0);filters.addView(catRow,f1);filters.addView(stateRow,f2);
        LinearLayout.LayoutParams flp=new LinearLayout.LayoutParams(-1,-2);flp.setMargins(0,dp(8),0,dp(8));root.addView(filters,flp);
        ListView list=new ListView(this);list.setDivider(new ColorDrawable(Color.TRANSPARENT));list.setDividerHeight(dp(24));list.setClipToPadding(false);list.setPadding(0,dp(8),0,dp(16));
        adapter=new BaseAdapter(){
            public int getCount(){return shown.size();}
            public Object getItem(int p){return shown.get(p);}
            public long getItemId(int p){return p;}
            public View getView(int p,View old,ViewGroup parent){
                final Arc a=shown.get(p); int c=copies(a),r=rank(a,c); boolean done=c>=need(a.max);
                LinearLayout row=new LinearLayout(MainActivity.this);row.setOrientation(LinearLayout.VERTICAL);
                row.setBackground(glass(done?GLASS_DONE:GLASS,done?STROKE_DONE:STROKE_SOFT,16));row.setPadding(dp(16),dp(16),dp(16),dp(16));
                LinearLayout head=new LinearLayout(MainActivity.this);head.setOrientation(LinearLayout.HORIZONTAL);head.setGravity(Gravity.CENTER_VERTICAL);
                TextView name=tv(a.name,20,done?GREEN:Color.WHITE,true);head.addView(name,new LinearLayout.LayoutParams(0,-2,1f));
                TextView copiesBig=tv(c+"/"+need(a.max),20,done?GREEN:GOLD,true);copiesBig.setPadding(dp(8),0,0,0);
                head.addView(copiesBig,new LinearLayout.LayoutParams(-2,-2));row.addView(head);
                String rankTxt=r<0?"non posseduto":"Rango "+r+"/"+a.max;
                TextView sub=tv(catIt(a.cat)+"  •  "+rankTxt+(a.rarity.isEmpty()?"":"  •  "+a.rarity),12,MUTED,false);sub.setPadding(0,dp(8),0,0);row.addView(sub);
                LinearLayout controls=new LinearLayout(MainActivity.this);controls.setOrientation(LinearLayout.HORIZONTAL);controls.setGravity(Gravity.CENTER_VERTICAL);controls.setPadding(0,dp(8),0,0);
                Button info=btnGlass("ⓘ INFO");info.setMinWidth(0);info.setPadding(0,0,0,0);
                info.setOnClickListener(new View.OnClickListener(){public void onClick(View v){showInfo(a);}});
                controls.addView(info,new LinearLayout.LayoutParams(0,dp(48),1.4f));
                Button minus=btn("−"),plus=btn("+"),maxb=btn("MAX"),zero=btn("0");
                minus.setOnClickListener(new View.OnClickListener(){public void onClick(View v){setCopies(a,copies(a)-1);}});
                plus.setOnClickListener(new View.OnClickListener(){public void onClick(View v){setCopies(a,copies(a)+1);}});
                maxb.setOnClickListener(new View.OnClickListener(){public void onClick(View v){setCopies(a,need(a.max));}});
                zero.setOnClickListener(new View.OnClickListener(){public void onClick(View v){setCopies(a,0);}});
                for(Button b:new Button[]{zero,minus,plus,maxb}){b.setMinWidth(0);b.setPadding(0,0,0,0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1f);lp.setMargins(dp(8),0,0,0);controls.addView(b,lp);}
                row.addView(controls);
                row.setOnClickListener(new View.OnClickListener(){public void onClick(View v){showInfo(a);}});
                return row;
            }
        };
        list.setAdapter(adapter);root.addView(list,new LinearLayout.LayoutParams(-1,0,1f));
        // 4) Immagine a tutto schermo: sfondo ufficiale Hoshizora attenuato. 6) Luce ambiente diffusa sopra.
        FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(NAVY);
        ImageView bgImage=new ImageView(this);bgImage.setImageResource(R.drawable.sfondo_hoshizora);bgImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgImage.setColorFilter(Color.rgb(64,76,112),PorterDuff.Mode.MULTIPLY);
        frame.addView(bgImage,new FrameLayout.LayoutParams(-1,-1));
        frame.addView(new AmbientView(this),new FrameLayout.LayoutParams(-1,-1));
        checklistView=root;content.addView(checklistView,new FrameLayout.LayoutParams(-1,-1));
        frame.addView(shell,new FrameLayout.LayoutParams(-1,-1));
        scrim=new View(this);scrim.setBackgroundColor(Color.argb(160,0,0,0));scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toggleDrawer(false);}});
        frame.addView(scrim,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable pbg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{Color.argb(238,30,44,92),Color.argb(238,8,14,36)});
        float r24=dp(24);pbg.setCornerRadii(new float[]{0,0,r24,r24,r24,r24,0,0});
        pbg.setStroke(dp(1),STROKE_GOLD);panel.setBackground(pbg);panel.setPadding(dp(24),dp(24),dp(24),dp(24));
        LinearLayout pTop=new LinearLayout(this);pTop.setOrientation(LinearLayout.HORIZONTAL);pTop.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout pHead=new LinearLayout(this);pHead.setOrientation(LinearLayout.VERTICAL);
        TextView pStar=tv("✦  H O S H I Z O R A",12,GOLD,true);pStar.setLetterSpacing(0.16f);pHead.addView(pStar);
        TextView pTitle=tv("Menu",20,Color.WHITE,true);pTitle.setPadding(0,dp(8),0,0);pHead.addView(pTitle);
        TextView pSub=tv("Hub Discord • Warframe",12,MUTED,false);pSub.setPadding(0,dp(8),0,0);pHead.addView(pSub);
        pTop.addView(pHead,new LinearLayout.LayoutParams(0,-2,1f));
        Button closeMenu=btnGlass("✕");closeMenu.setTextSize(20);closeMenu.setPadding(0,0,0,0);closeMenu.setContentDescription("Chiudi menu");
        closeMenu.setOnClickListener(new View.OnClickListener(){public void onClick(View v){toggleDrawer(false);}});
        pTop.addView(closeMenu,new LinearLayout.LayoutParams(dp(48),dp(48)));
        panel.addView(pTop);
        // Riepilogo progresso anche nel menu: stesso numero eroe, in piccolo.
        LinearLayout summary=new LinearLayout(this);summary.setOrientation(LinearLayout.VERTICAL);
        summary.setBackground(glass(GLASS,STROKE_GOLD,16));summary.setPadding(dp(16),dp(16),dp(16),dp(16));
        TextView sumLabel=tv("ARCANI COMPLETI",12,GOLD,true);sumLabel.setLetterSpacing(0.16f);summary.addView(sumLabel);
        menuHero=tv("0/179",20,Color.WHITE,true);menuHero.setPadding(0,dp(8),0,0);summary.addView(menuHero);
        menuDetails=tv("",12,MUTED,false);menuDetails.setPadding(0,dp(8),0,0);summary.addView(menuDetails);
        LinearLayout.LayoutParams sumLp=new LinearLayout.LayoutParams(-1,-2);sumLp.setMargins(0,dp(16),0,0);panel.addView(summary,sumLp);
        // Sezioni del menu, righe di vetro con icona e freccia.
        addMenuSection(panel,"HOSHIZORA");
        addMenuRow(panel,"⌂","Home Discord",true,new View.OnClickListener(){public void onClick(View v){showSection("home");fetchDiscordCounts();}});
        addMenuSection(panel,"ARCANI");
        addMenuRow(panel,"✦","Checklist Arcani",false,new View.OnClickListener(){public void onClick(View v){showSection("arcani");}});
        addMenuRow(panel,"?","Tutorial Arcani",false,new View.OnClickListener(){public void onClick(View v){toggleDrawer(false);showTutorial();}});
        addMenuSection(panel,"COMMUNITY");
        addMenuRow(panel,"✦","Discord Hoshizora",true,new View.OnClickListener(){public void onClick(View v){toggleDrawer(false);
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://discord.gg/buufpFS")));}
            catch(Exception e){Toast.makeText(MainActivity.this,"Impossibile aprire Discord",Toast.LENGTH_LONG).show();}
        }});
        addMenuSection(panel,"I TUOI DATI");
        addMenuRow(panel,"⇩","Importa dati",false,new View.OnClickListener(){public void onClick(View v){startImport();}});
        addMenuRow(panel,"⇧","Esporta dati",false,new View.OnClickListener(){public void onClick(View v){startExport();}});
        addMenuSection(panel,"APP");
        addMenuRow(panel,"≡","Note di rilascio",false,new View.OnClickListener(){public void onClick(View v){toggleDrawer(false);showReleaseNotes();}});
        addMenuRow(panel,"↻","Controlla aggiornamenti",false,new View.OnClickListener(){public void onClick(View v){toggleDrawer(false);checkUpdates(true);}});
        addMenuRow(panel,"⚠","Come aggiornare l'app",false,new View.OnClickListener(){public void onClick(View v){toggleDrawer(false);showUpdateGuide();}});
        View flex=new View(this);panel.addView(flex,new LinearLayout.LayoutParams(-1,0,1f));
        TextView ver=tv("Hoshizora  •  v"+appVersion()+"  •  branch c",12,MUTED,false);ver.setGravity(Gravity.CENTER);panel.addView(ver);
        panel.setOnTouchListener(new View.OnTouchListener(){
            float downX=0,downY=0;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();}
                else if(e.getAction()==MotionEvent.ACTION_UP){
                    float dx=e.getX()-downX,dy=e.getY()-downY;
                    if(dx<-dp(64)&&Math.abs(dx)>Math.abs(dy)*1.5f)toggleDrawer(false);
                }
                return false;
            }
        });
        ScrollView drawerScroll=new ScrollView(this);drawerScroll.setFillViewport(true);drawerScroll.addView(panel,new ScrollView.LayoutParams(-1,-2));
        drawer=drawerScroll;drawer.setVisibility(View.GONE);
        FrameLayout.LayoutParams dlp2=new FrameLayout.LayoutParams((int)(getResources().getDisplayMetrics().widthPixels*0.84),-1);
        dlp2.gravity=Gravity.LEFT;frame.addView(drawer,dlp2);
        setContentView(frame);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){refresh();}public void afterTextChanged(Editable e){}});
        refresh();
        showSection("home");
        fetchDiscordCounts();
        if(!maybeShowUpdateThanks())checkUpdates(false);
    }
}
