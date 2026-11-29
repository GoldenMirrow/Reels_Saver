package com.reelssaver;

import android.app.Activity;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import android.content.res.XmlResourceParser;
import java.io.*;
import android.view.*;
import android.util.*;
import android.graphics.drawable.*;
import com.reelssaver.ShareReceiverActivity;

public class MainActivity extends Activity {
    
    private Spinner platformSpinner;
    private TextView tvMode;
    private EditText urlInput;
    private Button btnFetch;
    private ProgressBar loadingCircle;
    private ListView listView;
    
    private ArrayList<HashMap<String, String>> mediaList = new ArrayList<>();
    private String currentPlatform = "Facebook"; 

    private HashMap<String, Integer> platformColors;
    
    private long downloadId = -1;
    private BroadcastReceiver downloadReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_main);
        
        platformSpinner = findViewById(R.id.platformSpinner);
        tvMode = findViewById(R.id.tvMode);
        urlInput = findViewById(R.id.urlInput);
        btnFetch = findViewById(R.id.btnFetch);
        loadingCircle = findViewById(R.id.loadingCircle);
        listView = findViewById(R.id.listView);
       
        platformColors = new HashMap<>();
        platformColors.put("Facebook", getResources().getColor(R.color.facebook_blue));
        platformColors.put("Spotify", getResources().getColor(R.color.spotify_green));
        platformColors.put("Spotify Search", getResources().getColor(R.color.spotify_green));
        platformColors.put("TikTok", getResources().getColor(R.color.tiktok_black));
        platformColors.put("Pinterest", getResources().getColor(R.color.pinterest));
        platformColors.put("YouTube", getResources().getColor(R.color.youtube_red));

        final LinearLayout platformContainer = findViewById(R.id.platformContainer);
        final ImageView platformIcon = findViewById(R.id.platformIcon);

        ArrayAdapter<CharSequence> spinnerAdapter = new ArrayAdapter<CharSequence>(
            this,
            R.layout.spinner_item_white,
            getResources().getStringArray(R.array.platforms_array)
        ) {
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = getLayoutInflater().inflate(R.layout.spinner_dropdown_white, parent, false);
                TextView tv = (TextView) view;
                tv.setText(getItem(position));
                return view;
            }
        };

        platformSpinner.setAdapter(spinnerAdapter);
        platformSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {

                    String selected = parent.getItemAtPosition(position).toString().trim();
                    currentPlatform = selected;

                    tvMode.setText(selected);

                    if (selected.equals("Instagram")) {

                        platformContainer.setBackgroundResource(R.drawable.instagram_gradient);
                        tvMode.setTextColor(Color.WHITE);

                    } else {
                        platformContainer.setBackgroundResource(R.drawable.container);

                        Integer color = platformColors.get(selected);
                        if (color != null) {
                            Drawable drawable = platformContainer.getBackground();
                            if (drawable instanceof GradientDrawable) {
                                GradientDrawable bg = (GradientDrawable) drawable;
                                bg.setColor(color);
                            }
                        }

                        tvMode.setTextColor(Color.WHITE);
                    }

                    if (selected.equals("Facebook")) {
                        platformIcon.setImageResource(R.drawable.facebook);
                    } else if (selected.equals("Instagram")) {
                        platformIcon.setImageResource(R.drawable.instagram);
                    } else if (selected.equals("Spotify") || selected.equals("Spotify Search")) {
                        platformIcon.setImageResource(R.drawable.spotify);
                    } else if (selected.equals("TikTok")) {
                        platformIcon.setImageResource(R.drawable.tiktok);
                    } else if (selected.equals("Pinterest")) {
                        platformIcon.setImageResource(R.drawable.pinterest);
                    } else if (selected.equals("YouTube")) {
                        platformIcon.setImageResource(R.drawable.youtube);
                    }

                    if (selected.equals("Spotify")) {
                        urlInput.setHint("Pega el enlace de la canción de Spotify");
                    } else if (selected.equals("Spotify Search")) {
                        urlInput.setHint("Escribe el nombre de la canción");
                    } else {
                        urlInput.setHint("Pega el enlace del reel/video de " + selected);
                    }

                    mediaList.clear();
                    listView.setAdapter(null);
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });

        Intent intent = getIntent();
     final String sharedUrl = intent.getStringExtra("shared_url");

        if (sharedUrl != null) {
            urlInput.setText(sharedUrl);  
            platformSpinner.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        procesarEnlaceAutomatico(sharedUrl);
                    }
                }, 100); 
        }
            
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
            }
        }

        IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        downloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                if (id == downloadId) {
                    loadingCircle.setVisibility(View.GONE);
                    mostrarNotificacion("Descarga completa", "Archivo guardado en Descargas");
                }
            }
        };
        registerReceiver(downloadReceiver, filter);

        btnFetch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String link = urlInput.getText().toString().trim();
                    if (link.isEmpty()) {
                        Toast.makeText(MainActivity.this, "Ingresa un enlace", Toast.LENGTH_SHORT).show();
                    } else {
                        new FetchMediaTask().execute(link);
                    }
                }
            });

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    String url = mediaList.get(position).get("url");
                    if (url == null) return;

                    if (currentPlatform.equals("Spotify Search")) {
                        new ResolveSpotifyTask(position).execute(url);
                    } else {
                        descargarMedia(url, position);
                    }
                }
            });
}
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (downloadReceiver != null) {
            unregisterReceiver(downloadReceiver);
        }
    }
    private int procesarEnlaceAutomatico(String url) {
        int position = 0; 

        if (url.contains("facebook.com") || url.contains("fb.watch")) {
            position = 0; 
            currentPlatform = "Facebook";
        } else if (url.contains("instagram.com")) {
            position = 1; 
            currentPlatform = "Instagram";
        } else if (url.contains("tiktok.com")) {
            position = 2; 
            currentPlatform = "TikTok";
        } else if (url.contains("pinterest.com") || 
                   url.contains("pin.it") || 
                   url.contains("pinterest.es") || 
                   url.contains("pinterest.co")) {
            position = 3; 
            currentPlatform = "Pinterest";
        } else if (url.contains("youtube.com") || url.contains("youtu.be")) {
            position = 4; 
            currentPlatform = "YouTube";
        } else if (url.contains("spotify.com")) {
            position = 5; 
            currentPlatform = "Spotify";
        }

        platformSpinner.setSelection(position);

        return position;
    }

    private class FetchMediaTask extends AsyncTask<String, Void, String> {

        @Override
        protected void onPreExecute() {
            loadingCircle.setVisibility(View.VISIBLE);
            mediaList.clear();
        }
        private String expandPinterestLink(String shortUrl) {
            try {
                String current = shortUrl;
                for (int i = 0; i < 5; i++) { 
                    HttpURLConnection conn = (HttpURLConnection) new URL(current).openConnection();
                    conn.setInstanceFollowRedirects(false);
                    conn.setRequestMethod("HEAD");
                    conn.connect();

                    String redirect = conn.getHeaderField("Location");
                    Log.e("PINTEREST_DEBUG", "Redirect step " + i + ": " + redirect);

                    if (redirect == null) {
                        break;
                    }

                    if (redirect.contains("pinterest.com/pin/")) {
                        return redirect;
                    }
                    
                    current = redirect;
                }

                return current;

            } catch (Exception e) {
                e.printStackTrace();
                return shortUrl;
            }
        }
        @Override
        protected String doInBackground(String... params) {
            String link = params[0];
            String apiUrl = "";

            Log.e("PINTEREST_DEBUG", "currentPlatform = [" + currentPlatform + "]");
            if (currentPlatform.equals("Pinterest")) {
                link = expandPinterestLink(link);
                Log.e("PINTEREST_DEBUG", "Link final: " + link);
            }
            
            if (currentPlatform.equals("YouTube")) {
                try {
                    String encodedUrl = encodeUrlForRapidApi(link);
                    
                    String apiUrlYT = "https://youtube-info-download-api.p.rapidapi.com/ajax/download.php?format=720&add_info=0&url="
                        + encodedUrl
                        + "&audio_quality=128&allow_extended_duration=false&no_merge=false&audio_language=es";

                    String firstJson = httpGetWithHeaders(apiUrlYT, "YouTube");
                    if (firstJson == null) return null;

                    JSONObject rootYT = new JSONObject(firstJson);
                    if (!rootYT.optBoolean("success", false)) return null;

                    String progressUrl = rootYT.getString("progress_url");

                    String progressJson = null;
                    JSONObject progressObj = null;

                    for (int i = 0; i < 10; i++) { 
                        progressJson = httpGet(progressUrl);
                        if (progressJson == null) return null;

                        progressObj = new JSONObject(progressJson);

                        if (progressObj.has("download_url")) {
                            String dl = progressObj.getString("download_url");
                            if (dl != null && dl.trim().length() > 10) {
                                break; 
                            }
                        }
                        
                        Thread.sleep(10000);
                    }

                    if (progressObj == null ||
                        !progressObj.has("download_url") ||
                        progressObj.getString("download_url").trim().length() < 10) {
                        return null;
                    }

                    return firstJson + "|||" + progressJson;

                } catch (Exception e) {
                    e.printStackTrace();
                    return null;
                }
            }
            
            try {
                switch (currentPlatform) {
                    case "Facebook":
                        apiUrl = "https://api.dorratz.com/fbvideo?url=" + URLEncoder.encode(link, "UTF-8");
                        break;
                    case "Instagram":
                        apiUrl = "https://api.dorratz.com/igdl?url=" + URLEncoder.encode(link, "UTF-8");
                        break;
                    case "TikTok":
                        apiUrl = "https://api.dorratz.com/v2/tiktok-dl?url=" + URLEncoder.encode(link, "UTF-8");
                        break;
                     case "Spotify":
                         apiUrl = "https://api.dorratz.com/spotifydl?url=" + URLEncoder.encode(link, "UTF-8");
                         break;
                    case "Spotify Search":
                         apiUrl = "https://api.dorratz.com/spotifysearch?query=" + URLEncoder.encode(link.trim(), "UTF-8");
                         break;
                    case "Pinterest":
                        apiUrl = "https://pinterest-video-and-image-downloader.p.rapidapi.com/pinterest?url="
                            + URLEncoder.encode(link, "UTF-8");
                        break;
                    default:
                        return null;
                }

                HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                if (currentPlatform.equals("Pinterest")) {
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    conn.setRequestProperty("x-rapidapi-host", "pinterest-video-and-image-downloader.p.rapidapi.com");
                    conn.setRequestProperty("x-rapidapi-key", "fca2249571msh9ef1439ba7a7160p18ff24jsn56c35c199451");
                }
                int responseCode = conn.getResponseCode();
                if (responseCode != HttpURLConnection.HTTP_OK) return null;

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();
                return sb.toString();

            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }
        
        private String encodeUrlForRapidApi(String url) {
            try {
                return URLEncoder.encode(url, "UTF-8")
                    .replace("+", "%20")   
                    .replace("%7E", "~");  
            } catch (Exception e) {
                return url;
            }
        }
        
        private String httpGet(String urlString) {
            try {
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                conn.setRequestProperty("Accept", "*/*");
                conn.setRequestProperty("Accept-Language", "es-ES,es;q=0.9");

                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    Log.e("YOUTUBE_DEBUG", "Progress HTTP code: " + code);
                    return null;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) sb.append(line);

                reader.close();
                conn.disconnect();
                return sb.toString();

            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }
        
        private String httpGetWithHeaders(String urlString, String type) {
            try {
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                conn.setRequestProperty("Accept", "*/*");
                conn.setRequestProperty("Accept-Language", "es-ES,es;q=0.9");

                if (type.equals("YouTube")) {
                    conn.setRequestProperty("x-rapidapi-host", "youtube-info-download-api.p.rapidapi.com");
                    conn.setRequestProperty("x-rapidapi-key", "fca2249571msh9ef1439ba7a7160p18ff24jsn56c35c199451");
                    conn.setRequestProperty("x-rapidapi-ua", "RapidAPI-Android");
                }

                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    Log.e("YOUTUBE_DEBUG", "HTTP code (first request): " + code);
                    return null;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) sb.append(line);

                reader.close();
                conn.disconnect();
                return sb.toString();

            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        @Override
        protected void onPostExecute(String result) {
            loadingCircle.setVisibility(View.GONE);
            mediaList.clear();
            if (result == null) {
                Toast.makeText(MainActivity.this, "Error al conectar con el servidor o plataforma no soportada", Toast.LENGTH_SHORT).show();
                return;
            }
Log.e("YOUTUBE_JSON", result);
            try {
                if (currentPlatform.equals("Facebook")) {

                    JSONArray array = new JSONArray(result);
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject obj = array.getJSONObject(i);
                        HashMap<String, String> item = new HashMap<>();
                        item.put("resolution", obj.getString("resolution"));
                        item.put("thumbnail", obj.optString("thumbnail"));
                        item.put("url", obj.getString("url"));
                        mediaList.add(item);
                    }

                } else if (currentPlatform.equals("Pinterest")) {

                    JSONObject root = new JSONObject(result);

                    if (!root.optBoolean("success", false)) {
                        Toast.makeText(MainActivity.this, "Error al procesar Pinterest", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    JSONObject data = root.getJSONObject("data");

                    HashMap<String, String> item = new HashMap<>();
                    item.put("resolution", "720p");
                    item.put("thumbnail", data.optString("thumbnail"));
                    item.put("url", data.getString("url"));

                    mediaList.add(item);
                } else if (currentPlatform.equals("Instagram")) {

                    JSONObject root = new JSONObject(result);

                    if (!root.has("data")) {
                        Toast.makeText(MainActivity.this, "Formato inesperado de Instagram", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    JSONArray data = root.getJSONArray("data");

                    for (int i = 0; i < data.length(); i++) {
                        JSONObject obj = data.getJSONObject(i);

                        HashMap<String, String> item = new HashMap<>();

                        item.put("resolution", "720p");

                        item.put("thumbnail", obj.optString("thumbnail"));
                        item.put("url", obj.getString("url"));

                        mediaList.add(item);
                    }
                } else if (currentPlatform.equals("TikTok")) {

                    JSONObject root = new JSONObject(result);
                    JSONObject data = root.getJSONObject("data");
                    JSONObject media = data.getJSONObject("media");

                    String[] qualities = {"1080p", "360p", "720p"};

                    for (int i = 0; i < qualities.length; i++) {
                        String q = qualities[i];
                        if (media.has(q)) {
                            HashMap<String, String> item = new HashMap<>();
                            item.put("resolution", q.toUpperCase());
                            item.put("thumbnail", "");
                            item.put("url", media.getString(q));
                            mediaList.add(item);
                        }
                    }

                    if (media.has("music")) {
                        HashMap<String, String> item = new HashMap<>();
                        item.put("resolution", "MP3");
                        item.put("thumbnail", "");
                        item.put("url", media.getString("music"));
                        mediaList.add(item);
                    }

                } else if (currentPlatform.equals("YouTube")) {

                String[] parts = result.split("\\|\\|\\|");
                String firstJson = parts[0];
                String progressJson = parts[1];

                JSONObject root = new JSONObject(firstJson);

                if (!root.optBoolean("success", false)) {
                    Toast.makeText(MainActivity.this, "Error al procesar YouTube", Toast.LENGTH_SHORT).show();
                    return;
                }

                JSONObject progress = new JSONObject(progressJson);

                if (!progress.has("download_url")) {
                    Toast.makeText(MainActivity.this, "Video no disponible", Toast.LENGTH_SHORT).show();
                    return;
                }

                String finalUrl = progress.getString("download_url");

                HashMap<String, String> item = new HashMap<>();
                item.put("resolution", "720p");
                item.put("thumbnail", root.getJSONObject("info").optString("image"));
                item.put("url", finalUrl);

                mediaList.add(item);
            } else if (currentPlatform.equals("Spotify")) {

                    JSONObject obj = new JSONObject(result);
                    HashMap<String, String> item = new HashMap<>();

                    item.put("resolution", "MP3");
                    item.put("thumbnail", obj.optString("image"));
                    item.put("url", obj.getString("download_url"));

                    mediaList.add(item);

                } else if (currentPlatform.equals("Spotify Search")) {

                    JSONObject root = new JSONObject(result);
         
                    boolean ok = false;

                    if (root.has("status")) {
                        try {
                            ok = root.getBoolean("status");
                        } catch (Exception e) {
                         
                            ok = root.getString("status").equalsIgnoreCase("success") ||
                                root.getString("status").equalsIgnoreCase("true");
                        }
                    } else if (root.has("success")) {
                        try {
                            ok = root.getBoolean("success");
                        } catch (Exception e) {
                            ok = root.getString("success").equalsIgnoreCase("true");
                        }
                    }

                    if (!ok) {
                        Toast.makeText(MainActivity.this, "No se encontraron resultados", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    JSONArray data = root.getJSONArray("data");

                    int limit = Math.min(data.length(), 10);

                    for (int i = 0; i < limit; i++) {
                        JSONObject obj = data.getJSONObject(i);

                        HashMap<String, String> item = new HashMap<>();
                        item.put("resolution", obj.getString("title") + " (" + obj.getString("duration") + ")");
                        item.put("thumbnail", obj.optString("preview"));
                        item.put("url", obj.getString("url")); 

                        mediaList.add(item);
                    }
                } else {

                    Toast.makeText(MainActivity.this, "Plataforma en desarrollo", Toast.LENGTH_SHORT).show();
                    return;
                }

                ArrayList<String> displayList = new ArrayList<>();
                for (HashMap<String, String> map : mediaList) {
                    displayList.add(map.get("resolution"));
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    MainActivity.this,
                    android.R.layout.simple_list_item_1,
                    displayList
                );
                listView.setAdapter(adapter);

            } catch (JSONException e) {
                e.printStackTrace();
                Toast.makeText(MainActivity.this, "Formato de respuesta inválido", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void descargarMedia(String url, int position) {
        try {
            loadingCircle.setVisibility(View.VISIBLE);

            String extension = ".mp4"; 

            if (url.contains(".mp3") || url.contains("audio") || url.contains("mp3")) {
                extension = ".mp3";
            } else if (url.contains(".m4a")) {
                extension = ".m4a";
            } else if (url.contains(".wav")) {
                extension = ".wav";
            }

            String cleanPlatform = currentPlatform.replace(" ", "_").replace("(", "").replace(")", "");
            String fileName = cleanPlatform.toLowerCase() + "_" + System.currentTimeMillis() + extension;

            File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File reelsFolder = new File(downloads, "Reels Saver");
            if (!reelsFolder.exists()) reelsFolder.mkdirs();

            String subName = (currentPlatform.equals("Spotify") || currentPlatform.equals("Spotify Search"))
                ? "Spotify"
                : currentPlatform;

            File subFolder = new File(reelsFolder, subName);
            if (!subFolder.exists()) subFolder.mkdirs();

            String relativePath = "Reels Saver/" + subName + "/" + fileName;

            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle("Descargando " + currentPlatform);
            request.setDescription("Guardando en " + relativePath);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE);

            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                relativePath
            );

            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            downloadId = manager.enqueue(request);

        } catch (Exception e) {
            e.printStackTrace();
            loadingCircle.setVisibility(View.GONE);
            Toast.makeText(this, "Error al iniciar descarga", Toast.LENGTH_SHORT).show();
        }
    }
    private void mostrarNotificacion(String titulo, String mensaje) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder builder;

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(Uri.parse(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).toString()), "resource/folder");
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String channelId = "descargas_channel";
            NotificationChannel channel = new NotificationChannel(channelId, "Descargas", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Notificaciones de descarga");
            manager.createNotificationChannel(channel);
            builder = new Notification.Builder(this, channelId);
        } else {
            builder = new Notification.Builder(this);
        }

        builder.setContentTitle(titulo)
            .setContentText(mensaje)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true);

        manager.notify(1, builder.build());
    }
   
    private class ResolveSpotifyTask extends AsyncTask<String, Void, String> {

        private int position;

        ResolveSpotifyTask(int position) {
            this.position = position;
        }

        @Override
        protected void onPreExecute() {
            loadingCircle.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(String... params) {
            String trackUrl = params[0];
            String apiUrl;
            try {
                apiUrl = "https://api.dorratz.com/spotifydl?url=" + URLEncoder.encode(trackUrl, "UTF-8");

                HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                int responseCode = conn.getResponseCode();
                if (responseCode != HttpURLConnection.HTTP_OK) return null;

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                JSONObject obj = new JSONObject(sb.toString());
                return obj.getString("download_url");

            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        @Override
        protected void onPostExecute(String downloadUrl) {
            if (downloadUrl == null) {
                loadingCircle.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, "No se pudo resolver el MP3 de Spotify", Toast.LENGTH_SHORT).show();
                return;
            }
            descargarMedia(downloadUrl, position);
        }
    }
}
